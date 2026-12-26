package com.tele.auravpn.core.api;

import go.Seq;

/* loaded from: /home/user/work/classes8.dex */
public abstract class Api {
    private static native void _init();

    public static native Core newCore();

    public static void touch() {
    }

    static {
        Seq.touch();
        _init();
    }

    private Api() {
    }

    private static final class proxyProtector implements Seq.Proxy, Protector {
        private final int refnum;

        @Override // com.tele.auravpn.core.api.Protector
        public native boolean protect(int i);

        @Override // go.Seq.GoObject
        public final int incRefnum() {
            Seq.incGoRef(this.refnum, this);
            return this.refnum;
        }

        proxyProtector(int i) {
            this.refnum = i;
            Seq.trackGoRef(i, this);
        }
    }
}
