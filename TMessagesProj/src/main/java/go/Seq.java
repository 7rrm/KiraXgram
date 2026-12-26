package go;

/* loaded from: /home/user/work/classes8.dex */
public class Seq {
    private static final int NULL_REFNUM = 41;
    static final go.Seq.RefTracker tracker;
    private static java.util.logging.Logger log = java.util.logging.Logger.getLogger("GoSeq");
    public static final go.Seq.Ref nullRef = new go.Seq.Ref(41, null);
    private static final go.Seq.GoRefQueue goRefQueue = new go.Seq.GoRefQueue();

    public interface GoObject {
        int incRefnum();
    }

    public interface Proxy extends go.Seq.GoObject {
    }

    static native void destroyRef(int i);

    public static native void incGoRef(int i, go.Seq.GoObject goObject);

    private static native void init();

    static native void setContext(java.lang.Object obj);

    public static void touch() {
    }

    static {
        java.lang.System.loadLibrary("gojni");
        init();
        go.Universe.touch();
        tracker = new go.Seq.RefTracker();
    }

    public static void setContext(android.content.Context context) {
        setContext((java.lang.Object) context);
    }

    private Seq() {
    }

    public static void incRefnum(int i) {
        tracker.incRefnum(i);
    }

    public static int incRef(java.lang.Object obj) {
        return tracker.inc(obj);
    }

    public static int incGoObjectRef(go.Seq.GoObject goObject) {
        return goObject.incRefnum();
    }

    public static void trackGoRef(int i, go.Seq.GoObject goObject) {
        if (i > 0) {
            throw new java.lang.RuntimeException("trackGoRef called with Java refnum " + i);
        }
        goRefQueue.track(i, goObject);
    }

    public static go.Seq.Ref getRef(int i) {
        return tracker.get(i);
    }

    static void decRef(int i) {
        tracker.dec(i);
    }

    public static final class Ref {
        public final java.lang.Object obj;
        private int refcnt;
        public final int refnum;

        static /* synthetic */ int access$110(go.Seq.Ref ref) {
            int i = ref.refcnt;
            ref.refcnt = i - 1;
            return i;
        }

        Ref(int i, java.lang.Object obj) {
            if (i < 0) {
                throw new java.lang.RuntimeException("Ref instantiated with a Go refnum " + i);
            }
            this.refnum = i;
            this.refcnt = 0;
            this.obj = obj;
        }

        void inc() {
            int i = this.refcnt;
            if (i == Integer.MAX_VALUE) {
                throw new java.lang.RuntimeException("refnum " + this.refnum + " overflow");
            }
            this.refcnt = i + 1;
        }
    }

    static final class RefTracker {
        private static final int REF_OFFSET = 42;
        private int next = 42;
        private final go.Seq.RefMap javaObjs = new go.Seq.RefMap();
        private final java.util.IdentityHashMap<java.lang.Object, java.lang.Integer> javaRefs = new java.util.IdentityHashMap<>();

        RefTracker() {
        }

        synchronized int inc(java.lang.Object obj) {
            if (obj == null) {
                return 41;
            }
            if (obj instanceof go.Seq.Proxy) {
                return ((go.Seq.Proxy) obj).incRefnum();
            }
            java.lang.Integer numValueOf = this.javaRefs.get(obj);
            if (numValueOf == null) {
                int i = this.next;
                if (i == Integer.MAX_VALUE) {
                    throw new java.lang.RuntimeException("createRef overflow for " + obj);
                }
                this.next = i + 1;
                numValueOf = java.lang.Integer.valueOf(i);
                this.javaRefs.put(obj, numValueOf);
            }
            int iIntValue = numValueOf.intValue();
            go.Seq.Ref ref = this.javaObjs.get(iIntValue);
            if (ref == null) {
                ref = new go.Seq.Ref(iIntValue, obj);
                this.javaObjs.put(iIntValue, ref);
            }
            ref.inc();
            return iIntValue;
        }

        synchronized void incRefnum(int i) {
            go.Seq.Ref ref = this.javaObjs.get(i);
            if (ref == null) {
                throw new java.lang.RuntimeException("referenced Java object is not found: refnum=" + i);
            }
            ref.inc();
        }

        synchronized void dec(int i) {
            if (i <= 0) {
                go.Seq.log.severe("dec request for Go object " + i);
                return;
            }
            if (i == go.Seq.nullRef.refnum) {
                return;
            }
            go.Seq.Ref ref = this.javaObjs.get(i);
            if (ref == null) {
                throw new java.lang.RuntimeException("referenced Java object is not found: refnum=" + i);
            }
            go.Seq.Ref.access$110(ref);
            if (ref.refcnt <= 0) {
                this.javaObjs.remove(i);
                this.javaRefs.remove(ref.obj);
            }
        }

        synchronized go.Seq.Ref get(int i) {
            if (i < 0) {
                throw new java.lang.RuntimeException("ref called with Go refnum " + i);
            }
            if (i == 41) {
                return go.Seq.nullRef;
            }
            go.Seq.Ref ref = this.javaObjs.get(i);
            if (ref != null) {
                return ref;
            }
            throw new java.lang.RuntimeException("unknown java Ref: " + i);
        }
    }

    static class GoRefQueue extends java.lang.ref.ReferenceQueue<go.Seq.GoObject> {
        private final java.util.Collection<go.Seq.GoRef> refs = java.util.Collections.synchronizedCollection(new java.util.HashSet());

        void track(int i, go.Seq.GoObject goObject) {
            this.refs.add(new go.Seq.GoRef(i, goObject, this));
        }

        GoRefQueue() {
            java.lang.Thread thread = new java.lang.Thread(new java.lang.Runnable() { // from class: go.Seq.GoRefQueue.1
                @Override // java.lang.Runnable
                public void run() {
                    while (true) {
                        try {
                            go.Seq.GoRef goRef = (go.Seq.GoRef) go.Seq.GoRefQueue.this.remove();
                            go.Seq.GoRefQueue.this.refs.remove(goRef);
                            go.Seq.destroyRef(goRef.refnum);
                            goRef.clear();
                        } catch (java.lang.InterruptedException unused) {
                        }
                    }
                }
            });
            thread.setDaemon(true);
            thread.setName("GoRefQueue Finalizer Thread");
            thread.start();
        }
    }

    static class GoRef extends java.lang.ref.PhantomReference<go.Seq.GoObject> {
        final int refnum;

        GoRef(int i, go.Seq.GoObject goObject, go.Seq.GoRefQueue goRefQueue) {
            super(goObject, goRefQueue);
            if (i > 0) {
                throw new java.lang.RuntimeException("GoRef instantiated with a Java refnum " + i);
            }
            this.refnum = i;
        }
    }

    static final class RefMap {
        private int next = 0;
        private int live = 0;
        private int[] keys = new int[16];
        private go.Seq.Ref[] objs = new go.Seq.Ref[16];

        private static int roundPow2(int i) {
            int i2 = 1;
            while (i2 < i) {
                i2 *= 2;
            }
            return i2;
        }

        RefMap() {
        }

        go.Seq.Ref get(int i) {
            int iBinarySearch = java.util.Arrays.binarySearch(this.keys, 0, this.next, i);
            if (iBinarySearch >= 0) {
                return this.objs[iBinarySearch];
            }
            return null;
        }

        void remove(int i) {
            int iBinarySearch = java.util.Arrays.binarySearch(this.keys, 0, this.next, i);
            if (iBinarySearch >= 0) {
                go.Seq.Ref[] refArr = this.objs;
                if (refArr[iBinarySearch] != null) {
                    refArr[iBinarySearch] = null;
                    this.live--;
                }
            }
        }

        void put(int i, go.Seq.Ref ref) {
            if (ref == null) {
                throw new java.lang.RuntimeException("put a null ref (with key " + i + ")");
            }
            int iBinarySearch = java.util.Arrays.binarySearch(this.keys, 0, this.next, i);
            if (iBinarySearch >= 0) {
                go.Seq.Ref[] refArr = this.objs;
                if (refArr[iBinarySearch] == null) {
                    refArr[iBinarySearch] = ref;
                    this.live++;
                }
                if (refArr[iBinarySearch] == ref) {
                    return;
                }
                throw new java.lang.RuntimeException("replacing an existing ref (with key " + i + ")");
            }
            if (this.next >= this.keys.length) {
                grow();
                iBinarySearch = java.util.Arrays.binarySearch(this.keys, 0, this.next, i);
            }
            int i2 = ~iBinarySearch;
            int i3 = this.next;
            if (i2 < i3) {
                int[] iArr = this.keys;
                int i4 = i2 + 1;
                java.lang.System.arraycopy(iArr, i2, iArr, i4, i3 - i2);
                go.Seq.Ref[] refArr2 = this.objs;
                java.lang.System.arraycopy(refArr2, i2, refArr2, i4, this.next - i2);
            }
            this.keys[i2] = i;
            this.objs[i2] = ref;
            this.live++;
            this.next++;
        }

        private void grow() {
            go.Seq.Ref[] refArr;
            int iRoundPow2 = roundPow2(this.live) * 2;
            int[] iArr = this.keys;
            if (iRoundPow2 > iArr.length) {
                iArr = new int[iArr.length * 2];
                refArr = new go.Seq.Ref[this.objs.length * 2];
            } else {
                refArr = this.objs;
            }
            int i = 0;
            int i2 = 0;
            while (true) {
                int[] iArr2 = this.keys;
                if (i >= iArr2.length) {
                    break;
                }
                go.Seq.Ref ref = this.objs[i];
                if (ref != null) {
                    iArr[i2] = iArr2[i];
                    refArr[i2] = ref;
                    i2++;
                }
                i++;
            }
            for (int i3 = i2; i3 < iArr.length; i3++) {
                iArr[i3] = 0;
                refArr[i3] = null;
            }
            this.keys = iArr;
            this.objs = refArr;
            this.next = i2;
            if (this.live == i2) {
                return;
            }
            throw new java.lang.RuntimeException("bad state: live=" + this.live + ", next=" + this.next);
        }
    }
}
