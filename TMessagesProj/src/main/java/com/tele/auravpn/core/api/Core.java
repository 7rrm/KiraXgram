package com.tele.auravpn.core.api;

import go.Seq;
import java.util.Arrays;

/* loaded from: /home/user/work/classes8.dex */
public final class Core implements Seq.Proxy {
    private final int refnum;

    private static native int __NewCore();

    public native String invoke(String str);

    public native void setProtector(Protector protector);

    static {
        Api.touch();
    }

    @Override // go.Seq.GoObject
    public final int incRefnum() {
        Seq.incGoRef(this.refnum, this);
        return this.refnum;
    }

    public Core() {
        int i__NewCore = __NewCore();
        this.refnum = i__NewCore;
        Seq.trackGoRef(i__NewCore, this);
    }

    Core(int i) {
        this.refnum = i;
        Seq.trackGoRef(i, this);
    }

    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof Core)) {
            return false;
        }
        return true;
    }

    public int hashCode() {
        return Arrays.hashCode(new Object[0]);
    }

    public String toString() {
        return "Core{}";
    }
}
