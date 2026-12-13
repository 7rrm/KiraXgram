/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * Reconstructed for KiraXgram from APK 11.7.0. GPL-3.0-or-later.
 * See ADDITIONAL_TERMS.md and docs/recovery/profile-effects.md.
 */
package uz.unnarsx.cherrygram.profile;

public final class CGProfileGiftPhysics {

    public float f4546;

    public float f4547;

    public final float f4548;

    public final float f4549;

    public float f4551;

    public float f4552;

    public float f4553;

    public float f4554;

    public float f4556;

    public float f4557;

    public final float f4558;

    public float f4559;

    public float f4560;

    public float f4561;

    public float f4562;

    public float f4563;

    public float f4564;

    public float f4565;

    public float f4566;

    public float f4567;

    public float f4568;

    public float f4569;

    public float f4571;

    public float f4572;

    public boolean f4573;

    public float f4574;

    public float f4575;

    public float f4576;

    public float f4577;

    public float f4578;

    public float f4579;

    public float f4580;

    public boolean f4581;

    public float f4582;

    public float f4583;

    public float f4584;

    public float f4585;

    public float f4586;

    public final float[] f4570 = new float[16];

    public final float[] f4555 = new float[16];

    public float f4550 = 1.0f;

    public CGProfileGiftPhysics(long j, int i, int i2) {
        this.f4558 = m4860(m4859(25214903917L ^ j)) * 6.2831855f;
        m4873(j, i, i2);
        m4875(0.0f, true);
        float f = ((((j >>> 29) ^ j) ^ (j << 17)) & 65535) / 65535.0f;
        this.f4549 = 6.2831855f * f;
        this.f4548 = (f - 0.5f) * 1.1f;
    }

    public static float m4858(float f, float f2, float f3) {
        return Math.max(f2, Math.min(f3, f));
    }

    public static long m4859(long j) {
        long j2 = (j ^ (j >>> 30)) * (-4658895280553007687L);
        long j3 = (j2 ^ (j2 >>> 27)) * (-7723592293110705685L);
        return j3 ^ (j3 >>> 31);
    }

    public static float m4860(long j) {
        return (j >>> 40) / 1.6777216E7f;
    }

    public void m4861() {
        if (this.f4581) {
            this.f4562 = 2.0f;
            return;
        }
        float fMin = Math.min(1.0f, this.f4560 / 0.35f);
        float f = this.f4574;
        this.f4562 = f + ((this.f4577 - f) * fMin);
    }

    public void m4862(float f) {
        float fHypot = (float) Math.hypot(this.f4583, this.f4559);
        if (fHypot <= f || fHypot <= 0.0f) {
            return;
        }
        float f2 = f / fHypot;
        this.f4583 *= f2;
        this.f4559 *= f2;
    }

    public void m4863(float f, float f2, float f3, float f4) {
        double d = this.f4586 + (0.28f * f) + f2;
        float fSin = (float) Math.sin(d);
        float fCos = ((float) Math.cos(d)) * f3 * this.f4552 * ((((float) Math.sin((0.8f * f) + this.f4558)) * 0.02f) + 1.0f);
        float f5 = fSin * f4 * this.f4566;
        float fSin2 = (float) Math.sin(this.f4578);
        float fCos2 = (float) Math.cos(this.f4578);
        this.f4574 = fSin;
        float f6 = 1.0f / (1.0f - (fSin * 0.11f));
        this.f4553 = ((fCos * fCos2) - (f5 * fSin2)) * f6;
        this.f4579 = (((fCos * fSin2) + (f5 * fCos2)) * f6) + (this.f4569 * f4) + (((float) Math.sin((f * 1.1f) + this.f4558)) * f4 * 0.025f);
        this.f4572 = this.f4584 * ((this.f4574 * 0.16f) + 0.86f);
    }

    public void m4864() {
        this.f4573 = false;
        this.f4581 = false;
        this.f4560 = 0.0f;
    }

    public final void m4865(float f) {
        if (this.f4560 <= 0.0f || this.f4581) {
            this.f4577 = m4858(this.f4562, -1.0f, 1.0f);
        }
        this.f4560 = Math.max(this.f4560, (f * 0.95f) + 0.45f);
    }

    public void m4866(float f, float f2, float f3) {
        this.f4581 = false;
        this.f4583 = f;
        this.f4559 = f2;
        m4862(f3);
        this.f4577 = m4858(this.f4562, -1.0f, 1.0f);
        m4865(Math.min(1.0f, ((float) Math.hypot(this.f4583, this.f4559)) / Math.max(1.0f, f3)));
    }

    public void m4867(CGProfileGiftPhysics c0817, float f, float f2, float f3) {
        if (f <= 0.0f || f2 <= 0.0f) {
            return;
        }
        if (this.f4581 && c0817.f4581) {
            return;
        }
        float f4 = this.f4562;
        if (f4 >= -0.15f || c0817.f4562 <= 0.15f) {
            if (f4 <= 0.15f || c0817.f4562 >= -0.15f) {
                float f5 = c0817.f4565 - this.f4565;
                float f6 = c0817.f4563 - this.f4563;
                float f7 = f + f2;
                float f8 = (f5 * f5) + (f6 * f6);
                if (f8 < f7 * f7) {
                    float fSqrt = (float) Math.sqrt(f8);
                    float f9 = fSqrt > 0.001f ? f5 / fSqrt : 1.0f;
                    float f10 = fSqrt > 0.001f ? f6 / fSqrt : 0.0f;
                    float f11 = this.f4581 ? 0.0f : 1.0f / (f * f);
                    float f12 = c0817.f4581 ? 0.0f : 1.0f / (f2 * f2);
                    float f13 = f11 + f12;
                    if (f13 > 0.0f) {
                        float fMax = (Math.max(0.0f, (f7 - fSqrt) - (0.01f * f7)) * 0.85f) / f13;
                        float f14 = f9 * fMax;
                        this.f4565 -= f14 * f11;
                        float f15 = fMax * f10;
                        this.f4563 -= f15 * f11;
                        c0817.f4565 += f14 * f12;
                        c0817.f4563 += f15 * f12;
                        float f16 = c0817.f4583;
                        float f17 = this.f4583;
                        float f18 = c0817.f4559;
                        float f19 = this.f4559;
                        float f20 = ((f16 - f17) * f9) + ((f18 - f19) * f10);
                        if (f20 < 0.0f) {
                            float f21 = ((-1.8f) * f20) / f13;
                            float f22 = f9 * f21;
                            this.f4583 = f17 - (f22 * f11);
                            float f23 = f21 * f10;
                            this.f4559 = f19 - (f11 * f23);
                            c0817.f4583 += f22 * f12;
                            c0817.f4559 += f23 * f12;
                            m4862(f3);
                            c0817.m4862(f3);
                            float f24 = -f20;
                            if (f24 > f7 * 0.75f) {
                                float fMin = Math.min(1.0f, f24 / Math.max(1.0f, f3 * 0.65f));
                                if (!this.f4581) {
                                    m4865(fMin);
                                }
                                if (!c0817.f4581) {
                                    c0817.m4865(fMin);
                                }
                                float f25 = (fMin * 0.16f) + 0.08f;
                                this.f4576 = Math.max(this.f4576, f25);
                                c0817.f4576 = Math.max(c0817.f4576, f25);
                                float fAtan2 = (float) Math.atan2(f10, f9);
                                this.f4585 = fAtan2;
                                c0817.f4585 = fAtan2 + 3.1415927f;
                            }
                        }
                    }
                }
            }
        }
    }

    public void m4868(float f, float f2) {
        if (!this.f4581) {
            this.f4560 = 0.0f;
        }
        this.f4546 = f;
        this.f4571 = f2;
        this.f4581 = true;
    }

    public void m4869(float f) {
        float f2 = (f * 0.8f) + this.f4549;
        float fSin = (((float) Math.sin(f2)) * 0.012f) + 1.0f;
        for (int i = 0; i < 16; i++) {
            float f3 = (float) (((((double) i) * 3.141592653589793d) * 2.0d) / 16.0d);
            float fSin2 = (((float) Math.sin((2.0f * f3) + f2)) * 0.035f) + 1.0f + (((float) Math.sin(((3.0f * f3) - (0.7f * f2)) + this.f4549)) * 0.009f);
            double d = f3;
            this.f4570[i] = ((float) Math.sin(d)) * fSin2 * fSin;
            this.f4555[i] = ((-((float) Math.cos(d))) * fSin2) / fSin;
        }
    }

    public void m4870(float f, float f2, boolean z) {
        float f3;
        float f4;
        if (!this.f4573) {
            this.f4565 = this.f4553;
            this.f4563 = this.f4579;
            this.f4568 = 0.0f;
            this.f4554 = 0.0f;
            this.f4567 = 0.0f;
            this.f4564 = 0.0f;
            this.f4559 = 0.0f;
            this.f4583 = 0.0f;
            this.f4550 = 1.0f;
            this.f4556 = 0.0f;
            this.f4576 = 0.0f;
            this.f4575 = 0.0f;
            boolean z2 = this.f4581;
            if (!z2) {
                this.f4560 = 0.0f;
            }
            this.f4573 = true;
            if (!z2) {
                return;
            }
        }
        float fMax = Math.max(0.0f, Math.min(f, 0.05f));
        while (fMax > 0.0f) {
            float fMin = Math.min(fMax, 0.008333334f);
            fMax -= fMin;
            boolean z3 = this.f4581;
            float f5 = z3 ? this.f4546 : this.f4553;
            float f6 = z3 ? this.f4571 : this.f4579;
            float fMax2 = Math.max(0.0f, this.f4560 - fMin);
            this.f4560 = fMax2;
            float fMin2 = 1.0f - Math.min(1.0f, fMax2 / 0.65f);
            boolean z4 = this.f4581;
            float f7 = z4 ? 190.0f : (30.0f * fMin2) + 8.0f;
            float f8 = z4 ? 23.0f : (fMin2 * 5.7f) + 1.8f;
            if (!z || z4) {
                float f9 = this.f4583;
                float f10 = this.f4565;
                float f11 = ((((f5 - f10) * f7) - (f9 * f8)) * fMin) + f9;
                this.f4583 = f11;
                float f12 = this.f4559;
                float f13 = this.f4563;
                f3 = f12 + ((((f6 - f13) * f7) - (f8 * f12)) * fMin);
                this.f4559 = f3;
                this.f4565 = f10 + (f11 * fMin);
                this.f4563 = f13 + (f3 * fMin);
                f4 = f11;
            } else {
                float fExp = 1.0f - ((float) Math.exp((-fMin) / 0.03f));
                float f14 = this.f4565;
                float f15 = ((f5 - f14) * fExp) + f14;
                float f16 = this.f4563;
                float f17 = ((f6 - f16) * fExp) + f16;
                f4 = (f15 - f14) / fMin;
                this.f4583 = f4;
                f3 = (f17 - f16) / fMin;
                this.f4559 = f3;
                this.f4565 = f15;
                this.f4563 = f17;
            }
            float f18 = this.f4575;
            float f19 = this.f4581 ? 1.7f : 1.0f;
            float f20 = this.f4550;
            float f21 = f18 + ((((f19 - f20) * 100.0f) * fMin) - ((13.0f * f18) * fMin));
            this.f4575 = f21;
            this.f4550 = f20 + (f21 * fMin);
            float fHypot = (float) Math.hypot(f4, f3);
            float fMin3 = Math.min(0.28f, fHypot / Math.max(1.0f, 42.0f * f2));
            float f22 = this.f4576;
            this.f4576 = f22 + ((fMin3 - f22) * Math.min(1.0f, fMin * 14.0f));
            if (fHypot > 0.15f * f2) {
                this.f4585 = (float) Math.atan2(this.f4559, this.f4583);
            }
            float f23 = (-f2) * 0.2f;
            float f24 = 0.2f * f2;
            float fM4858 = m4858((-this.f4583) * 0.013f, f23, f24);
            float fM4859 = m4858((-this.f4559) * 0.013f, f23, f24);
            float f25 = this.f4554;
            float f26 = this.f4564;
            float f27 = f25 + ((((fM4858 - f26) * 85.0f) - (f25 * 12.0f)) * fMin);
            this.f4554 = f27;
            float f28 = this.f4568;
            float f29 = this.f4567;
            float f30 = f28 + ((((fM4859 - f29) * 85.0f) - (12.0f * f28)) * fMin);
            this.f4568 = f30;
            this.f4564 = f26 + (f27 * fMin);
            this.f4567 = f29 + (f30 * fMin);
            this.f4556 += (m4858((-this.f4583) / Math.max(1.0f, 2.0f * f2), -14.0f, 14.0f) - this.f4556) * Math.min(1.0f, fMin * 10.0f);
        }
    }

    public float m4871(float f) {
        float fSin = this.f4548 + (((float) Math.sin((f * 0.38f) + this.f4549)) * 0.16f);
        float fMax = Math.max(0.0f, Math.min(1.0f, (this.f4576 - 0.055f) / 0.225f));
        double d = (this.f4585 + 1.5707964f) - fSin;
        return (float) Math.toDegrees(fSin + (((float) Math.atan2(Math.sin(d), Math.cos(d))) * fMax));
    }

    public void m4872(float f, float f2, float f3, float f4) {
        if (f > f2 || f3 > f4) {
            return;
        }
        float f5 = this.f4565;
        if (f5 < f || f5 > f2) {
            this.f4565 = m4858(f5, f, f2);
            this.f4583 *= -0.35f;
        }
        float f6 = this.f4563;
        if (f6 < f3 || f6 > f4) {
            this.f4563 = m4858(f6, f3, f4);
            this.f4559 *= -0.35f;
        }
        if (this.f4581) {
            this.f4546 = m4858(this.f4546, f, f2);
            this.f4571 = m4858(this.f4571, f3, f4);
        }
    }

    public void m4873(long j, int i, int i2) {
        float f;
        float f2;
        float f3;
        float f4;
        long jM4859 = m4859(j ^ (((long) i) * (-7046029254386353131L)));
        this.f4580 = (float) ((((((double) i) * 3.141592653589793d) * 2.0d) / ((double) Math.max(1, i2))) - 1.5707963267948966d);
        int i3 = i % 3;
        if (i3 == 0) {
            f = 1.14f;
            f2 = 0.96f;
            f3 = -0.12f;
            f4 = 0.04f;
        } else if (i3 != 1) {
            f = 0.98f;
            f2 = 1.06f;
            f4 = 0.16f;
            f3 = -0.04f;
        } else {
            f2 = 0.86f;
            f4 = -0.22f;
            f3 = 0.08f;
            f = 0.88f;
        }
        long jM48510 = m4859(jM4859);
        this.f4551 = f + ((m4860(jM48510) - 0.5f) * 0.06f);
        long jM48511 = m4859(jM48510);
        this.f4582 = f2 + ((m4860(jM48511) - 0.5f) * 0.06f);
        long jM48512 = m4859(jM48511);
        this.f4557 = f4 + ((m4860(jM48512) - 0.5f) * 0.04f);
        long jM48513 = m4859(jM48512);
        this.f4561 = f3 + ((m4860(jM48513) - 0.5f) * 0.04f);
        this.f4547 = (m4860(m4859(jM48513)) * 0.14f) + 0.88f;
    }

    public void m4874(float f, float f2, float f3, float f4) {
        this.f4583 += f * f3;
        this.f4559 += f2 * f3;
        this.f4575 += f4 * 2.0f;
    }

    public void m4875(float f, boolean z) {
        float fExp = z ? 1.0f : 1.0f - ((float) Math.exp((-f) / 0.35f));
        float f2 = this.f4586;
        this.f4586 = f2 + (((float) Math.atan2(Math.sin(this.f4580 - f2), Math.cos(this.f4580 - this.f4586))) * fExp);
        float f3 = this.f4552;
        this.f4552 = f3 + ((this.f4551 - f3) * fExp);
        float f4 = this.f4566;
        this.f4566 = f4 + ((this.f4582 - f4) * fExp);
        float f5 = this.f4578;
        this.f4578 = f5 + ((this.f4561 - f5) * fExp);
        float f6 = this.f4569;
        this.f4569 = f6 + ((this.f4557 - f6) * fExp);
        float f7 = this.f4584;
        this.f4584 = f7 + ((this.f4547 - f7) * fExp);
    }
}
