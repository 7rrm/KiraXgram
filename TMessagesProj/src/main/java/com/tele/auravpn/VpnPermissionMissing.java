package com.tele.auravpn;

/** VpnService.prepare() consent was not (or no longer) granted. */
public final class VpnPermissionMissing extends Exception {
    public VpnPermissionMissing() {
        super("VPN permission was not granted");
    }
}
