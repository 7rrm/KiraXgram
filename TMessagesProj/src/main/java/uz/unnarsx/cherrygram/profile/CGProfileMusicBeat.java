/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.profile;


import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArrayList;

/** Recovered from APK Γ (classes.dex), Cherrygram 11.7.0. */
public final class CGProfileMusicBeat {
    // Verified at the inlined VideoPlayer.VisualizerBufferSink DEX callsite.
    public static final long DISPATCH_DELAY_MS = 500L;

    private static final CopyOnWriteArrayList<Listener> f16127 = new CopyOnWriteArrayList<>();

    public boolean f16128;

    public double f16129;

    public int f16130;

    public float[] f16131;

    public float f16132;

    public float f16133;

    public int f16134;

    public boolean f16135;

    public int f16136;

    public float[] f16137;

    public float[] f16138;

    public float f16139;

    public float f16140;

    public float f16141;

    public float[] f16142;

    public float f16143;

    public int f16144;

    public int f16145;

    public float[] f16146;

    public float[] f16147;

    public interface Listener {
        void onBeat(float f);
    }

    public static void dispatch(float f) {
        float fMax = Float.isFinite(f) ? Math.max(0.0f, Math.min(1.0f, f)) : 0.0f;
        Iterator it = f16127.iterator();
        while (it.hasNext()) {
            ((Listener) it.next()).onBeat(fMax);
        }
    }

    public static void removeListener(Listener interfaceC2345) {
        f16127.remove(interfaceC2345);
    }

    public static boolean hasListeners() {
        return !f16127.isEmpty();
    }

    public static void addListener(Listener interfaceC2345) {
        f16127.addIfAbsent(interfaceC2345);
    }

    /* JADX WARN: Code duplicated, block: B:13:0x0019  */
    public void configure(int i, int i2, int i3) {
        if (i3 == 2) {
            this.f16130 = 2;
        } else if (i3 == 3) {
            this.f16130 = 1;
        } else if (i3 == 4) {
            this.f16130 = 4;
        } else if (i3 == 21) {
            this.f16130 = 3;
        } else if (i3 != 22) {
            this.f16130 = 0;
        } else {
            this.f16130 = 4;
        }
        this.f16128 = i3 == 4;
        if (i <= 0 || i2 <= 0 || i2 > 8) {
            i2 = 0;
        }
        this.f16144 = i2;
        int iMax = Math.max(1, i);
        this.f16145 = Math.max(1, iMax / 100);
        double d = iMax;
        this.f16132 = (float) Math.exp((-188.49555921538757d) / d);
        this.f16143 = 1.0f - ((float) Math.exp((-1005.3096491487338d) / d));
        int i4 = this.f16144;
        this.f16147 = new float[i4];
        this.f16131 = new float[i4];
        this.f16137 = new float[i4];
        this.f16142 = new float[i4];
        this.f16138 = new float[i4];
        this.f16146 = new float[i4];
        this.f16134 = 0;
        this.f16136 = 0;
        this.f16129 = 0.0d;
        this.f16133 = 0.0f;
        this.f16140 = 0.0f;
        this.f16141 = 0.0f;
        this.f16139 = 0.03f;
        this.f16135 = true;
    }

    public float consume(ByteBuffer byteBuffer) {
        int i;
        int i2;
        float f;
        float f2;
        float fIntBitsToFloat;
        int i3 = this.f16144 * this.f16130;
        if (i3 == 0) {
            return -1.0f;
        }
        int iLimit = byteBuffer.limit() - i3;
        float fMax = -1.0f;
        for (int iPosition = byteBuffer.position(); iPosition <= iLimit; iPosition += i3) {
            int i4 = 0;
            double d = 0.0d;
            while (true) {
                i = this.f16144;
                if (i4 >= i) {
                    break;
                }
                int i5 = (this.f16130 * i4) + iPosition;
                int i6 = 0;
                int i7 = 0;
                while (true) {
                    i2 = this.f16130;
                    if (i6 >= i2) {
                        break;
                    }
                    i7 |= (byteBuffer.get(i5 + i6) & 255) << (i6 << 3);
                    i6++;
                }
                if (this.f16128) {
                    fIntBitsToFloat = Float.intBitsToFloat(i7);
                } else {
                    if (i2 == 1) {
                        f = i7 - 128;
                        f2 = 128.0f;
                    } else {
                        f = i7 << (32 - (i2 << 3));
                        f2 = 2.14748365E9f;
                    }
                    fIntBitsToFloat = f / f2;
                }
                if (!Float.isFinite(fIntBitsToFloat)) {
                    fIntBitsToFloat = 0.0f;
                }
                float fMax2 = Math.max(-1.0f, Math.min(1.0f, fIntBitsToFloat));
                float[] fArr = this.f16131;
                float f3 = this.f16132;
                float f4 = fArr[i4] + fMax2;
                float[] fArr2 = this.f16147;
                fArr[i4] = f3 * (f4 - fArr2[i4]);
                fArr2[i4] = fMax2;
                float[] fArr3 = this.f16137;
                float f5 = fArr3[i4];
                float f6 = this.f16143;
                float f7 = f5 + ((fArr[i4] - f5) * f6);
                fArr3[i4] = f7;
                float[] fArr4 = this.f16142;
                float f8 = fArr4[i4];
                float f9 = f8 + ((f7 - f8) * f6);
                fArr4[i4] = f9;
                float[] fArr5 = this.f16138;
                float f10 = fArr5[i4];
                float f11 = f10 + ((f9 - f10) * f6);
                fArr5[i4] = f11;
                float[] fArr6 = this.f16146;
                float f12 = fArr6[i4];
                float f13 = f12 + (f6 * (f11 - f12));
                fArr6[i4] = f13;
                d += (double) (f13 * f13);
                i4++;
            }
            this.f16129 += d / ((double) i);
            int i8 = this.f16136 + 1;
            this.f16136 = i8;
            if (i8 == this.f16145) {
                fMax = Math.max(fMax, finishWindow());
                this.f16129 = 0.0d;
                this.f16136 = 0;
            }
        }
        return fMax;
    }

    public final float finishWindow() {
        float fSqrt = (float) Math.sqrt(this.f16129 / ((double) this.f16145));
        float f = this.f16141;
        float f2 = ((fSqrt - f) * 0.5f) + f;
        this.f16141 = f2;
        float f3 = this.f16140;
        this.f16140 = f3 + ((f2 - f3) * 0.04f);
        this.f16139 = Math.max(f2, this.f16139 * 0.995f);
        float f4 = this.f16133 * 0.9f;
        this.f16133 = f4;
        if (f4 < 0.001f) {
            this.f16133 = 0.0f;
        }
        int i = this.f16134;
        if (i > 0) {
            this.f16134 = i - 1;
        }
        if (this.f16141 < Math.max(0.003f, this.f16140 * 1.1f)) {
            this.f16135 = true;
        }
        if (this.f16135 && this.f16134 == 0 && this.f16141 > Math.max(0.0045f, this.f16140 * 1.5f) && this.f16141 - f > Math.max(8.0E-4f, this.f16139 * 0.025f)) {
            this.f16133 = Math.min(1.0f, ((this.f16141 - this.f16140) / Math.max(0.02f, this.f16139)) + 0.65f);
            this.f16134 = 13;
            this.f16135 = false;
        }
        return this.f16133;
    }
}
