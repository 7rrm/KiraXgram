package com.tele.auravpn.core.api;

import com.tele.auravpn.go.Seq;

/** Factory for native core handles (gomobile-generated binding). */
public final class Api {
    static {
        Seq.init();
    }

    public native Core newCore() throws Exception;
}
