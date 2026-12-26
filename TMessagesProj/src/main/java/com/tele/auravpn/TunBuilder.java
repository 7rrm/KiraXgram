package com.tele.auravpn;

/**
 * TUN builder abstraction: the engine configures a builder and establishes
 * it. The Android implementation is VpnService.Builder wrapped by the service.
 */
public interface TunBuilder<T> {
    void allow(String packageName);

    T establish();
}
