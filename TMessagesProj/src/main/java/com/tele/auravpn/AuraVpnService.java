package com.tele.auravpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.Process;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.telegram.messenger.BuildVars;

/**
 * The VPN service (process :auravpn). Owns the native core and the tunnel
 * engine; reports state to the UI process through AuraVpn's inbox.
 */
public final class AuraVpnService extends VpnService {
    public static final String ACTION_REPORT = "com.tele.auravpn.REPORT";
    public static final String ACTION_STOP = "com.tele.auravpn.STOP";
    public static final String CHANNEL = "auravpn";
    private static final int NOTIFICATION = 71170;
    private static final int NOTIFICATION_CLOSED = 71171;
    private static final long STOP_TIMEOUT_MS = 5000L;
    private static final String TAG = "AuraVpn";

    private boolean captured;
    private volatile Core core;
    private TunnelEngine engine;
    private TunnelGate gate;
    private String language = "en";
    private NetworkWatch network;
    private boolean ownsCore;
    private final Phone phone = new Phone();
    private ScheduledFuture<?> sampling;
    private volatile boolean stopRequested;
    private ParcelFileDescriptor tun;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, TAG));

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        this.gate = new TunnelGate(getPackageName(), () -> TargetStatus.READY);
        this.network = new NetworkWatch((ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE), this::onNetworkChange);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, stringRes("cg_auravpn_notification_channel", "AuraVPN"), NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Core getCore() throws Exception {
        Core local = this.core;
        if (local == null) {
            local = Core.get(this);
            this.core = local;
        }
        return local;
    }

    private Core coreOrNull() {
        try {
            return getCore();
        } catch (Throwable unused) {
            return null;
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        org.telegram.messenger.FileLog.d("AuraVpn service start action=" + (intent == null ? "null" : intent.getAction()) + " state=" + Tunnel.state.getClass().getSimpleName());
        if (intent != null && ACTION_REPORT.equals(intent.getAction())) {
            report(readMessenger(intent));
            if (Tunnel.state instanceof TunnelState.Off) {
                stopSelf();
            }
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            requestStop(null);
            return START_NOT_STICKY;
        }
        if (!(Tunnel.state instanceof TunnelState.Off)) {
            return START_STICKY;
        }
        if (intent != null) {
            String lang = intent.getStringExtra(AuraVpn.EXTRA_LANGUAGE);
            if (lang != null) {
                this.language = "ar".equals(lang) ? "ar" : "en";
            }
        }
        setState(new TunnelState.Connecting(Step.Checking.INSTANCE, false));
        showForeground();
        later(0L, this::connect);
        return START_STICKY;
    }

    @Override
    public void onRevoke() {
        requestStop(Failure.Revoked.INSTANCE);
    }

    @Override
    public void onDestroy() {
        Core current = coreOrNull();
        if (current != null) {
            current.interrupt();
        }
        this.worker.execute(this::closeTunnel);
        this.worker.shutdown();
        if (!(Tunnel.state instanceof TunnelState.Off)) {
            setState(new TunnelState.Off(null));
        }
        super.onDestroy();
    }

    private void later(long delayMs, ThrowingRunnable task) {
        this.worker.schedule(() -> guarded(task), delayMs, TimeUnit.MILLISECONDS);
    }

    private void guarded(ThrowingRunnable task) {
        if (this.stopRequested) {
            return;
        }
        try {
            task.run();
        } catch (Throwable e) {
            if (this.stopRequested) {
                return;
            }
            log("The tunnel failed", e);
            Failure failure;
            if (e instanceof TargetUnavailable) {
                failure = new Failure.Target(((TargetUnavailable) e).getStatus());
            } else if (e instanceof VpnPermissionMissing) {
                failure = Failure.Permission.INSTANCE;
            } else if (e instanceof RegistrationException) {
                failure = Failure.Registration.INSTANCE;
            } else {
                failure = new Failure.Other(e.getMessage());
            }
            this.worker.execute(() -> finish(failure));
        }
    }

    private void connect() throws Exception {
        org.telegram.messenger.FileLog.d("AuraVpn connect: gate");
        this.gate.requireTarget();
        Core localCore = getCore();
        Core.owner.acquire();
        this.ownsCore = true;
        this.network.start();
        bindToNetwork();
        localCore.protectWith(this::keepOut);
        org.telegram.messenger.FileLog.d("AuraVpn connect: core init done, starting core ipv6=" + this.network.getHasIpv6());
        localCore.start(this.network.getHasIpv6());
        org.telegram.messenger.FileLog.d("AuraVpn connect: core started");
        TunnelEngine newEngine = new TunnelEngine(
                localCore,
                new Connector(localCore,
                        new AccountSource(new AccountStore(this), new WarpRegistrar(localCore),
                                () -> {
                                    TunnelEngine e = this.engine;
                                    if (e != null) {
                                        e.showStep(Step.Registering.INSTANCE);
                                    }
                                }),
                        new StoredRoutes(this),
                        family -> {
                            TunnelEngine e = this.engine;
                            if (e != null) {
                                e.showStep(new Step.Trying(family));
                            }
                        }),
                this.phone,
                new HealthMonitor(System::currentTimeMillis),
                () -> this.stopRequested,
                this::show,
                failure -> this.worker.execute(() -> finish(failure)));
        this.engine = newEngine;
        org.telegram.messenger.FileLog.d("AuraVpn connect: engine created, starting");
        newEngine.start();
        org.telegram.messenger.FileLog.d("AuraVpn connect: engine started, state=" + Tunnel.state.getClass().getSimpleName());
        this.sampling = this.worker.scheduleAtFixedRate(() -> guarded(() -> {
            TunnelEngine e = this.engine;
            if (e != null) {
                e.sample();
            }
        }), HealthMonitor.SAMPLE_MS, HealthMonitor.SAMPLE_MS, TimeUnit.MILLISECONDS);
    }

    private boolean keepOut(int fd) {
        return protect(fd) || !this.captured;
    }

    private void onNetworkChange() {
        bindToNetwork();
        this.phone.generation++;
        Core current = coreOrNull();
        if (current != null) {
            current.interrupt();
        }
        final int generation = this.phone.generation;
        later(TunnelEngine.SETTLE_MS, () -> {
            if (generation == this.phone.generation) {
                TunnelEngine e = this.engine;
                if (e != null) {
                    e.networkSettled();
                }
            }
        });
    }

    private void bindToNetwork() {
        Network network = this.network == null ? null : this.network.getNetwork();
        ConnectivityManager manager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (manager == null) {
            return;
        }
        try {
            manager.bindProcessToNetwork(network);
        } catch (Throwable unused) {
        }
    }

    private void requestStop(Failure failure) {
        this.stopRequested = true;
        if (!(Tunnel.state instanceof TunnelState.Off)) {
            setState(TunnelState.Stopping.INSTANCE);
            updateNotification(stringRes(TextKeys.stopping, "Stopping…"));
        }
        Core current = coreOrNull();
        if (current != null) {
            current.interrupt();
        }
        this.worker.execute(() -> finish(failure));
    }

    private void finish(Failure failure) {
        boolean hadTun = this.tun != null;
        closeTunnel();
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        if (hadTun && failure != null) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.notify(NOTIFICATION_CLOSED, buildNotification(Texts.failureText(failure), false));
            }
        }
        stopSelf();
        setState(new TunnelState.Off(failure));
    }

    private void closeTunnel() {
        this.engine = null;
        if (this.sampling != null) {
            this.sampling.cancel(false);
            this.sampling = null;
        }
        if (this.network != null) {
            try {
                this.network.stop();
            } catch (Throwable unused) {
            }
        }
        if (this.tun != null) {
            try {
                this.tun.close();
            } catch (IOException unused) {
            }
            this.tun = null;
        }
        if (this.ownsCore) {
            stopCore();
            this.ownsCore = false;
        }
        this.captured = false;
        Core current = this.core;
        if (current != null) {
            current.protectWith(null);
        }
        ConnectivityManager manager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (manager != null) {
            try {
                manager.bindProcessToNetwork(null);
            } catch (Throwable unused) {
            }
        }
        Core.owner.release();
    }

    private void stopCore() {
        Core current = this.core;
        if (current == null) {
            return;
        }
        Thread thread = new Thread(current::stop, "stop-core");
        thread.start();
        try {
            thread.join(STOP_TIMEOUT_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (thread.isAlive()) {
            Process.killProcess(Process.myPid());
        }
    }

    private void report(android.os.Messenger messenger) {
        TunnelState state = Tunnel.state;
        boolean on = !(state instanceof TunnelState.Off) && !(state instanceof TunnelState.Stopping);
        String text;
        if (state instanceof TunnelState.Off) {
            Failure failure = ((TunnelState.Off) state).getFailure();
            text = failure == null ? null : Texts.failureText(failure);
        } else {
            text = stateText(state);
        }
        AuraVpn.reportTo(messenger, on, text);
    }

    private String stateText(TunnelState state) {
        if (state instanceof TunnelState.Off) {
            Failure failure = ((TunnelState.Off) state).getFailure();
            return failure == null ? stringRes(TextKeys.off, "Off") : Texts.failureText(failure);
        }
        if (state instanceof TunnelState.Connecting) {
            return Texts.stepText(((TunnelState.Connecting) state).getStep());
        }
        if (state instanceof TunnelState.Ready) {
            return stringRes(TextKeys.ready, "Connected");
        }
        if (state instanceof TunnelState.Stopping) {
            return stringRes(TextKeys.stopping, "Stopping…");
        }
        return stringRes(TextKeys.off, "Off");
    }

    private void show(TunnelState state) {
        setState(state);
        updateNotification(stateText(state));
    }

    private void setState(TunnelState state) {
        Tunnel.state = state;
    }

    private void showForeground() {
        Notification notification = buildNotification(stringRes(TextKeys.checkProvider, "Checking…"), true);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION, notification, 1073741824);
        } else {
            startForeground(NOTIFICATION, notification);
        }
    }

    private void updateNotification(String text) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION, buildNotification(text, true));
        }
    }

    private Notification buildNotification(String text, boolean ongoing) {
        Intent stopIntent = new Intent(this, AuraVpnService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, CHANNEL);
        } else {
            //noinspection deprecation
            builder = new Notification.Builder(this);
        }
        builder.setSmallIcon(iconRes())
                .setContentTitle(stringRes("cg_auravpn_app_name", "AuraVPN"))
                .setOngoing(ongoing)
                .setOnlyAlertOnce(true);
        if (ongoing) {
            builder.setContentText(appendTargetOnly(text));
            builder.addAction(new Notification.Action.Builder(null, stringRes("cg_auravpn_stop", "Stop"), stopPending).build());
        } else if (text != null) {
            builder.setContentText(text);
        }
        return builder.build();
    }

    private String appendTargetOnly(String text) {
        String targetOnly = stringRes("cg_auravpn_target_only", null);
        if (targetOnly == null || targetOnly.isEmpty()) {
            return text;
        }
        return text == null || text.isEmpty() ? targetOnly : text + " · " + targetOnly;
    }

    private int iconRes() {
        int resId = getResources().getIdentifier("cg_auravpn_ic_stat_ring", "drawable", getPackageName());
        if (resId != 0) {
            return resId;
        }
        resId = getResources().getIdentifier("auravpn_ic_stat_ring", "drawable", getPackageName());
        return resId != 0 ? resId : android.R.drawable.ic_lock_lock;
    }

    private String stringRes(String key, String fallback) {
        try {
            String resKey = key.startsWith("cg_") ? key : "cg_" + key;
            int resId = getResources().getIdentifier(resKey, "string", getPackageName());
            if (resId != 0) {
                return getString(resId);
            }
        } catch (Throwable unused) {
        }
        return fallback == null ? "" : fallback;
    }

    private static android.os.Messenger readMessenger(Intent intent) {
        if (Build.VERSION.SDK_INT >= 33) {
            return intent.getParcelableExtra(AuraVpn.EXTRA_INBOX, android.os.Messenger.class);
        }
        //noinspection deprecation
        return (android.os.Messenger) intent.getParcelableExtra(AuraVpn.EXTRA_INBOX);
    }

    private void log(String message, Throwable e) {
        if (BuildVars.LOGS_ENABLED) {
            android.util.Log.e(TAG, message, e);
        }
        Core current = this.core;
        if (current != null) {
            current.log(message + (e == null ? "" : ": " + e));
        }
    }

    /** The device environment handed to the engine. */
    private final class Phone implements Device {
        volatile int generation;

        @Override
        public int getNetworkGeneration() {
            return this.generation;
        }

        @Override
        public boolean isConnected() {
            NetworkWatch watch = AuraVpnService.this.network;
            return watch != null && watch.getConnected();
        }

        @Override
        public boolean isInteractive() {
            PowerManager manager = (PowerManager) getSystemService(POWER_SERVICE);
            return manager == null || manager.isInteractive();
        }

        @Override
        public int openTun() throws TargetUnavailable, VpnPermissionMissing {
            ParcelFileDescriptor descriptor = AuraVpnService.this.gate.open(new AndroidTunBuilder(AuraVpnService.this));
            AuraVpnService.this.tun = descriptor;
            AuraVpnService.this.captured = true;
            return descriptor.getFd();
        }

        @Override
        public void pause(long ms) {
            try {
                Thread.sleep(ms);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** VpnService.Builder configured with AuraVPN's fixed TUN spec. */
    private static final class AndroidTunBuilder implements TunBuilder<ParcelFileDescriptor> {
        private final VpnService.Builder builder;

        AndroidTunBuilder(VpnService service) {
            this.builder = service.new Builder();
            builder.setSession(sessionName(service));
            builder.setMtu(TunSpec.MTU);
            try {
                builder.addAddress(TunSpec.IPV4, TunSpec.IPV4_PREFIX);
                builder.addRoute("0.0.0.0", 0);
                builder.addAddress(TunSpec.IPV6, TunSpec.IPV6_PREFIX);
                builder.addRoute("::", 0);
            } catch (Throwable unused) {
            }
            try {
                builder.addDnsServer(TunSpec.DNS);
            } catch (Throwable unused) {
            }
            if (Build.VERSION.SDK_INT >= 29) {
                builder.setBlocking(false);
            }
        }

        private static String sessionName(Context context) {
            try {
                int resId = context.getResources().getIdentifier("cg_auravpn_app_name", "string", context.getPackageName());
                if (resId != 0) {
                    return context.getString(resId);
                }
            } catch (Throwable unused) {
            }
            return "AuraVPN";
        }

        @Override
        public void allow(String packageName) {
            try {
                this.builder.addAllowedApplication(packageName);
            } catch (Throwable unused) {
                // Package lookup failures surface at establish()/gate level.
            }
        }

        @Override
        public ParcelFileDescriptor establish() {
            return this.builder.establish();
        }
    }
}
