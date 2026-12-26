package com.tele.auravpn.go;

/**
 * gomobile sequence-point runtime. {@link #init()} boots the Go side of the
 * bindings; generated binding classes call it from their static initializer.
 */
public final class Seq {
    private Seq() {
    }

    public static void init() {
        Universe.init();
    }
}
