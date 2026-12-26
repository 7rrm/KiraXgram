package com.tele.auravpn;

/**
 * The live tunnel state, a process-wide observable. The service sets it;
 * the UI (through AuraVpn's watcher) reads it.
 */
public final class Tunnel {
    public static TunnelState state = new TunnelState.Off(null);

    private Tunnel() {
    }
}
