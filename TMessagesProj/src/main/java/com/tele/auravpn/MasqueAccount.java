package com.tele.auravpn;

import java.util.List;
import java.util.Objects;

/** Cloudflare MASQUE account material obtained at registration. */
public final class MasqueAccount {
    private final List<String> endpoints;
    private final String ipv4;
    private final String ipv6;
    private final String peerPublicKey;
    private final String privateKey;

    public MasqueAccount(String privateKey, String peerPublicKey, String ipv4, String ipv6, List<String> endpoints) {
        this.privateKey = privateKey;
        this.peerPublicKey = peerPublicKey;
        this.ipv4 = ipv4;
        this.ipv6 = ipv6;
        this.endpoints = endpoints;
    }

    public String getPrivateKey() {
        return this.privateKey;
    }

    public String getPeerPublicKey() {
        return this.peerPublicKey;
    }

    public String getIpv4() {
        return this.ipv4;
    }

    public String getIpv6() {
        return this.ipv6;
    }

    public List<String> getEndpoints() {
        return this.endpoints;
    }

    public MasqueAccount copy(String privateKey, String peerPublicKey, String ipv4, String ipv6, List<String> endpoints) {
        return new MasqueAccount(privateKey, peerPublicKey, ipv4, ipv6, endpoints);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MasqueAccount)) {
            return false;
        }
        MasqueAccount o = (MasqueAccount) other;
        return Objects.equals(this.endpoints, o.endpoints) && Objects.equals(this.ipv4, o.ipv4) && Objects.equals(this.ipv6, o.ipv6) && Objects.equals(this.peerPublicKey, o.peerPublicKey) && Objects.equals(this.privateKey, o.privateKey);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(this.endpoints);
        result = 31 * result + Objects.hashCode(this.ipv4);
        result = 31 * result + Objects.hashCode(this.ipv6);
        result = 31 * result + Objects.hashCode(this.peerPublicKey);
        result = 31 * result + Objects.hashCode(this.privateKey);
        return result;
    }

    @Override
    public String toString() {
        return "MasqueAccount(endpoints=" + this.endpoints + ")";
    }
}
