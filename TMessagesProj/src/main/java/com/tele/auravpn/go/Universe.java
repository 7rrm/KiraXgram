package com.tele.auravpn.go;

/**
 * gomobile runtime entry point. Loading libgojni registers the Go runtime;
 * {@link #init()} must be called before any binding method is used.
 */
public final class Universe {
    static {
        System.loadLibrary("gojni");
    }

    private Universe() {
    }

    public static native void init();
}
