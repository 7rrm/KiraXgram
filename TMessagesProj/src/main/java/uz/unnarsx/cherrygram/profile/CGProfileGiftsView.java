/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * Reconstructed for KiraXgram from APK 11.7.0. GPL-3.0-or-later.
 * See ADDITIONAL_TERMS.md and docs/recovery/profile-effects.md.
 */
package uz.unnarsx.cherrygram.profile;
import org.telegram.ui.Components.ButtonBounce;
import org.telegram.ui.Components.AnimatedFloat;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Stars.StarsController;
import org.telegram.messenger.browser.Browser;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

import android.animation.TimeInterpolator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import java.util.ArrayList;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stars.ProfileGiftsView;

public class CGProfileGiftsView extends ProfileGiftsView {

    public final Paint f4389;

    public float f4390;

    private final Path f4391;

    public VelocityTracker f4392;

    public final long f4393;

    public float f4394;

    public boolean f4395;

    public CarouselGift f4396;

    public final Matrix f4397;

    public final Paint f4398;

    public int f4399;

    public boolean f4400;

    public float f4401;

    public long f4402;

    public float f4403;

    public final Paint f4404;

    public final ArrayList f4405;

    public final View f4406;

    public float f4407;

    public final int[] f4408;

    public float f4409;

    public float f4410;

    public final RectF f4411;

    public float f4412;

    public boolean f4413;

    public long f4414;

    public float f4415;

    public final RectF f4416;

    public float f4417;

    public float f4418;

    public float f4419;

    private final Path f4420;

    public final ArrayList f4421;

    public float f4422;

    public float f4423;

    public float f4424;

    public float f4425;

    public float f4426;

    public float f4427;

    public float f4428;

    public final float[] f4429;

    public final int f4430;

    public final ProfileActivity.AvatarImageView f4431;

    public final Paint f4432;

    public final class CarouselGift {

        public CGProfileGiftPhysics f4433;

        public Paint f4435;

        public final TLRPC.Document f4436;

        public final ButtonBounce f4437;

        public float f4438;

        public AnimatedFloat f4439;

        public final RectF f4440 = new RectF();

        public AnimatedEmojiDrawable f4441;

        public final long f4442;

        public final String f4443;

        public float f4444;

        public float f4445;

        public float f4446;

        public final int f4447;

        public float f4448;

        public Paint f4449;

        public LinearGradient f4450;

        public Paint f4451;

        public final long f4452;

        public CarouselGift(TL_stars.TL_starGiftUnique tL_starGiftUnique) {
            this.f4437 = new ButtonBounce(CGProfileGiftsView.this);
            this.f4452 = ((TL_stars.StarGift) tL_starGiftUnique).id;
            TLRPC.Document document = tL_starGiftUnique.getDocument();
            this.f4436 = document;
            this.f4442 = document == null ? 0L : document.id;
            TL_stars.starGiftAttributeBackdrop stargiftattributebackdrop = StarsController.findAttribute(((TL_stars.StarGift) tL_starGiftUnique).attributes, TL_stars.starGiftAttributeBackdrop.class);
            this.f4447 = stargiftattributebackdrop == null ? -7439410 : stargiftattributebackdrop.center_color | (-16777216);
            this.f4443 = ((TL_stars.StarGift) tL_starGiftUnique).slug;
        }

        public void m4767(Canvas canvas, float f) {
            CGProfileGiftsView c0772;
            Canvas canvas2 = canvas;
            if (f <= 0.0f) {
                return;
            }
            float f2 = AndroidUtilities.dp(25.0f);
            canvas2.save();
            canvas2.translate(this.f4448, this.f4446);
            float f3 = this.f4445 * this.f4433.f4550 * this.f4437.getScale(0.06f);
            canvas2.scale(f3, f3);
            if (CGProfileGiftsView.this.f4422 > 0.0f) {
                float f4 = ((CGProfileGiftsView.this.f4419 * 0.6f) + 1.65f) * f2;
                this.f4435.setAlpha(Math.round(f * 255.0f * CGProfileGiftsView.this.getMusicVisibility() * CGProfileGiftsView.this.f4422 * ((CGProfileGiftsView.this.f4419 * 0.75f) + 0.25f)));
                canvas2.save();
                canvas2.scale(f4, f4);
                canvas2.drawCircle(0.0f, 0.0f, 1.0f, this.f4435);
                canvas2.restore();
            }
            canvas2.save();
            this.f4433.m4869(CGProfileGiftsView.this.f4410);
            canvas2.rotate(this.f4433.m4871(CGProfileGiftsView.this.f4410));
            float f5 = this.f4433.f4576 * 0.12f;
            canvas2.scale(f2 / ((0.65f * f5) + 1.0f), f2 * (f5 + 1.0f));
            int i = (int) (255.0f * f);
            this.f4449.setAlpha(i);
            canvas2.drawCircle(0.0f, 0.0f, 1.45f, this.f4449);
            CGProfileGiftPhysics c0817 = this.f4433;
            float[] fArr = c0817.f4570;
            float[] fArr2 = c0817.f4555;
            CGProfileGiftsView.this.f4391.rewind();
            CGProfileGiftsView.this.f4391.moveTo(fArr[0], fArr2[0]);
            int i2 = 0;
            while (true) {
                c0772 = CGProfileGiftsView.this;
                if (i2 >= 16) {
                    break;
                }
                int i3 = (i2 + 15) % 16;
                int i4 = i2 + 1;
                int i5 = i4 % 16;
                int i6 = (i2 + 2) % 16;
                Path path = c0772.f4391;
                float f6 = fArr[i2];
                float f7 = fArr[i5];
                float f8 = ((f7 - fArr[i3]) / 6.0f) + f6;
                float f9 = fArr2[i2];
                float f10 = fArr2[i5];
                path.cubicTo(f8, f9 + ((f10 - fArr2[i3]) / 6.0f), f7 - ((fArr[i6] - f6) / 6.0f), f10 - ((fArr2[i6] - f9) / 6.0f), f7, f10);
                i2 = i4;
            }
            c0772.f4391.close();
            this.f4451.setAlpha(i);
            canvas2.drawPath(CGProfileGiftsView.this.f4391, this.f4451);
            CGProfileGiftsView.this.f4398.setAlpha(i);
            canvas2.drawPath(CGProfileGiftsView.this.f4391, CGProfileGiftsView.this.f4398);
            canvas2.save();
            canvas2.clipPath(CGProfileGiftsView.this.f4391);
            float f11 = CGProfileGiftsView.this.f4410;
            float f12 = (this.f4452 & 1023) * 0.017f;
            for (int i7 = 0; i7 < 16; i7++) {
                float f13 = (i7 * 2.399963f) + f12;
                float f14 = i7 % 2 == 0 ? 0.18f : -0.13f;
                float fSin = (((((float) Math.sin((1.7f * f13) + (f11 * 0.45f))) * 0.5f) + 0.5f) * 0.23f) + 0.62f;
                double d = (f14 * f11) + f13;
                float fCos = ((float) Math.cos(d)) * fSin;
                float fSin2 = ((float) Math.sin(d)) * fSin;
                float fSin3 = (((((float) Math.sin((f11 * 1.9f) + (2.0f * f13))) * 0.5f) + 0.5f) * 0.55f) + 0.45f;
                int i8 = i7 % 4;
                float f15 = (i8 == 0 ? 0.043f : 0.026f) * ((0.2f * fSin3) + 0.8f);
                CGProfileGiftsView.this.f4389.setAlpha((int) (45.0f * f * fSin3));
                canvas2.drawCircle(fCos, fSin2, 2.8f * f15, CGProfileGiftsView.this.f4389);
                CGProfileGiftsView.this.f4389.setAlpha((int) (245.0f * f * fSin3));
                canvas2.drawCircle(fCos, fSin2, f15, CGProfileGiftsView.this.f4389);
                if (i8 == 0) {
                    float f16 = f15 * 1.9f;
                    canvas2.drawLine(fCos - f16, fSin2, fCos + f16, fSin2, CGProfileGiftsView.this.f4389);
                    canvas2 = canvas;
                    canvas2.drawLine(fCos, fSin2 - f16, fCos, fSin2 + f16, CGProfileGiftsView.this.f4389);
                }
            }
            canvas2.restore();
            CGProfileGiftsView.this.f4404.setAlpha((int) (((CGProfileGiftsView.this.f4419 * 45.0f) + 210.0f) * f));
            canvas2.drawPath(CGProfileGiftsView.this.f4391, CGProfileGiftsView.this.f4404);
            canvas2.restore();
            if (this.f4441 != null) {
                CGProfileGiftPhysics c0818 = this.f4433;
                canvas2.translate(c0818.f4564, c0818.f4567);
                canvas2.rotate(this.f4433.f4556);
                int i9 = AndroidUtilities.dp(31.0f);
                int i10 = (-i9) / 2;
                int i11 = i9 / 2;
                this.f4441.setBounds(i10, i10, i11, i11);
                this.f4441.setAlpha(i);
                this.f4441.draw(canvas2);
            }
            canvas2.restore();
        }

        public void m4768(CarouselGift c0773) {
            this.f4451 = c0773.f4451;
            this.f4449 = c0773.f4449;
            this.f4435 = c0773.f4435;
            this.f4450 = c0773.f4450;
            this.f4441 = c0773.f4441;
            this.f4439 = c0773.f4439;
            this.f4433 = c0773.f4433;
        }
    }

    public CGProfileGiftsView(Context context, int i, long j, View view, ProfileActivity.AvatarImageView r19, Theme.ResourcesProvider r20) {
        super(context, i, j, view, r19, r20);
        this.f4391 = new Path();
        Paint paint = new Paint(1);
        this.f4398 = paint;
        Paint paint2 = new Paint(1);
        this.f4404 = paint2;
        Paint paint3 = new Paint(1);
        this.f4389 = paint3;
        this.f4416 = new RectF();
        this.f4420 = new Path();
        this.f4411 = new RectF();
        Paint paint4 = new Paint(1);
        this.f4432 = paint4;
        this.f4397 = new Matrix();
        this.f4429 = new float[]{1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f};
        this.f4421 = new ArrayList();
        this.f4405 = new ArrayList();
        this.f4395 = true;
        this.f4408 = new int[2];
        this.f4399 = -1;
        this.f4430 = i;
        this.f4393 = j;
        this.f4406 = view;
        this.f4431 = r19;
        Shader.TileMode tileMode = Shader.TileMode.CLAMP;
        paint.setShader(new RadialGradient(-0.38f, -0.55f, 1.65f, new int[]{1442840575, 285212671, 16777215, 822083583}, new float[]{0.0f, 0.25f, 0.65f, 1.0f}, tileMode));
        Paint.Style style = Paint.Style.STROKE;
        paint2.setStyle(style);
        paint2.setStrokeWidth(0.035f);
        paint2.setShader(new LinearGradient(-1.0f, -1.0f, 1.0f, 1.0f, new int[]{-285212673, 905969663, -1143293697, -1593835521}, new float[]{0.0f, 0.4f, 0.75f, 1.0f}, tileMode));
        paint3.setColor(-1);
        paint3.setStrokeWidth(0.012f);
        paint4.setStyle(style);
        paint4.setStrokeCap(Paint.Cap.ROUND);
    }

    public static CarouselGift m4744(ArrayList arrayList, long j) {
        for (int i = 0; i < arrayList.size(); i++) {
            if (((CarouselGift) arrayList.get(i)).f4452 == j) {
                return (CarouselGift) arrayList.get(i);
            }
        }
        return null;
    }

    private void m4745() {
        CarouselGift c0773 = this.f4396;
        if (c0773 != null) {
            c0773.f4437.setPressed(false);
            this.f4396.f4433.f4581 = false;
            this.f4396 = null;
        }
        VelocityTracker velocityTracker = this.f4392;
        if (velocityTracker != null) {
            velocityTracker.recycle();
            this.f4392 = null;
        }
        this.f4399 = -1;
        this.f4413 = false;
        this.f4400 = false;
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(false);
        }
    }

    public void dispatchDraw(Canvas canvas) {
        float f = 0.0f;
        boolean z = false;
        int i = 0;
        if (!m4751()) {
            this.f4414 = 0L;
            ArrayList arrayList = this.f4421;
            int size = arrayList.size();
            while (i < size) {
                Object obj = arrayList.get(i);
                i++;
                CarouselGift c0773 = (CarouselGift) obj;
                c0773.f4444 = 0.0f;
                c0773.f4440.setEmpty();
            }
            return;
        }
        float x = this.f4406.getX();
        float y = this.f4406.getY();
        float width = this.f4406.getWidth() * this.f4406.getScaleX();
        float height = this.f4406.getHeight() * this.f4406.getScaleY();
        float f2 = AndroidUtilities.dpf2(96.0f);
        float fMin = Math.min(x, (getWidth() - f2) / 2.0f);
        float fMax = Math.max(y, (this.f4417 - f2) / 2.0f);
        float fMax2 = Math.max(width, f2);
        float fMax3 = Math.max(height, f2);
        float f3 = fMin + (fMax2 / 2.0f);
        float f4 = fMax + (fMax3 / 2.0f);
        float f5 = (width / 2.0f) + x;
        float f6 = (height / 2.0f) + y;
        this.f4416.set(x, y, width + x, height + y);
        this.f4426 = f3;
        this.f4412 = f4;
        float f7 = Utilities.clamp01((this.f4403 - (AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight())) / AndroidUtilities.dp(50.0f));
        long jUptimeMillis = SystemClock.uptimeMillis();
        long j = this.f4414;
        float fMin2 = j == 0 ? 0.0f : Math.min(0.05f, (jUptimeMillis - j) / 1000.0f);
        this.f4414 = jUptimeMillis;
        this.f4410 += fMin2;
        if (!this.f4400) {
            float f8 = this.f4428;
            float f9 = this.f4427;
            this.f4428 = f8 + (f9 * fMin2);
            float fExp = f9 * ((float) Math.exp((-fMin2) / 0.7f));
            this.f4427 = fExp;
            if (Math.abs(fExp) < 0.01f) {
                this.f4427 = 0.0f;
            }
        }
        float f10 = AndroidUtilities.dp(25.0f);
        float fMax4 = Math.max(f10, Math.min(AndroidUtilities.dp(125.0f), (Math.min(f3, getWidth() - f3) - f10) - AndroidUtilities.dp(8.0f)));
        float fMin3 = Math.min(AndroidUtilities.dp(56.0f), (fMax3 * 0.52f) + AndroidUtilities.dp(8.0f));
        this.f4425 = fMax4;
        this.f4423 = fMin3;
        float f11 = AndroidUtilities.dp(1800.0f);
        ArrayList arrayList2 = this.f4421;
        int size2 = arrayList2.size();
        int i2 = 0;
        while (i2 < size2) {
            Object obj2 = arrayList2.get(i2);
            i2++;
            CarouselGift c0774 = (CarouselGift) obj2;
            c0774.f4433.m4875(fMin2, z);
            c0774.f4433.m4863(this.f4410, this.f4428, fMax4, fMin3);
            c0774.f4433.m4861();
            c0774.f4433.m4870(0.0f, f10, false);
            z = false;
            f7 = f7;
            f = 0.0f;
            fMin2 = fMin2;
        }
        float f12 = f7;
        float f13 = fMin2;
        boolean z2 = this.f4400 || this.f4427 != f;
        boolean z3 = m4764() && !z2;
        float f14 = f13;
        while (f14 > 1.0E-6f) {
            float fMin4 = Math.min(f14, 0.004166667f);
            f14 -= fMin4;
            ArrayList arrayList3 = this.f4421;
            int size3 = arrayList3.size();
            int i3 = 0;
            while (i3 < size3) {
                Object obj3 = arrayList3.get(i3);
                i3++;
                CarouselGift c0775 = (CarouselGift) obj3;
                c0775.f4433.m4870(fMin4, f10, z2);
                c0775.f4433.m4861();
                c0775.f4433.m4862(f11);
            }
            if (z3) {
                int i4 = 0;
                while (i4 < this.f4421.size()) {
                    CGProfileGiftPhysics c0817 = ((CarouselGift) this.f4421.get(i4)).f4433;
                    i4++;
                    int i5 = i4;
                    while (i5 < this.f4421.size()) {
                        CGProfileGiftPhysics c0818 = ((CarouselGift) this.f4421.get(i5)).f4433;
                        c0817.m4867(c0818, c0817.f4572 * f10 * c0817.f4550, c0818.f4572 * f10 * c0818.f4550, f11);
                        i5++;
                        z2 = z2;
                    }
                }
            }
            boolean z4 = z2;
            ArrayList arrayList4 = this.f4421;
            int size4 = arrayList4.size();
            int i6 = 0;
            while (i6 < size4) {
                Object obj4 = arrayList4.get(i6);
                i6++;
                CGProfileGiftPhysics c0819 = ((CarouselGift) obj4).f4433;
                float f15 = c0819.f4572 * f10 * c0819.f4550 * 1.3f;
                c0819.m4872(f15 - f3, (getWidth() - f15) - f3, Math.min(f15, this.f4403 / 2.0f) - f4, (this.f4403 - f15) - f4);
                arrayList4 = arrayList4;
                f14 = f14;
            }
            z2 = z4;
        }
        float f16 = 1.0f;
        float musicVisibility = (this.f4419 * 0.15f * getMusicVisibility()) + 1.0f;
        float f17 = Utilities.clamp01((collapseProgress - 0.25f) / 0.25f) * (1.0f - expandProgress);
        this.f4405.clear();
        ArrayList arrayList5 = this.f4421;
        int size5 = arrayList5.size();
        int i7 = 0;
        while (i7 < size5) {
            Object obj5 = arrayList5.get(i7);
            i7++;
            CarouselGift c0776 = (CarouselGift) obj5;
            CGProfileGiftPhysics c08110 = c0776.f4433;
            float f18 = c0776.f4439.set(f16);
            boolean z5 = isOpening;
            float fMin5 = collapseProgress;
            if (!z5) {
                fMin5 = Math.min(f18, fMin5);
            }
            float interpolation = CubicBezierInterpolator.EASE_OUT_QUINT.getInterpolation(fMin5);
            c0776.f4448 = AndroidUtilities.lerp(f5, c08110.f4565 + f3, interpolation);
            c0776.f4446 = AndroidUtilities.lerp(f6, c08110.f4563 + f4, interpolation);
            float f19 = musicVisibility;
            float f20 = AndroidUtilities.lerp(0.3f, 1.0f, interpolation) * AndroidUtilities.lerp(0.5f, 1.0f, f18) * c08110.f4572 * f19;
            c0776.f4445 = f20;
            c0776.f4444 = f18 * (1.0f - expandProgress) * (1.0f - this.f4418) * f12;
            c0776.f4438 = c08110.f4562 >= 0.0f ? f17 : 0.0f;
            float f21 = f20 * f10 * c08110.f4550 * (c08110.f4576 + 1.0f) * 1.07f;
            RectF rectF = c0776.f4440;
            float f22 = c0776.f4448;
            float f23 = f22 - f21;
            float f24 = c0776.f4446;
            float f25 = f10;
            rectF.set(f23, f24 - f21, f22 + f21, f24 + f21);
            int i8 = 0;
            while (i8 < this.f4405.size() && ((CarouselGift) this.f4405.get(i8)).f4433.f4562 < c08110.f4562) {
                i8++;
            }
            this.f4405.add(i8, c0776);
            f16 = 1.0f;
            musicVisibility = f19;
            f10 = f25;
        }
        m4763(canvas, false);
        if (f12 > 0.0f) {
            postInvalidateOnAnimation();
        }
    }

    public float getMusicVisibility() {
        if (this.f4395 && isShown()) {
            return Utilities.clamp01((collapseProgress - 0.5f) / 0.4f) * (1.0f - expandProgress) * (1.0f - this.f4418);
        }
        return 0.0f;
    }

    public void invalidate() {
        super.invalidate();
        if (getParent() instanceof View) {
            ((View) getParent()).invalidate();
        }
    }

    public void onAttachedToWindow() {
        ArrayList arrayList = this.f4421;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ((CarouselGift) obj).f4441.addView(this);
        }
        super.onAttachedToWindow();
    }

    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        m4745();
        this.f4414 = 0L;
        ArrayList arrayList = this.f4421;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            CarouselGift c0773 = (CarouselGift) obj;
            c0773.f4441.removeView(this);
            c0773.f4433.m4864();
        }
    }

    public boolean onTouchEvent(MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            m4745();
            CarouselGift c0773M4759 = m4759(motionEvent.getX(), motionEvent.getY());
            this.f4396 = c0773M4759;
            if (c0773M4759 == null) {
                return false;
            }
            this.f4399 = motionEvent.getPointerId(0);
            this.f4390 = motionEvent.getX();
            float y = motionEvent.getY();
            this.f4409 = y;
            float f = this.f4390;
            CarouselGift c0773 = this.f4396;
            this.f4401 = f - c0773.f4448;
            this.f4394 = y - c0773.f4446;
            c0773.f4437.setPressed(true);
            VelocityTracker velocityTrackerObtain = VelocityTracker.obtain();
            this.f4392 = velocityTrackerObtain;
            velocityTrackerObtain.addMovement(motionEvent);
            getParent().requestDisallowInterceptTouchEvent(true);
            invalidate();
            return true;
        }
        if (this.f4396 == null) {
            return false;
        }
        if (!m4751() || expandProgress > 0.1f || collapseProgress < 0.8f) {
            m4745();
            return true;
        }
        this.f4392.addMovement(motionEvent);
        int iFindPointerIndex = motionEvent.findPointerIndex(this.f4399);
        if (actionMasked == 3 || iFindPointerIndex < 0 || (actionMasked == 6 && motionEvent.getPointerId(motionEvent.getActionIndex()) == this.f4399)) {
            m4745();
        } else if (actionMasked == 2) {
            float x = motionEvent.getX(iFindPointerIndex);
            float y2 = motionEvent.getY(iFindPointerIndex);
            if (!this.f4413 && Math.hypot(x - this.f4390, y2 - this.f4409) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                this.f4413 = true;
                this.f4396.f4437.setPressed(false);
            }
            if (this.f4413) {
                this.f4396.f4433.m4868((x - this.f4426) - this.f4401, (y2 - this.f4412) - this.f4394);
            }
            invalidate();
        } else if (actionMasked == 1) {
            CarouselGift c0774 = this.f4396;
            boolean z = this.f4413;
            if (z) {
                this.f4392.computeCurrentVelocity(1000, AndroidUtilities.dp(1400.0f));
                c0774.f4433.m4866(this.f4392.getXVelocity(this.f4399), this.f4392.getYVelocity(this.f4399), AndroidUtilities.dp(1400.0f));
            }
            m4745();
            if (!z) {
                performClick();
                Browser.openUrl(getContext(), "https://t.me/nft/" + c0774.f4443);
            }
            invalidate();
        }
        return true;
    }

    public void onWindowVisibilityChanged(int i) {
        super.onWindowVisibilityChanged(i);
        this.f4414 = 0L;
        if (i != 0) {
            m4745();
        } else {
            invalidate();
        }
    }

    public void setActionBarActionMode(float f) {
        this.f4418 = f;
        super.setActionBarActionMode(f);
    }

    public void setActive(boolean z) {
        super.setActive(z);
        this.f4395 = z;
        this.f4414 = 0L;
        if (!z) {
            m4745();
        }
        invalidate();
    }

    public void setExpandCoords(float f) {
        this.f4403 = f;
        super.setExpandCoords(f);
    }

    public void update() {
        int i = 0;
        if (CherrygramAppearanceConfig.INSTANCE.getDisablePremiumStatuses() || !MessagesController.getInstance(this.f4430).config.enableGiftsInProfile.get()) {
            m4745();
            ArrayList arrayList = this.f4421;
            int size = arrayList.size();
            while (i < size) {
                Object obj = arrayList.get(i);
                i++;
                ((CarouselGift) obj).f4441.removeView(this);
            }
            this.f4421.clear();
            invalidate();
            return;
        }
        int iMax = Math.max(0, Math.min(12, MessagesController.getInstance(this.f4430).config.stargiftsPinnedToTopLimit.get()));
        ArrayList arrayList2 = new ArrayList(this.f4421);
        this.f4421.clear();
        long j = this.f4393;
        int i2 = this.f4430;
        TLRPC.EmojiStatus emojiStatus = null;
        if (j >= 0) {
            TLRPC.User user = MessagesController.getInstance(i2).getUser(Long.valueOf(this.f4393));
            if (user != null) {
                emojiStatus = user.emoji_status;
            }
        } else {
            TLRPC.Chat chat = MessagesController.getInstance(i2).getChat(Long.valueOf(-this.f4393));
            if (chat != null) {
                emojiStatus = chat.emoji_status;
            }
        }
        long j2 = emojiStatus instanceof TLRPC.TL_emojiStatusCollectible ? ((TLRPC.TL_emojiStatusCollectible) emojiStatus).collectible_id : 0L;
        StarsController.GiftsList r2 = StarsController.getInstance(this.f4430).getProfileGiftsList(this.f4393);
        if (r2 != null) {
            for (int i3 = 0; i3 < r2.gifts.size() && this.f4421.size() < iMax; i3++) {
                TL_stars.SavedStarGift savedStarGift = (TL_stars.SavedStarGift) r2.gifts.get(i3);
                if (!savedStarGift.unsaved && savedStarGift.pinned_to_top) {
                    TL_stars.StarGift tL_starGiftUnique = savedStarGift.gift;
                    if (tL_starGiftUnique instanceof TL_stars.TL_starGiftUnique) {
                        CarouselGift c0773 = new CarouselGift((TL_stars.TL_starGiftUnique) tL_starGiftUnique);
                        long j3 = c0773.f4452;
                        if (j3 != j2 && m4744(this.f4421, j3) == null) {
                            this.f4421.add(c0773);
                        }
                    }
                }
            }
        }
        for (int i4 = 0; i4 < this.f4421.size(); i4++) {
            CarouselGift c0774 = (CarouselGift) this.f4421.get(i4);
            CarouselGift c0773M4744 = m4744(arrayList2, c0774.f4452);
            if (c0773M4744 != null) {
                c0774.m4768(c0773M4744);
                c0774.f4433.m4873(c0774.f4452, i4, this.f4421.size());
            } else {
                c0774.f4433 = new CGProfileGiftPhysics(c0774.f4452, i4, this.f4421.size());
                Paint paint = new Paint(1);
                c0774.f4451 = paint;
                Shader.TileMode tileMode = Shader.TileMode.CLAMP;
                paint.setShader(new RadialGradient(-0.25f, -0.35f, 1.45f, new int[]{Theme.multAlpha(c0774.f4447, 0.45f), Theme.multAlpha(c0774.f4447, 0.7f), Theme.multAlpha(c0774.f4447, 0.95f)}, new float[]{0.0f, 0.55f, 1.0f}, tileMode));
                Paint paint2 = new Paint(1);
                c0774.f4449 = paint2;
                paint2.setShader(new RadialGradient(0.0f, 0.0f, 1.45f, new int[]{Theme.multAlpha(c0774.f4447, 0.35f), Theme.multAlpha(c0774.f4447, 0.12f), Theme.multAlpha(c0774.f4447, 0.0f)}, new float[]{0.0f, 0.65f, 1.0f}, tileMode));
                Paint paint3 = new Paint(1);
                c0774.f4435 = paint3;
                paint3.setShader(new RadialGradient(0.0f, 0.0f, 1.0f, new int[]{Theme.multAlpha(c0774.f4447, 0.65f), Theme.multAlpha(c0774.f4447, 0.3f), Theme.multAlpha(c0774.f4447, 0.0f)}, new float[]{0.0f, 0.48f, 1.0f}, tileMode));
                c0774.f4450 = new LinearGradient(0.0f, 0.0f, 1.0f, 0.0f, new int[]{Theme.multAlpha(c0774.f4447, 0.0f), Theme.multAlpha(c0774.f4447, 0.8f), Theme.multAlpha(Color.rgb(((Color.red(c0774.f4447) << 1) + 255) / 3, ((Color.green(c0774.f4447) << 1) + 255) / 3, ((Color.blue(c0774.f4447) << 1) + 255) / 3), 0.85f), Theme.multAlpha(c0774.f4447, 0.0f)}, new float[]{0.0f, 0.35f, 0.65f, 1.0f}, tileMode);
                TLRPC.Document document = c0774.f4436;
                int i5 = this.f4430;
                if (document != null) {
                    c0774.f4441 = AnimatedEmojiDrawable.make(i5, 0, document);
                } else {
                    c0774.f4441 = AnimatedEmojiDrawable.make(i5, 0, c0774.f4442);
                }
                AnimatedFloat r0 = new AnimatedFloat(this, 0L, 320L, (TimeInterpolator) null);
                c0774.f4439 = r0;
                r0.set(0.0f, true);
                if (isAttachedToWindow()) {
                    c0774.f4441.addView(this);
                }
            }
        }
        int size2 = arrayList2.size();
        while (i < size2) {
            Object obj2 = arrayList2.get(i);
            i++;
            CarouselGift c0775 = (CarouselGift) obj2;
            if (m4744(this.f4421, c0775.f4452) == null) {
                c0775.f4441.removeView(this);
            }
        }
        CarouselGift c0776 = this.f4396;
        if (c0776 != null) {
            CarouselGift c0773M4745 = m4744(this.f4421, c0776.f4452);
            if (c0773M4745 == null) {
                m4745();
            } else {
                c0773M4745.f4437.setPressed(this.f4396.f4437.isPressed());
                this.f4396 = c0773M4745;
            }
        }
        invalidate();
    }

    public final boolean m4751() {
        return this.f4395 && isShown() && getAlpha() > 0.0f && !this.f4421.isEmpty() && expandProgress < 1.0f && collapseProgress > 0.0f && this.f4403 > 0.0f;
    }

    public void drawForeground(Canvas canvas, float f) {
        if (m4751()) {
            int iSave = canvas.save();
            canvas.scale(f, f, this.f4416.centerX(), this.f4416.centerY());
            m4755(canvas);
            canvas.restoreToCount(iSave);
            m4763(canvas, true);
        }
    }

    public void pulseMusic(float f) {
        float musicVisibility = getMusicVisibility();
        if (musicVisibility <= 0.0f || !m4764()) {
            return;
        }
        float f2 = AndroidUtilities.dp(150.0f) * f * musicVisibility;
        ArrayList arrayList = this.f4421;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            CGProfileGiftPhysics c0817 = ((CarouselGift) obj).f4433;
            if (!c0817.f4581) {
                float fHypot = (float) Math.hypot(c0817.f4565, c0817.f4563);
                c0817.m4874(fHypot > 1.0f ? c0817.f4565 / fHypot : 0.0f, fHypot > 1.0f ? c0817.f4563 / fHypot : -1.0f, f2, f);
            }
        }
        invalidate();
    }

    public final boolean m4754(float f, float f2) {
        if (m4751() && m4764() && f2 <= this.f4403 && this.f4425 > 0.0f && this.f4423 > 0.0f) {
            if (m4759(f, f2) != null) {
                return true;
            }
            if (!this.f4416.contains(f, f2) && ((float) Math.hypot((f - this.f4426) / this.f4425, (f2 - this.f4412) / this.f4423)) < 2.6f) {
                return true;
            }
        }
        return false;
    }

    public final void m4755(Canvas canvas) {
        if (expandProgress > 0.1f || collapseProgress < 0.8f) {
            return;
        }
        float scaleX = this.f4406.getScaleX();
        float width = this.f4406.getWidth() * scaleX;
        float height = this.f4406.getHeight() * this.f4406.getScaleY();
        if (width <= 0.0f || height <= 0.0f) {
            return;
        }
        float f = width / 2.0f;
        float x = this.f4406.getX() + f;
        float y = this.f4406.getY() + (height / 2.0f);
        boolean z = this.f4431.hasStories;
        float f2 = f - (z ? AndroidUtilities.dpf2(3.5f) * scaleX : 0.0f);
        float f3 = (f - (AndroidUtilities.dpf2(4.0f) * scaleX)) + AndroidUtilities.dpf2(3.775f);
        int iSave = canvas.save();
        canvas.clipRect(0.0f, 0.0f, getWidth(), this.f4403);
        this.f4420.rewind();
        this.f4420.addCircle(x, y, f2, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(this.f4420);
        m4766(canvas, x, y, f2, false);
        canvas.restore();
        if (z) {
            m4766(canvas, x, y, f3, true);
        }
        this.f4432.setShader(null);
        canvas.restoreToCount(iSave);
    }

    public void setBounds(float f, float f2, float f3, boolean z, int i) {
        this.f4417 = i + f3;
        super.setBounds(f, f2, f3, z, i);
    }

    public boolean isInCarouselZoneOnScreen(float f, float f2) {
        getLocationOnScreen(this.f4408);
        int[] iArr = this.f4408;
        return m4754(f - iArr[0], f2 - iArr[1]);
    }

    public final float m4758(float f, float f2) {
        return (float) Math.atan2((f2 - this.f4412) / this.f4423, (f - this.f4426) / this.f4425);
    }

    public final CarouselGift m4759(float f, float f2) {
        if (m4751() && m4764() && f2 <= this.f4403) {
            for (int size = this.f4405.size() - 1; size >= 0; size--) {
                CarouselGift c0773 = (CarouselGift) this.f4405.get(size);
                if (c0773.f4444 >= 0.1f && c0773.f4440.contains(f, f2) && ((c0773.f4438 >= 0.5f || !this.f4416.contains(f, f2)) && Math.hypot(f - c0773.f4448, f2 - c0773.f4446) <= c0773.f4440.width() / 2.0f)) {
                    return c0773;
                }
            }
        }
        return null;
    }

    public void setMusicState(float f, float f2) {
        if (this.f4419 == f && this.f4422 == f2) {
            return;
        }
        this.f4419 = f;
        this.f4422 = f2;
        invalidate();
    }

    public boolean beginCarouselTouch(MotionEvent motionEvent) {
        if (!m4754(motionEvent.getX(), motionEvent.getY())) {
            return false;
        }
        this.f4424 = motionEvent.getX();
        this.f4415 = motionEvent.getY();
        return true;
    }

    public void dispatchCarouselTouch(MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 2) {
            float fM4758 = m4758(motionEvent.getX(), motionEvent.getY());
            float fAtan2 = (float) Math.atan2(Math.sin(fM4758 - this.f4407), Math.cos(fM4758 - this.f4407));
            this.f4428 += fAtan2;
            float eventTime = (motionEvent.getEventTime() - this.f4402) / 1000.0f;
            if (eventTime > 0.0f) {
                this.f4427 = AndroidUtilities.lerp(this.f4427, fAtan2 / eventTime, 0.5f);
            }
            this.f4407 = fM4758;
            this.f4402 = motionEvent.getEventTime();
            invalidate();
            return;
        }
        if (actionMasked == 1 || actionMasked == 3) {
            this.f4400 = false;
            if (motionEvent.getEventTime() - this.f4402 > 80) {
                this.f4427 = 0.0f;
            }
            this.f4427 = Math.max(-12.0f, Math.min(12.0f, this.f4427));
            getParent().requestDisallowInterceptTouchEvent(false);
            invalidate();
        }
    }

    public final void m4763(Canvas canvas, boolean z) {
        canvas.save();
        canvas.clipRect(0.0f, 0.0f, getWidth(), this.f4403);
        ArrayList arrayList = this.f4405;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            CarouselGift c0773 = (CarouselGift) obj;
            float f = c0773.f4438;
            if (!z) {
                f = 1.0f - f;
            }
            if (f > 0.0f) {
                c0773.m4767(canvas, c0773.f4444 * f * (z ? getAlpha() : 1.0f));
            }
        }
        canvas.restore();
    }

    public final boolean m4764() {
        return collapseProgress >= 0.8f && expandProgress <= 0.1f && this.f4418 <= 0.1f;
    }

    public int checkCarouselDrag(MotionEvent motionEvent) {
        float x = motionEvent.getX() - this.f4424;
        float y = motionEvent.getY() - this.f4415;
        if (Math.hypot(x, y) < ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
            return 0;
        }
        if (Math.abs(x) <= Math.abs(y)) {
            return -1;
        }
        this.f4400 = true;
        this.f4427 = 0.0f;
        this.f4407 = m4758(this.f4424, this.f4415);
        this.f4402 = motionEvent.getEventTime();
        getParent().requestDisallowInterceptTouchEvent(true);
        return 1;
    }

    public final void m4766(Canvas canvas, float f, float f2, float f3, boolean z) {
        float f4 = AndroidUtilities.dp(45.0f);
        float alpha = getAlpha() * this.f4406.getAlpha();
        this.f4411.set(f - f3, f2 - f3, f + f3, f2 + f3);
        ArrayList arrayList = this.f4405;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            CarouselGift c0773 = (CarouselGift) obj;
            float f5 = c0773.f4448 - f;
            double d = f5;
            double d2 = c0773.f4446 - f2;
            float fHypot = (((float) Math.hypot(d, d2)) - f3) - ((AndroidUtilities.dp(25.0f) * c0773.f4445) * c0773.f4433.f4550);
            if (fHypot <= f4) {
                float fMax = 1.0f - (Math.max(0.0f, fHypot) / f4);
                float f6 = fMax * fMax;
                float f7 = c0773.f4444 * alpha * f6;
                if (f7 > 0.01f) {
                    float fAtan2 = (float) Math.atan2(d2, d);
                    float f8 = (f6 * 8.0f) + 36.0f;
                    float radians = (float) Math.toRadians(f8);
                    float degrees = ((float) Math.toDegrees(fAtan2)) - f8;
                    double d3 = fAtan2 - radians;
                    float fCos = f + (((float) Math.cos(d3)) * f3);
                    float fSin = f2 + (((float) Math.sin(d3)) * f3);
                    double d4 = fAtan2 + radians;
                    float fCos2 = f + (((float) Math.cos(d4)) * f3);
                    float fSin2 = f2 + (((float) Math.sin(d4)) * f3);
                    float[] fArr = this.f4429;
                    float f9 = fCos2 - fCos;
                    fArr[0] = f9;
                    fArr[1] = fSin - fSin2;
                    fArr[2] = fCos;
                    fArr[3] = fSin2 - fSin;
                    fArr[4] = f9;
                    fArr[5] = fSin;
                    this.f4397.setValues(fArr);
                    c0773.f4450.setLocalMatrix(this.f4397);
                    this.f4432.setShader(c0773.f4450);
                    Paint paint = this.f4432;
                    if (z) {
                        paint.setStrokeWidth(AndroidUtilities.dpf2(6.0f));
                        this.f4432.setAlpha((int) (76.5f * f7));
                        float f10 = f8 * 2.0f;
                        canvas.drawArc(this.f4411, degrees, f10, false, this.f4432);
                        this.f4432.setStrokeWidth(AndroidUtilities.dpf2(2.5f));
                        this.f4432.setAlpha((int) (229.5f * f7));
                        canvas.drawArc(this.f4411, degrees, f10, false, this.f4432);
                        this.f4432.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
                        this.f4432.setAlpha((int) (f7 * 153.0f));
                        canvas.drawArc(this.f4411, degrees, f10, false, this.f4432);
                    } else {
                        paint.setStrokeWidth(AndroidUtilities.dpf2(4.5f));
                        this.f4432.setAlpha((int) (89.25f * f7));
                        float f11 = f8 * 2.0f;
                        canvas.drawArc(this.f4411, degrees, f11, false, this.f4432);
                        this.f4432.setStrokeWidth(AndroidUtilities.dpf2(2.4f));
                        this.f4432.setAlpha((int) (178.5f * f7));
                        canvas.drawArc(this.f4411, degrees, f11, false, this.f4432);
                        this.f4432.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
                        this.f4432.setAlpha((int) (f7 * 127.5f));
                        canvas.drawArc(this.f4411, degrees, f11, false, this.f4432);
                    }
                    i = i;
                }
            }
        }
    }
}
