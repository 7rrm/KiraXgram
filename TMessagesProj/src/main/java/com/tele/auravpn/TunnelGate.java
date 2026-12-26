package com.tele.auravpn;

/**
 * Guards moving from "off" to "tunnel open": the app to capture (this app)
 * must be installed and enabled, and the TUN builder must establish cleanly.
 */
public final class TunnelGate {
    private final String packageName;
    private final TargetStatusChecker statusChecker;

    public TunnelGate(String packageName, TargetStatusChecker statusChecker) {
        this.packageName = packageName;
        this.statusChecker = statusChecker;
    }

    public void requireTarget() throws TargetUnavailable {
        TargetStatus status = this.statusChecker.check();
        if (status != TargetStatus.READY) {
            throw new TargetUnavailable(status);
        }
    }

    public <T> T open(TunBuilder<T> builder) throws TargetUnavailable, VpnPermissionMissing {
        try {
            builder.allow(this.packageName);
            T established = builder.establish();
            if (established == null) {
                throw new VpnPermissionMissing();
            }
            return established;
        } catch (SecurityException e) {
            throw new TargetUnavailable(TargetStatus.NOT_INSTALLED);
        }
    }
}
