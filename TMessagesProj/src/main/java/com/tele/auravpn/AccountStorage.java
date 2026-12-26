package com.tele.auravpn;

import java.io.IOException;

/** Byte-level persistence for the accounts blob. */
public interface AccountStorage {
    byte[] load();

    void save(byte[] data) throws IOException;
}
