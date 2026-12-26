package com.tele.auravpn;

/** The environment the tunnel runs in, provided by the Android service. */
public interface Device {
    int getNetworkGeneration();

    boolean isConnected();

    boolean isInteractive();

    /** Establishes the TUN and returns its fd. */
    int openTun() throws TargetUnavailable, VpnPermissionMissing;

    void pause(long ms);
}
