package com.tele.auravpn;

/** The app to capture could not be put into the tunnel. */
public final class TargetUnavailable extends Exception {
    private final TargetStatus status;

    public TargetUnavailable(TargetStatus status) {
        super("the app to capture: " + status);
        this.status = status;
    }

    public TargetStatus getStatus() {
        return this.status;
    }
}
