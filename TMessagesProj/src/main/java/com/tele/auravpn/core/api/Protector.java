package com.tele.auravpn.core.api;

/**
 * Callback the native core uses to exempt (protect) its own sockets from
 * the TUN. Returning false leaves the socket captured by the tunnel.
 */
public interface Protector {
    boolean protect(long fd);
}
