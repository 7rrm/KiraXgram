package com.tele.auravpn;

/** Remembers the transport that worked last so it can be tried first. */
public interface RouteMemory {
    String getLastGood();

    void saveLastGood(String key);
}
