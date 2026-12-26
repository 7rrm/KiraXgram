package go;

/* loaded from: /home/user/work/classes8.dex */
public abstract class Universe {
    private static native void _init();

    public static void touch() {
    }

    static {
        go.Seq.touch();
        _init();
    }

    private Universe() {
    }

    private static final class proxyerror extends java.lang.Exception implements go.Seq.Proxy, go.error {
        private final int refnum;

        @Override // go.error
        public native java.lang.String error();

        @Override // go.Seq.GoObject
        public final int incRefnum() {
            go.Seq.incGoRef(this.refnum, this);
            return this.refnum;
        }

        proxyerror(int i) {
            this.refnum = i;
            go.Seq.trackGoRef(i, this);
        }

        @Override // java.lang.Throwable
        public java.lang.String getMessage() {
            return error();
        }
    }
}
