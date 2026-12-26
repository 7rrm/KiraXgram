package com.tele.auravpn;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.Process;
import java.util.List;
import java.util.Locale;

/**
 * Entry point used by the app's UI process: consent, start/stop, and a
 * watcher that receives state reports from the :auravpn service process.
 */
public final class AuraVpn {
    public static final String EXTRA_INBOX = "inbox";
    public static final String EXTRA_LANGUAGE = "language";
    public static final String EXTRA_TEXT = "text";
    public static final int OFF = 0;
    public static final int ON = 1;
    public static final String PROCESS = ":auravpn";
    public static final String TERMS = "https://www.cloudflare.com/application/terms/";

    private static volatile Listener listener;

    private static final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            Listener current = listener;
            if (current == null) {
                return;
            }
            boolean on = msg.what == ON;
            String text = null;
            Bundle data = msg.getData();
            if (data != null) {
                text = data.getString(EXTRA_TEXT);
            }
            current.onState(on, text);
        }
    };

    private static final Messenger inbox = new Messenger(handler);

    public interface Listener {
        void onState(boolean on, String text);
    }

    private AuraVpn() {
    }

    public static Messenger getInbox() {
        return inbox;
    }

    public static boolean isSupported() {
        List<String> supported = java.util.Arrays.asList(Build.SUPPORTED_ABIS);
        return supported.contains("arm64-v8a") || supported.contains("armeabi-v7a");
    }

    public static boolean isOwnProcess(Context context) {
        String name = null;
        int pid = Process.myPid();
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager != null) {
            for (ActivityManager.RunningAppProcessInfo info : manager.getRunningAppProcesses()) {
                if (info.pid == pid) {
                    name = info.processName;
                    break;
                }
            }
        }
        return name != null && name.endsWith(PROCESS);
    }

    public static boolean isRegistered(Context context) {
        return new AccountStore(context).exists();
    }

    /**
     * The consent intent to show (null when consent is already granted).
     * Show it with startActivityForResult; on RESULT_OK call {@link #start}.
     */
    public static Intent consent(Context context) {
        return VpnService.prepare(context);
    }

    public static void start(Context context, String languageTag) {
        String language = "ar".equals(languageTag) ? "ar" : "en";
        Intent intent = new Intent(context, AuraVpnService.class);
        intent.putExtra(EXTRA_INBOX, inbox);
        intent.putExtra(EXTRA_LANGUAGE, language);
        if (Build.VERSION.SDK_INT >= 26) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public static void stop(Context context) {
        if (isOn(context)) {
            Intent intent = new Intent(context, AuraVpnService.class);
            intent.setAction(AuraVpnService.ACTION_STOP);
            context.startService(intent);
        }
    }

    public static boolean isOn(Context context) {
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) {
            return false;
        }
        List<ActivityManager.RunningServiceInfo> services = manager.getRunningServices(Integer.MAX_VALUE);
        String name = AuraVpnService.class.getName();
        for (ActivityManager.RunningServiceInfo info : services) {
            if (name.equals(info.service.getClassName())) {
                if (Build.VERSION.SDK_INT >= 26) {
                    return info.foreground;
                }
                return true;
            }
        }
        return false;
    }

    /** True when the capabilities belong to this app's own VPN. */
    public static boolean owns(Context context, NetworkCapabilities capabilities) {
        if (Build.VERSION.SDK_INT >= 30 && capabilities != null) {
            return capabilities.getOwnerUid() == Process.myUid();
        }
        return isOn(context);
    }

    public static Network underlying(ConnectivityManager manager) {
        return NetworkWatch.underlying(manager);
    }

    /**
     * Registers a state listener and asks the service to report. The
     * returned runnable unregisters it.
     */
    public static Runnable watch(Context context, Listener newListener) {
        listener = newListener;
        try {
            Intent intent = new Intent(context, AuraVpnService.class);
            intent.setAction(AuraVpnService.ACTION_REPORT);
            intent.putExtra(EXTRA_INBOX, inbox);
            context.startService(intent);
        } catch (Throwable unused) {
            // Service unreachable (e.g. process restarting); the next
            // watch/onResume will ask again.
        }
        return () -> {
            if (listener == newListener) {
                listener = null;
            }
        };
    }

    /** Sends a state report to a watcher (called from the service process). */
    public static void reportTo(Messenger messenger, boolean on, String text) {
        if (messenger == null) {
            return;
        }
        try {
            Message message = Message.obtain(null, on ? ON : OFF);
            if (text != null) {
                Bundle bundle = new Bundle();
                bundle.putString(EXTRA_TEXT, text);
                message.setData(bundle);
            }
            messenger.send(message);
        } catch (Throwable unused) {
        }
    }

    static String currentLanguage() {
        try {
            String language = Locale.getDefault().getLanguage();
            return "ar".equals(language) ? "ar" : "en";
        } catch (Throwable unused) {
            return "en";
        }
    }
}
