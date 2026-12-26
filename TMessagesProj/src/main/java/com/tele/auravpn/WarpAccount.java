package com.tele.auravpn;

import java.util.List;
import java.util.Objects;

/** Cloudflare WARP (WireGuard) account material obtained at registration. */
public final class WarpAccount {
    private final List<String> endpoints;
    private final String ipv6;
    private final String peerPublicKey;
    private final String privateKey;

    public WarpAccount(String privateKey, String peerPublicKey, String ipv6, List<String> endpoints) {
        this.privateKey = privateKey;
        this.peerPublicKey = peerPublicKey;
        this.ipv6 = ipv6;
        this.endpoints = endpoints;
    }

    public String getPrivateKey() {
        return this.privateKey;
    }

    public String getPeerPublicKey() {
        return this.peerPublicKey;
    }

    public String getIpv6() {
        return this.ipv6;
    }

    public List<String> getEndpoints() {
        return this.endpoints;
    }

    public WarpAccount copy(String privateKey, String peerPublicKey, String ipv6, List<String> endpoints) {
        return new WarpAccount(privateKey, peerPublicKey, ipv6, endpoints);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof WarpAccount)) {
            return false;
        }
        WarpAccount o = (WarpAccount) other;
        return Objects.equals(this.endpoints, o.endpoints) && Objects.equals(this.ipv6, o.ipv6) && Objects.equals(this.peerPublicKey, o.peerPublicKey) && Objects.equals(this.privateKey, o.privateKey);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(this.endpoints);
        result = 31 * result + Objects.hashCode(this.ipv6);
        result = 31 * result + Objects.hashCode(this.peerPublicKey);
        result = 31 * result + Objects.hashCode(this.privateKey);
        return result;
    }

    @Override
    public String toString() {
        return "WarpAccount(endpoints=" + this.endpoints + ")";
    }
}
