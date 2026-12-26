package com.tele.auravpn;

import java.util.function.Consumer;
import org.json.JSONException;

/**
 * Drives one tunnel lifecycle: pick a transport, open the TUN, attach it,
 * verify end-to-end, recover on failure, and follow traffic health.
 */
public final class TunnelEngine {
    private static final int CHECK_TIMEOUT_MS = 5000;
    private static final int RECOVERY_ROUNDS = 2;
    public static final long SETTLE_MS = 700L;

    private final Consumer<Failure> close;
    private final Connector connector;
    private final Core core;
    private final Device device;
    private final HealthMonitor health;
    private Transport inUse;
    private boolean isReady;
    private boolean open;
    private final Consumer<TunnelState> show;
    private final java.util.function.BooleanSupplier stopped;

    public TunnelEngine(Core core, Connector connector, Device device, HealthMonitor health,
                        java.util.function.BooleanSupplier stopped,
                        Consumer<TunnelState> show, Consumer<Failure> close) {
        this.core = core;
        this.connector = connector;
        this.device = device;
        this.health = health;
        this.stopped = stopped;
        this.show = show;
        this.close = close;
    }

    public boolean getOpen() {
        return this.open;
    }

    public void showStep(Step step) {
        this.isReady = false;
        if (this.stopped.getAsBoolean()) {
            return;
        }
        this.show.accept(new TunnelState.Connecting(step, this.open));
    }

    public void start() throws JSONException, CoreException, RegistrationException, TargetUnavailable, VpnPermissionMissing {
        if (!this.device.isConnected()) {
            this.close.accept(Failure.NoNetwork.INSTANCE);
            return;
        }
        Core.Selected selected = search();
        if (selected == null) {
            if (this.stopped.getAsBoolean()) {
                return;
            }
            if (this.device.isConnected()) {
                this.close.accept(Failure.NoTransport.INSTANCE);
            } else {
                this.close.accept(Failure.NoNetwork.INSTANCE);
            }
            return;
        }
        showStep(Step.Opening.INSTANCE);
        int fd = this.device.openTun();
        this.open = true;
        this.core.attachTun(fd);
        this.core.log("TUN open");
        use(selected.transport);
        check();
    }

    public void sample() throws JSONException, CoreException, RegistrationException {
        if (this.isReady) {
            Core.Traffic traffic = this.core.traffic();
            if (this.health.sample(traffic.udpUp, traffic.udpDown, this.device.isInteractive())) {
                check();
            }
        }
    }

    public void networkSettled() throws JSONException, CoreException, RegistrationException {
        if (this.open) {
            if (!this.device.isConnected()) {
                showStep(Step.WaitingForNetwork.INSTANCE);
                return;
            }
            this.core.log("the network changed");
            showStep(Step.Checking.INSTANCE);
            this.core.resetTun();
            check();
        }
    }

    private Core.Selected search() throws JSONException, CoreException, RegistrationException {
        while (!this.stopped.getAsBoolean() && this.device.isConnected()) {
            final int generation = this.device.getNetworkGeneration();
            java.util.function.BooleanSupplier generationChanged = () -> generation != this.device.getNetworkGeneration();
            Core.Selected selected = this.connector.connect(() -> this.stopped.getAsBoolean() || generationChanged.getAsBoolean());
            if (selected != null && !generationChanged.getAsBoolean()) {
                return selected;
            }
            if (!generationChanged.getAsBoolean()) {
                return null;
            }
            this.device.pause(SETTLE_MS);
        }
        return null;
    }

    private void use(Transport transport) {
        this.inUse = transport;
        this.health.proven();
    }

    private void ready(long latencyMs) {
        if (this.stopped.getAsBoolean()) {
            return;
        }
        this.isReady = true;
        if (this.inUse == null) {
            throw new IllegalStateException("Required value was null.");
        }
        this.show.accept(new TunnelState.Ready(this.inUse.getName(), latencyMs));
    }

    private void check() throws JSONException, CoreException, RegistrationException {
        int generation = this.device.getNetworkGeneration();
        try {
            long latency = this.core.check(CHECK_TIMEOUT_MS);
            this.health.proven();
            ready(latency);
        } catch (CoreException e) {
            if (this.stopped.getAsBoolean() || generation != this.device.getNetworkGeneration()) {
                return;
            }
            this.core.log("UDP check failed: " + e.getMessage());
            recover();
        }
    }

    private void recover() throws RegistrationException {
        for (int round = 0; round < RECOVERY_ROUNDS; round++) {
            if (round > 0) {
                this.device.pause(SETTLE_MS);
            }
            if (!this.device.isConnected()) {
                showStep(Step.WaitingForNetwork.INSTANCE);
                return;
            }
            showStep(Step.Checking.INSTANCE);
            Core.Selected selected;
            try {
                selected = search();
            } catch (Exception e) {
                if (e instanceof RegistrationException) {
                    throw (RegistrationException) e;
                }
                this.core.log("recovery search failed: " + e.getMessage());
                selected = null;
            }
            if (selected != null) {
                use(selected.transport);
                this.core.log("recovered with " + selected.transport.getKey());
                ready(selected.latencyMs);
                return;
            }
            if (this.stopped.getAsBoolean()) {
                return;
            }
        }
        if (!this.device.isConnected()) {
            showStep(Step.WaitingForNetwork.INSTANCE);
        } else {
            this.core.log("nothing carries UDP here, closing the TUN");
            this.close.accept(Failure.NoTransport.INSTANCE);
        }
    }
}
