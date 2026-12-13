/*
 * Cherrygram for Android — github.com/arsLan4k1390 and contributors, 2022-2026.
 * KiraXgram reconstruction of APK class ߐ. GPL-3.0-or-later.
 * See LICENSE, ADDITIONAL_TERMS.md and docs/recovery/camera-slider.md.
 */
package uz.unnarsx.cherrygram.camera;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import uz.unnarsx.cherrygram.helpers.ui.FontHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;


import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.animation.PathInterpolator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;



public class CherryZoomSliderView extends View {

    public static final double f3410 = 0.6931471805599453d;

    public int f3416;

    public final RectF f3417;

    public float f3418;

    public final RectF f3419;

    public int f3420;

    public boolean f3421;

    public float f3422;

    public int f3423;

    public final SpringAnimation f3424;

    public final Paint f3425;

    public final Paint f3426;

    public float f3427;

    public long f3428;

    public final Paint f3429;

    public float f3430;

    public final int f3431;

    public int f3432;

    public boolean f3433;

    public int[] f3434;

    public float[] f3435;

    public final RectF f3436;

    public float[] f3437;

    public float f3438;

    public final RectF f3439;

    public final Paint f3440;

    public final SpringAnimation f3441;

    public BlurredBackgroundDrawable f3442;

    public boolean f3443;

    public int f3444;

    public final Paint f3445;

    public int f3446;

    public VelocityTracker f3447;

    public final RectF f3448;

    public float[] f3449;

    public boolean f3450;

    public float f3451;

    public int f3452;

    public boolean f3453;

    public int f3454;

    public float f3455;

    public ZoomController f3456;

    public int f3457;

    public BlurredBackgroundDrawable f3458;

    public final Paint f3459;

    public float f3460;

    public Drawable f3461;

    public ValueAnimator f3462;

    public final Paint f3463;

    public long f3464;

    public long f3465;

    public float f3466;

    public Drawable f3467;

    public float f3468;

    public final RectF f3469;

    public final Paint f3470;

    public float f3471;

    public final RectF f3472;

    public float f3473;

    public final Paint f3474;

    public BlurredBackgroundColorProvider f3475;

    public final Runnable f3476;

    public float f3477;

    public final RectF f3478;

    public final Runnable f3479;

    public float f3480;

    public final Runnable f3481;

    public final Paint f3482;

    public long f3483;

    public final RectF f3484;

    public long f3485;

    public int f3486;

    public int f3487;

    public float f3488;

    public int f3489;

    public boolean f3490;

    public OnPresetSelectedListener f3491;

    public int f3492;

    public final SparseArray f3493;

    public final Runnable f3494;

    public BlurredBackgroundDrawableViewFactory f3495;

    public final Runnable f3496;

    public boolean f3497;

    public boolean f3498;

    public final Paint f3499;

    public float f3500;

    public int f3501;

    public float f3502;

    public float f3503;

    public int f3504;

    public Drawable f3505;

    public boolean f3506;

    public int f3507;

    public boolean f3508;

    public float f3509;

    public ValueAnimator f3510;

    public static final TimeInterpolator f3413 = new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f);

    public static final TimeInterpolator f3415 = new CubicBezierInterpolator(0.4d, 0.0d, 0.2d, 1.0d);

    public static final PorterDuffXfermode f3411 = new PorterDuffXfermode(PorterDuff.Mode.DST_IN);

    public static final FloatPropertyCompat<CherryZoomSliderView> f3412 = new C0377("controlWidth");

    public static final FloatPropertyCompat<CherryZoomSliderView> f3414 = new C0382("selectorOffset");

    public class C0376 extends AnimatorListenerAdapter {

        public final CherryZoomSliderView f3511;

        public final boolean f3512;

        public final boolean f3513;

        public final float f3514;

        public boolean f3515;

        public C0376(CherryZoomSliderView c0375, float f, boolean z, boolean z2) {
            this.f3514 = f;
            this.f3513 = z;
            this.f3512 = z2;
            this.f3511 = c0375;
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
            this.f3515 = true;
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            if (!this.f3515 && Math.abs(this.f3511.f3455 - this.f3514) > 1.0E-4f) {
                CherryZoomSliderView.this.m3555(this.f3514, this.f3513, !this.f3512);
            }
            if (this.f3511.f3510 == animator) {
                this.f3511.f3510 = null;
                this.f3511.f3422 = Float.NaN;
                CherryZoomSliderView.this.m3550(true);
            }
        }
    }

    public static class C0377 extends FloatPropertyCompat<CherryZoomSliderView> {
        public C0377(String str) {
            super(str);
        }

        public float getValue(CherryZoomSliderView c0375) {
            return c0375.f3502;
        }

        public void setValue(CherryZoomSliderView c0375, float f) {
            c0375.f3502 = Math.max(0.0f, f);
            c0375.invalidate();
        }
    }

    public class RunnableC0378 implements Runnable {
        public RunnableC0378() {
        }

        @Override // java.lang.Runnable
        public void run() {
            if (!CherryZoomSliderView.this.f3421 || CherryZoomSliderView.this.f3450 || CherryZoomSliderView.this.f3506) {
                return;
            }
            CherryZoomSliderView.this.m3565(6);
            CherryZoomSliderView.this.f3433 = true;
            CherryZoomSliderView c0375 = CherryZoomSliderView.this;
            c0375.m3554(c0375.f3480);
            CherryZoomSliderView.this.m3548(true, true);
        }
    }

    public class RunnableC0379 implements Runnable {
        public RunnableC0379() {
        }

        @Override // java.lang.Runnable
        public void run() {
            if (!CherryZoomSliderView.this.f3506 || CherryZoomSliderView.this.f3508) {
                return;
            }
            CherryZoomSliderView.this.m3548(false, true);
        }
    }

    public class RunnableC0380 implements Runnable {
        public RunnableC0380() {
        }

        @Override // java.lang.Runnable
        public void run() {
            CherryZoomSliderView.this.f3498 = true;
            int i = CherryZoomSliderView.this.f3501;
            CherryZoomSliderView c0375 = CherryZoomSliderView.this;
            if (i == -1) {
                c0375.m3529(-c0375.getDynamicZoomStep(), false);
                CherryZoomSliderView.this.postDelayed(this, 60L);
            } else if (c0375.f3501 == 1) {
                CherryZoomSliderView c0376 = CherryZoomSliderView.this;
                c0376.m3529(c0376.getDynamicZoomStep(), false);
                CherryZoomSliderView.this.postDelayed(this, 60L);
            }
        }
    }

    public interface OnPresetSelectedListener {
        void onPresetSelected(float f);
    }

    public static class C0382 extends FloatPropertyCompat<CherryZoomSliderView> {
        public C0382(String str) {
            super(str);
        }

        public float getValue(CherryZoomSliderView c0375) {
            return c0375.f3473;
        }

        public void setValue(CherryZoomSliderView c0375, float f) {
            c0375.f3473 = f;
            c0375.invalidate();
        }
    }

    public class C0383 extends AnimatorListenerAdapter {
        public C0383() {
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            if (CherryZoomSliderView.this.f3462 == animator) {
                CherryZoomSliderView.this.f3462 = null;
            }
        }
    }

    public interface ZoomController {
        float getMaxZoomRatio();

        float getMinZoomRatio();

        float getZoomRatio();

        void setZoomRatio(float f);

        float[] getLensRatios();

        void setSelectedPreset(float f);

        boolean isLensSwitching();

        void setOnZoomStateChanged(Runnable runnable);

        boolean isFrontface();

        float[] getZoomPresets();
    }

    public CherryZoomSliderView(Context context, Theme.ResourcesProvider r7, boolean z) {
        super(context);
        this.f3474 = new Paint(1);
        this.f3470 = new Paint(1);
        this.f3440 = new Paint(129);
        this.f3426 = new Paint(129);
        this.f3425 = new Paint(1);
        this.f3463 = new Paint(1);
        this.f3459 = new Paint(129);
        this.f3499 = new Paint(1);
        this.f3445 = new Paint(1);
        this.f3429 = new Paint(129);
        this.f3482 = new Paint(1);
        this.f3478 = new RectF();
        this.f3439 = new RectF();
        this.f3469 = new RectF();
        this.f3417 = new RectF();
        this.f3472 = new RectF();
        this.f3448 = new RectF();
        this.f3484 = new RectF();
        this.f3436 = new RectF();
        this.f3419 = new RectF();
        this.f3477 = AndroidUtilities.dp(44.0f);
        this.f3493 = new SparseArray();
        this.f3466 = 0.5f;
        this.f3503 = 30.0f;
        this.f3455 = 1.0f;
        this.f3449 = new float[]{0.5f, 1.0f, 2.0f, 5.0f};
        this.f3435 = new float[]{0.5f, 1.0f, 2.0f, 5.0f, 10.0f, 30.0f};
        this.f3434 = new int[0];
        this.f3492 = -1;
        this.f3418 = 1.0f;
        this.f3416 = -1;
        this.f3432 = Integer.MIN_VALUE;
        this.f3504 = Integer.MIN_VALUE;
        this.f3489 = -1;
        this.f3481 = new RunnableC0378();
        this.f3476 = new RunnableC0379();
        this.f3501 = 0;
        this.f3496 = new RunnableC0380();
        this.f3494 = new Runnable() { // from class: 㦜
            @Override // java.lang.Runnable
            public final void run() {
                CherryZoomSliderView.this.m3519();
            }
        };
        this.f3479 = new Runnable() { // from class: ᳪ
            @Override // java.lang.Runnable
            public final void run() {
                CherryZoomSliderView.this.m3589();
            }
        };
        this.f3438 = Float.NaN;
        this.f3460 = Float.NaN;
        this.f3471 = Float.NaN;
        this.f3422 = Float.NaN;
        this.f3431 = ViewConfiguration.get(context).getScaledTouchSlop();
        this.f3430 = Math.max(1.0f, Math.round(AndroidUtilities.dp(8.0f)));
        this.f3424 = m3538(f3412, 1.0f, 3800.0f, AndroidUtilities.dp(0.1f));
        this.f3441 = m3538(f3414, 0.8f, 800.0f, 1.0f);
        m3544();
        m3551();
        int iM3581 = m3581(this.f3455);
        this.f3423 = iM3581;
        this.f3473 = m3516(iM3581);
        this.f3502 = getCompactWidth();
        setClickable(true);
        setFocusable(true);
        m3530(r7, z);
        setZoomButtonIcons(r7);
    }

    private float getBubbleHeight() {
        Paint.FontMetricsInt fontMetricsInt = this.f3429.getFontMetricsInt();
        return (fontMetricsInt.descent - fontMetricsInt.ascent) + (AndroidUtilities.dp(6.0f) * 2.0f);
    }

    private float getCompactWidth() {
        return this.f3477 * this.f3449.length;
    }

    private float getCurrentXVelocity() {
        VelocityTracker velocityTracker = this.f3447;
        if (velocityTracker == null) {
            return 0.0f;
        }
        velocityTracker.computeCurrentVelocity(1000);
        return this.f3447.getXVelocity();
    }

    public float getDynamicZoomStep() {
        float fMin = Math.min(1.0f, Math.max(0L, (SystemClock.uptimeMillis() - this.f3465) - 400) / 1500.0f);
        return (fMin * fMin * 2.0f) + 0.2f;
    }

    private float getExpandedBackgroundWidth() {
        return AndroidUtilities.dp(290.0f);
    }

    private float getExpandedRulerWidth() {
        return AndroidUtilities.dp(260.0f);
    }

    private float getZoomButtonGap() {
        return AndroidUtilities.dp(4.0f);
    }

    private float getZoomButtonIconSize() {
        return AndroidUtilities.dp(14.0f);
    }

    private float getZoomButtonSize() {
        return AndroidUtilities.dp(32.0f);
    }

    private void setDragTick(float f) {
        float fM3482 = m3482(f, 0.0f, this.f3487);
        this.f3509 = fM3482;
        m3571(fM3482, true);
    }

    private void setZoomFromRulerTap(float f) {
        m3576(m3533(m3577(this.f3455) + ((f - this.f3469.centerX()) / this.f3430)), true);
    }

    public static float[] m3480(boolean z, float f, float f2, float f3) {
        return m3496(z ? new float[]{f, f3, f3 * 2.0f} : new float[]{f, f3, 2.0f * f3, f3 * 5.0f}, f, f2, false);
    }

    public static float m3482(float f, float f2, float f3) {
        return Math.max(f2, Math.min(f3, f));
    }

    public static float[] m3486(float[] fArr, float f, float f2) {
        float[] fArr2 = (float[]) fArr.clone();
        for (int i = 0; i < fArr2.length; i++) {
            float f3 = fArr2[i];
            if (f3 > f2 && f3 <= 1.1f * f2) {
                fArr2[i] = f2;
            }
        }
        float[] fArrM3496 = m3496(fArr2, f, f2, false);
        if (fArrM3496.length != 0 && fArrM3496.length < 5) {
            float f4 = fArrM3496[fArrM3496.length - 1];
            if (f4 >= 1.0f) {
                float fM3507 = m3507(f4 * 2.0f);
                if (fM3507 <= f2 * 0.75f) {
                    float[] fArrCopyOf = Arrays.copyOf(fArrM3496, fArrM3496.length + 1);
                    fArrCopyOf[fArrM3496.length] = fM3507;
                    return fArrCopyOf;
                }
            }
        }
        return fArrM3496;
    }

    public static boolean m3489() {
        return CherrygramCameraConfig.INSTANCE.getFixZoomSlider();
    }

    public static void m3493(ArrayList arrayList, float f) {
        for (int i = 0; i < arrayList.size(); i++) {
            float fFloatValue = ((Float) arrayList.get(i)).floatValue();
            if (Math.abs(fFloatValue - f) <= 1.0E-4f) {
                return;
            }
            if (fFloatValue > f) {
                arrayList.add(i, Float.valueOf(f));
                return;
            }
        }
        arrayList.add(Float.valueOf(f));
    }

    public static float[] m3496(float[] fArr, float f, float f2, boolean z) {
        ArrayList arrayList = new ArrayList(fArr.length + 2);
        if (z) {
            m3493(arrayList, f);
        }
        for (float f3 : fArr) {
            if (f3 > 0.0f && Float.isFinite(f3)) {
                if (f3 < f - 1.0E-4f) {
                    if (!z) {
                        m3493(arrayList, f);
                    }
                } else if (f3 <= 1.0E-4f + f2) {
                    m3493(arrayList, m3482(f3, f, f2));
                }
            }
        }
        if (z) {
            m3493(arrayList, f2);
        }
        float[] fArr2 = new float[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            fArr2[i] = ((Float) arrayList.get(i)).floatValue();
        }
        return fArr2;
    }

    public static float[] m3500(float f, float f2, float f3) {
        float[] fArrM3496 = m3496(new float[]{f, f3, 2.0f * f3, 5.0f * f3, 10.0f * f3, 30.0f * f3}, f, f2, false);
        return (fArrM3496.length == 0 || fArrM3496[fArrM3496.length - 1] * 1.15f < f2) ? m3496(fArrM3496, f, f2, true) : fArrM3496;
    }

    public static float m3507(float f) {
        if (!Float.isFinite(f) || f <= 0.0f) {
            return f;
        }
        float f2 = 0.97f * f;
        float fRound = ((float) Math.round(f)) >= f2 ? Math.round(f) : (float) Math.ceil(f);
        if (fRound >= 1.0f && fRound <= 1.12f * f) {
            return fRound;
        }
        float f3 = f * 2.0f;
        float fRound2 = (((float) Math.round(f3)) / 2.0f >= f2 ? Math.round(f3) : (float) Math.ceil(f3)) / 2.0f;
        return fRound2 <= 1.04f * f ? fRound2 : ((float) Math.ceil((f * 10.0f) - 0.001f)) / 10.0f;
    }

    public static float[] m3509(float[] fArr, float f, float f2) {
        if (fArr == null || fArr.length == 0) {
            return null;
        }
        ArrayList arrayList = new ArrayList(fArr.length);
        for (float f3 : fArr) {
            if (Float.isFinite(f3) && f3 > 0.0f && 0.96f * f3 > f && f3 < f2) {
                m3493(arrayList, f3);
            }
        }
        if (arrayList.isEmpty()) {
            return null;
        }
        float[] fArr2 = new float[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            fArr2[i] = ((Float) arrayList.get(i)).floatValue();
        }
        return fArr2;
    }

    @Override // android.view.View
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        m3560();
        m3522();
        if (this.f3506 && !this.f3508) {
            m3578();
        }
        if (this.f3456 != null) {
            this.f3446 = 0;
            m3519();
        }
    }

    @Override // android.view.View
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        m3560();
        this.f3430 = Math.max(1.0f, Math.round(AndroidUtilities.dp(8.0f)));
        m3544();
        m3551();
        m3522();
        requestLayout();
        invalidate();
    }

    @Override // android.view.View
    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(this.f3481);
        removeCallbacks(this.f3476);
        removeCallbacks(this.f3494);
        removeCallbacks(this.f3479);
        removeCallbacks(this.f3496);
        animate().cancel();
        m3574();
        m3560();
        m3522();
        m3552();
        m3582();
    }

    @Override // android.view.View
    public void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        m3586();
        if (!this.f3478.isEmpty()) {
            m3523(canvas);
        }
        float fM3482 = m3482(1.0f - this.f3500, 0.0f, 1.0f);
        float fM3483 = m3482(this.f3500, 0.0f, 1.0f);
        int iSaveLayer = canvas.saveLayer(0.0f, 0.0f, getWidth(), getHeight(), null);
        if (fM3482 > 0.001f) {
            int iSaveLayerAlpha = canvas.saveLayerAlpha(0.0f, 0.0f, getWidth(), getHeight(), Math.round(fM3482 * 255.0f));
            m3535(canvas);
            m3541(canvas);
            canvas.restoreToCount(iSaveLayerAlpha);
        }
        if (fM3483 > 0.001f) {
            int iSaveLayerAlpha2 = canvas.saveLayerAlpha(0.0f, 0.0f, getWidth(), getHeight(), Math.round(fM3483 * 255.0f));
            m3568(canvas);
            m3513(canvas);
            canvas.restoreToCount(iSaveLayerAlpha2);
        }
        canvas.restoreToCount(iSaveLayer);
    }

    @Override // android.view.View
    public void onMeasure(int i, int i2) {
        setMeasuredDimension(View.resolveSize(Math.round(Math.max(getExpandedBackgroundWidth(), Math.round((AndroidUtilities.dp(44.0f) * this.f3449.length) + (getZoomButtonSize() * 2.0f) + (getZoomButtonGap() * 2.0f))) + (AndroidUtilities.dp(8.0f) * 2.0f)) + getPaddingLeft() + getPaddingRight(), i), View.resolveSize(Math.round(getBubbleHeight() + (AndroidUtilities.dp(8.0f) * 2.0f) + AndroidUtilities.dp(56.0f)) + getPaddingTop() + getPaddingBottom(), i2));
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        boolean z = false;
        if (!isEnabled() || this.f3449.length == 0) {
            return false;
        }
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            m3586();
            int iM3556 = -1;
            if (!this.f3506 && this.f3436.contains(motionEvent.getX(), motionEvent.getY())) {
                this.f3501 = -1;
                setPressed(true);
                m3580(false);
                this.f3465 = SystemClock.uptimeMillis();
                removeCallbacks(this.f3496);
                this.f3498 = false;
                postDelayed(this.f3496, 400L);
                return true;
            }
            if (!this.f3506 && this.f3419.contains(motionEvent.getX(), motionEvent.getY())) {
                this.f3501 = 1;
                setPressed(true);
                m3580(false);
                this.f3465 = SystemClock.uptimeMillis();
                removeCallbacks(this.f3496);
                this.f3498 = false;
                postDelayed(this.f3496, 400L);
                return true;
            }
            if (!(this.f3506 ? this.f3472 : this.f3417).contains(motionEvent.getX(), motionEvent.getY())) {
                return false;
            }
            this.f3480 = motionEvent.getX();
            float y = motionEvent.getY();
            this.f3488 = y;
            float f = this.f3480;
            this.f3468 = f;
            this.f3450 = false;
            boolean z2 = this.f3506;
            this.f3421 = !z2;
            this.f3433 = false;
            if (!z2 && this.f3439.contains(f, y)) {
                iM3556 = m3556(this.f3480);
            }
            this.f3416 = iM3556;
            setPressed(true);
            m3580(false);
            m3540(motionEvent);
            if (this.f3506) {
                m3554(this.f3480);
            } else {
                postDelayed(this.f3481, ViewConfiguration.getLongPressTimeout());
            }
            return true;
        }
        VelocityTracker velocityTracker = this.f3447;
        if (velocityTracker != null) {
            velocityTracker.addMovement(motionEvent);
        }
        if (actionMasked == 2) {
            if (this.f3508) {
                if (!this.f3450 && Math.hypot(motionEvent.getX() - this.f3480, motionEvent.getY() - this.f3488) > this.f3431) {
                    this.f3450 = true;
                }
                m3525(motionEvent.getX());
                return true;
            }
            if (!this.f3421) {
                return true;
            }
            float x = motionEvent.getX() - this.f3480;
            float y2 = motionEvent.getY() - this.f3488;
            if (!this.f3450 && Math.hypot(x, y2) > this.f3431) {
                this.f3450 = true;
                removeCallbacks(this.f3481);
                if (Math.abs(x) >= Math.abs(y2)) {
                    this.f3433 = true;
                    m3554(this.f3480);
                    m3548(true, true);
                    m3525(motionEvent.getX());
                }
            }
            return true;
        }
        if (actionMasked != 1) {
            if (actionMasked != 3) {
                return super.onTouchEvent(motionEvent);
            }
            if (this.f3501 != 0) {
                this.f3501 = 0;
                removeCallbacks(this.f3496);
                setPressed(false);
                m3580(true);
                invalidate();
                return true;
            }
            removeCallbacks(this.f3481);
            if (this.f3508) {
                m3549(false, false);
            } else {
                m3552();
            }
            m3582();
            return true;
        }
        int i = this.f3501;
        if (i != 0) {
            removeCallbacks(this.f3496);
            this.f3501 = 0;
            setPressed(false);
            m3580(true);
            if (!this.f3506 && !this.f3498) {
                if (i < 0 && this.f3436.contains(motionEvent.getX(), motionEvent.getY())) {
                    m3527();
                } else if (i > 0 && this.f3419.contains(motionEvent.getX(), motionEvent.getY())) {
                    m3511();
                }
            }
            performClick();
            return true;
        }
        removeCallbacks(this.f3481);
        boolean z3 = this.f3508;
        boolean z4 = this.f3450;
        if (z3) {
            if (!z4 && !this.f3433) {
                z = true;
            }
            if (z) {
                setZoomFromRulerTap(motionEvent.getX());
            }
            m3549(true, z);
        } else if (z4 || this.f3416 < 0) {
            m3552();
        } else {
            int iM3557 = m3556(motionEvent.getX());
            if (this.f3439.contains(motionEvent.getX(), motionEvent.getY()) && iM3557 == this.f3416) {
                m3536(iM3557);
            }
            m3552();
            performClick();
        }
        m3582();
        return true;
    }

    @Override // android.view.View
    public boolean performClick() {
        super.performClick();
        return true;
    }

    public void setOnPresetSelectedListener(OnPresetSelectedListener interfaceC0381) {
        this.f3491 = interfaceC0381;
    }

    public void setZoomButtonIcons(Theme.ResourcesProvider r5) {
        this.f3461 = ContextCompat.getDrawable(getContext(), R.drawable.zoom_minus);
        this.f3467 = ContextCompat.getDrawable(getContext(), R.drawable.zoom_plus);
        Drawable drawable = this.f3461;
        if (drawable != null) {
            drawable.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_chat_messagePanelText, r5), PorterDuff.Mode.MULTIPLY));
        }
        Drawable drawable2 = this.f3467;
        if (drawable2 != null) {
            drawable2.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_chat_messagePanelText, r5), PorterDuff.Mode.MULTIPLY));
        }
        invalidate();
    }

    public final void m3511() {
        m3529(0.1f, true);
    }

    public void bindCamera(ZoomController interfaceC0384) {
        this.f3456 = interfaceC0384;
        this.f3446 = 0;
        this.f3497 = false;
        this.f3437 = null;
        removeCallbacks(this.f3494);
        m3574();
        m3572();
        if (interfaceC0384 == null) {
            hideImmediately();
        } else {
            interfaceC0384.setOnZoomStateChanged(new Runnable() { // from class: ᄘ
                @Override // java.lang.Runnable
                public final void run() {
                    CherryZoomSliderView.this.m3521();
                }
            });
            m3519();
        }
    }

    public final void m3513(Canvas canvas) {
        if (this.f3469.isEmpty()) {
            return;
        }
        RectF rectF = this.f3469;
        float f = rectF.left;
        RectF rectF2 = this.f3478;
        int iSaveLayer = canvas.saveLayer(f, rectF2.top, rectF.right, rectF2.bottom, null);
        RectF rectF3 = this.f3469;
        float f2 = rectF3.left;
        RectF rectF4 = this.f3478;
        canvas.clipRect(f2, rectF4.top, rectF3.right, rectF4.bottom);
        float fCenterX = this.f3469.centerX();
        float fM3577 = m3577(this.f3455);
        float f3 = this.f3478.bottom - AndroidUtilities.dp(22.0f);
        float f4 = this.f3478.bottom - AndroidUtilities.dp(23.0f);
        float fWidth = (this.f3469.width() / 2.0f) / this.f3430;
        boolean z = true;
        int iMax = Math.max(0, ((int) Math.floor(fM3577 - fWidth)) - 1);
        int iMin = Math.min(this.f3487, ((int) Math.ceil(fWidth + fM3577)) + 1);
        Paint.FontMetricsInt fontMetricsInt = this.f3459.getFontMetricsInt();
        float f5 = this.f3478.bottom - AndroidUtilities.dp(4.0f);
        int i = fontMetricsInt.descent;
        int i2 = fontMetricsInt.ascent;
        float f6 = (f5 - (i - i2)) - i2;
        int i3 = iMax;
        while (i3 <= iMin) {
            float f7 = ((i3 - fM3577) * this.f3430) + fCenterX;
            String str = (String) this.f3493.get(i3);
            boolean z2 = str != null ? z : false;
            this.f3425.setColor(z2 ? this.f3444 : this.f3457);
            this.f3425.setStrokeWidth(AndroidUtilities.dp(1.0f));
            int i4 = i3;
            canvas.drawLine(f7, f3 - AndroidUtilities.dp(z2 ? 12.0f : 6.0f), f7, f3, this.f3425);
            if (z2) {
                this.f3459.setColor(this.f3444);
                canvas.drawText(str, f7, f6, this.f3459);
            }
            i3 = i4 + 1;
            z = true;
        }
        this.f3463.setColor(this.f3444);
        this.f3463.setStrokeWidth(AndroidUtilities.dp(4.0f));
        canvas.drawLine(fCenterX, f4 - AndroidUtilities.dp(12.0f), fCenterX, f4, this.f3463);
        Paint paint = this.f3499;
        RectF rectF5 = this.f3469;
        paint.setShader(new LinearGradient(rectF5.left, 0.0f, rectF5.right, 0.0f, new int[]{855638016, -16777216, -16777216, 855638016}, new float[]{0.0f, 0.33333334f, 0.6666667f, 1.0f}, Shader.TileMode.CLAMP));
        this.f3499.setXfermode(f3411);
        RectF rectF6 = this.f3469;
        float f8 = rectF6.left;
        RectF rectF7 = this.f3478;
        canvas.drawRect(f8, rectF7.top, rectF6.right, rectF7.bottom, this.f3499);
        this.f3499.setShader(null);
        this.f3499.setXfermode(null);
        canvas.restoreToCount(iSaveLayer);
    }

    public final float m3514(float f) {
        float fAbs = Math.abs(f);
        if (fAbs <= 100.0f) {
            return 0.7f;
        }
        if (fAbs >= 1000.0f) {
            return 0.0f;
        }
        return ((1000.0f - fAbs) / 900.0f) * 0.7f;
    }

    public final boolean m3515() {
        this.f3422 = Float.NaN;
        ValueAnimator valueAnimator = this.f3510;
        if (valueAnimator == null) {
            return false;
        }
        this.f3510 = null;
        valueAnimator.cancel();
        return true;
    }

    public final float m3516(int i) {
        return this.f3477 * Math.max(0, i);
    }

    public final void m3517() {
        setEnabled(true);
        if (getVisibility() != 0) {
            setAlpha(0.0f);
            setScaleX(0.9f);
            setScaleY(0.9f);
            setVisibility(0);
            animate().alpha(1.0f).scaleX(1.0f).scaleY(1.0f).setDuration(280L).setInterpolator(CubicBezierInterpolator.DEFAULT).start();
        }
    }

    public final String m3518(float f) {
        return m3587(f);
    }

    public final void m3519() {
        ZoomController interfaceC0384 = this.f3456;
        if (interfaceC0384 == null || !interfaceC0384.isLensSwitching()) {
            m3575();
            return;
        }
        if (!this.f3497) {
            m3575();
            return;
        }
        float minZoomRatio = this.f3456.getMinZoomRatio();
        float maxZoomRatio = this.f3456.getMaxZoomRatio();
        if (!Float.isFinite(minZoomRatio) || !Float.isFinite(maxZoomRatio) || minZoomRatio <= 0.0f || maxZoomRatio <= minZoomRatio) {
            m3575();
            return;
        }
        boolean zMo3603 = this.f3456.isFrontface();
        float f = zMo3603 ? minZoomRatio : 1.0f;
        this.f3466 = minZoomRatio;
        this.f3503 = maxZoomRatio;
        this.f3443 = m3489();
        float[] fArrM3509 = null;
        float[] fArrMo3599 = zMo3603 ? null : this.f3456.getLensRatios();
        if (fArrMo3599 != null && fArrMo3599.length > 0 && this.f3443) {
            float[] fArrM3486 = m3486(fArrMo3599, minZoomRatio, maxZoomRatio);
            this.f3449 = fArrM3486;
            this.f3435 = m3496(fArrM3486, minZoomRatio, maxZoomRatio, true);
        } else if (fArrMo3599 == null || fArrMo3599.length <= 0) {
            this.f3449 = m3480(zMo3603, minZoomRatio, maxZoomRatio, f);
            this.f3435 = m3500(minZoomRatio, maxZoomRatio, f);
        } else {
            this.f3449 = m3496(fArrMo3599, minZoomRatio, maxZoomRatio, true);
            this.f3435 = m3496(fArrMo3599, minZoomRatio, maxZoomRatio, true);
        }
        if (!zMo3603 && fArrMo3599 != null) {
            fArrM3509 = m3509(this.f3456.getZoomPresets(), minZoomRatio, maxZoomRatio);
        }
        this.f3437 = fArrM3509;
        this.f3418 = f;
        m3551();
        this.f3455 = m3482(this.f3456.getZoomRatio(), minZoomRatio, maxZoomRatio);
        m3550(false);
        m3534(false);
        m3522();
        requestLayout();
        invalidate();
        m3572();
        m3517();
    }

    public final float m3520(float f, float f2) {
        return getPaddingLeft() + ((int) ((f - f2) / 2.0f));
    }

    public final void m3521() {
        if (this.f3456 == null) {
            return;
        }
        this.f3497 = true;
        m3519();
    }

    public final void m3522() {
        boolean z = this.f3506;
        this.f3500 = z ? 1.0f : 0.0f;
        this.f3502 = z ? getExpandedBackgroundWidth() : getCompactWidth();
        this.f3473 = m3516(this.f3423);
    }

    public final void m3523(Canvas canvas) {
        Drawable drawable = this.f3505;
        if (drawable != null) {
            drawable.setBounds(Math.round(this.f3478.left), Math.round(this.f3478.top), Math.round(this.f3478.right), Math.round(this.f3478.bottom));
            this.f3505.draw(canvas);
        } else {
            this.f3474.setColor(this.f3454);
            canvas.drawRoundRect(this.f3478, AndroidUtilities.dp(24.0f), AndroidUtilities.dp(24.0f), this.f3474);
        }
    }

    public final void m3524(boolean z) {
        if (m3515()) {
            m3550(z);
        }
    }

    public final void m3525(float f) {
        boolean z;
        float fCopySign = f - this.f3468;
        this.f3468 = f;
        if (Math.abs(fCopySign) < 1.0E-4f) {
            return;
        }
        float f2 = this.f3509;
        float currentXVelocity = getCurrentXVelocity();
        if (this.f3489 >= 0) {
            if (SystemClock.uptimeMillis() - this.f3483 <= 250) {
                float fMax = Math.max(0.0f, (this.f3430 * this.f3427) - this.f3451);
                float fAbs = Math.abs(fCopySign);
                if (fAbs <= fMax) {
                    this.f3451 += fAbs;
                    setDragTick(this.f3489);
                    return;
                }
                fCopySign = Math.copySign(fAbs - fMax, fCopySign);
            }
            f2 = this.f3489;
            this.f3489 = -1;
            this.f3451 = 0.0f;
            this.f3427 = 0.0f;
        }
        if (this.f3434.length > 0) {
            int iM3583 = m3583(f2, fCopySign);
            int i = this.f3432;
            if (i == Integer.MIN_VALUE) {
                this.f3432 = iM3583;
            } else if (iM3583 != i) {
                this.f3432 = iM3583;
                m3565(3);
                float fM3514 = m3514(currentXVelocity);
                z = true;
                if (fM3514 > 0.0f) {
                    int iMax = Math.max(i, iM3583);
                    float f3 = this.f3430 * fM3514;
                    float f4 = iMax;
                    float fAbs2 = Math.abs(f2 - f4) * this.f3430;
                    if (fAbs2 < f3) {
                        float f5 = f3 - fAbs2;
                        float fAbs3 = Math.abs(fCopySign);
                        if (fAbs3 <= f5) {
                            this.f3489 = iMax;
                            this.f3451 = fAbs2 + fAbs3;
                            this.f3427 = fM3514;
                            this.f3483 = SystemClock.uptimeMillis();
                            setDragTick(f4);
                            return;
                        }
                        fCopySign = Math.copySign(fAbs3 - f5, fCopySign);
                        f2 = f4;
                    }
                }
            }
            z = false;
        } else {
            z = false;
        }
        float fM3482 = m3482(f2 - (fCopySign / this.f3430), 0.0f, this.f3487);
        m3564((int) Math.floor(fM3482), z);
        setDragTick(fM3482);
    }

    public final String m3526(int i) {
        if (i == this.f3423) {
            return m3585(this.f3453 ? this.f3449[i] : this.f3455);
        }
        return m3542(this.f3449[i]);
    }

    public final void m3527() {
        m3529(-0.1f, true);
    }

    public final void m3528() {
        BlurredBackgroundColorProvider r1;
        BlurredBackgroundDrawable r0 = this.f3442;
        if (r0 != null) {
            r0.setCallback(null);
            this.f3442 = null;
        }
        BlurredBackgroundDrawable r2 = this.f3458;
        if (r2 != null) {
            r2.setCallback(null);
            this.f3458 = null;
        }
        BlurredBackgroundDrawableViewFactory r3 = this.f3495;
        if (r3 == null || (r1 = this.f3475) == null) {
            invalidate();
            return;
        }
        BlurredBackgroundDrawable r4 = r3.create(this, r1);
        this.f3442 = r4;
        if (r4 != null) {
            r4.setRadius(AndroidUtilities.dp(16.0f));
            this.f3442.setCallback(this);
        }
        BlurredBackgroundDrawable r5 = this.f3495.create(this, this.f3475);
        this.f3458 = r5;
        if (r5 != null) {
            r5.setRadius(AndroidUtilities.dp(16.0f));
            this.f3458.setCallback(this);
        }
        invalidate();
    }

    public final void m3529(float f, boolean z) {
        float fM3482 = m3482(this.f3455 + f, this.f3466, this.f3503);
        if (Math.abs(fM3482 - this.f3455) < 1.0E-4f) {
            removeCallbacks(this.f3496);
            return;
        }
        m3565(4);
        if (z) {
            m3576(fM3482, true);
        } else {
            m3555(fM3482, true, true);
        }
    }

    public final void m3530(Theme.ResourcesProvider r2, boolean z) {
        if (z) {
            this.f3454 = ColorUtils.setAlphaComponent(-13882322, 150);
            this.f3507 = -1;
            this.f3444 = -1;
            this.f3457 = -7434605;
            this.f3486 = ColorUtils.setAlphaComponent(-12040118, 200);
            this.f3452 = -1;
        } else {
            this.f3454 = Theme.getColor(Theme.key_chat_messagePanelBackground, r2);
            this.f3507 = Theme.getColor(Theme.key_chat_messagePanelText, r2);
            int i = Theme.key_chat_recordedVoiceBackground;
            this.f3444 = Theme.getColor(i, r2);
            this.f3457 = Theme.getColor(Theme.key_dialogTextGray, r2);
            this.f3486 = Theme.getColor(i, r2);
            this.f3452 = Theme.getColor(Theme.key_chats_actionIcon, r2);
        }
        this.f3425.setColor(this.f3457);
        this.f3463.setColor(this.f3444);
        this.f3459.setColor(this.f3444);
        this.f3470.setColor(this.f3486);
        this.f3445.setColor(this.f3486);
        this.f3429.setColor(this.f3452);
        this.f3482.setColor(this.f3454);
    }

    public final void m3531(float f) {
        ZoomController interfaceC0384;
        this.f3438 = f;
        if (Float.isNaN(this.f3471) && (interfaceC0384 = this.f3456) != null) {
            this.f3471 = interfaceC0384.getZoomRatio();
            this.f3428 = SystemClock.uptimeMillis();
        }
        m3545();
    }

    public final void m3532(float f, boolean z) {
        ValueAnimator valueAnimator = this.f3462;
        if (valueAnimator != null) {
            valueAnimator.cancel();
            this.f3462 = null;
        }
        if (!z || !isLaidOut()) {
            this.f3500 = f;
            return;
        }
        ValueAnimator valueAnimatorOfFloat = ValueAnimator.ofFloat(this.f3500, f);
        this.f3462 = valueAnimatorOfFloat;
        valueAnimatorOfFloat.setDuration(280L);
        valueAnimatorOfFloat.setInterpolator(f3415);
        valueAnimatorOfFloat.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: ᮈ
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator2) {
                CherryZoomSliderView.this.m3553(valueAnimator2);
            }
        });
        valueAnimatorOfFloat.addListener(new C0383());
        valueAnimatorOfFloat.start();
    }

    public final float m3533(float f) {
        double d;
        double dExp;
        float fM3482 = m3482(f, 0.0f, this.f3487);
        if (fM3482 <= 0.0f) {
            return this.f3466;
        }
        if (fM3482 >= this.f3487) {
            return this.f3503;
        }
        int i = this.f3492;
        if (i < 0) {
            float f2 = this.f3466;
            d = f2;
            dExp = Math.exp(Math.log(this.f3503 / f2) * ((double) (fM3482 / this.f3487)));
        } else {
            if (fM3482 == i) {
                return this.f3418;
            }
            if (fM3482 <= i) {
                float f3 = this.f3466;
                d = f3;
                dExp = Math.exp(Math.log(this.f3418 / f3) * ((double) (fM3482 / this.f3492)));
            } else {
                float f4 = this.f3418;
                d = f4;
                double dLog = Math.log(this.f3503 / f4);
                int i2 = this.f3492;
                dExp = Math.exp(dLog * ((double) ((fM3482 - i2) / (this.f3487 - i2))));
            }
        }
        return (float) (d * dExp);
    }

    public final void m3534(boolean z) {
        float expandedBackgroundWidth = this.f3506 ? getExpandedBackgroundWidth() : getCompactWidth();
        if (z && isLaidOut()) {
            this.f3424.animateToFinalPosition(expandedBackgroundWidth);
            return;
        }
        this.f3424.cancel();
        this.f3502 = expandedBackgroundWidth;
        invalidate();
    }

    public final void m3535(Canvas canvas) {
        if (this.f3449.length == 0 || this.f3439.isEmpty()) {
            return;
        }
        float f = this.f3477 - AndroidUtilities.dp(8.0f);
        float f2 = (this.f3477 - f) / 2.0f;
        float fRound = this.f3439.left + Math.round(this.f3473) + f2;
        RectF rectF = this.f3448;
        float f3 = this.f3439.top;
        rectF.set(fRound, f3 + f2, fRound + f, f3 + f2 + f);
        if (!this.f3506) {
            this.f3470.setColor(this.f3486);
            canvas.drawOval(this.f3448, this.f3470);
        }
        m3543(canvas);
    }

    public final void m3536(int i) {
        if (i < 0 || i >= this.f3449.length) {
            return;
        }
        if (i == this.f3423 && this.f3453) {
            return;
        }
        m3565(6);
        m3558(this.f3449[i], true, i);
        OnPresetSelectedListener interfaceC0381 = this.f3491;
        if (interfaceC0381 != null) {
            interfaceC0381.onPresetSelected(this.f3449[i]);
        }
    }

    public final void m3537(float f, float f2) {
        int i;
        int iFloor = (int) Math.floor(m3577(f));
        int iFloor2 = (int) Math.floor(m3577(f2));
        if (iFloor == iFloor2) {
            return;
        }
        int iMax = Math.max(iFloor, iFloor2);
        for (int iMin = Math.min(iFloor, iFloor2) + 1; iMin <= iMax; iMin++) {
            if (this.f3493.get(iMin) != null) {
                i = 3;
                m3565(i);
            }
        }
        i = 4;
        m3565(i);
    }

    public final SpringAnimation m3538(FloatPropertyCompat<CherryZoomSliderView> d71Var, float f, float f2, float f3) {
        SpringAnimation bndVar = new SpringAnimation(this, d71Var);
        bndVar.setSpring(new SpringForce().setDampingRatio(f).setStiffness(f2));
        bndVar.setMinimumVisibleChange(f3);
        return bndVar;
    }

    public void hideImmediately() {
        animate().cancel();
        setAlpha(1.0f);
        setScaleX(1.0f);
        setScaleY(1.0f);
        setVisibility(8);
    }

    public final void m3540(MotionEvent motionEvent) {
        m3582();
        VelocityTracker velocityTrackerObtain = VelocityTracker.obtain();
        this.f3447 = velocityTrackerObtain;
        velocityTrackerObtain.addMovement(motionEvent);
    }

    public final void m3541(Canvas canvas) {
        m3546(canvas, this.f3442, this.f3436);
        Drawable drawable = this.f3461;
        if (drawable != null) {
            m3567(canvas, drawable, this.f3436);
        }
        m3546(canvas, this.f3458, this.f3419);
        Drawable drawable2 = this.f3467;
        if (drawable2 != null) {
            m3567(canvas, drawable2, this.f3419);
        }
    }

    public final String m3542(float f) {
        return m3587(f);
    }

    public final void m3543(Canvas canvas) {
        int i = 0;
        while (i < this.f3449.length) {
            int i2 = this.f3423;
            boolean z = i == i2 && !this.f3506;
            Paint paint = i == i2 ? this.f3426 : this.f3440;
            paint.setColor(z ? this.f3452 : this.f3507);
            float f = this.f3439.left + ((i + 0.5f) * this.f3477);
            Paint.FontMetricsInt fontMetricsInt = paint.getFontMetricsInt();
            int i3 = fontMetricsInt.descent - fontMetricsInt.ascent;
            RectF rectF = this.f3439;
            canvas.drawText(m3526(i), f, (rectF.top + ((int) ((rectF.height() - i3) / 2.0f))) - fontMetricsInt.ascent, paint);
            i++;
        }
    }

    public final void m3544() {
        Paint paint = this.f3474;
        Paint.Style style = Paint.Style.FILL;
        paint.setStyle(style);
        this.f3470.setStyle(style);
        this.f3445.setStyle(style);
        this.f3482.setStyle(style);
        Paint paint2 = this.f3425;
        Paint.Cap cap = Paint.Cap.ROUND;
        paint2.setStrokeCap(cap);
        this.f3463.setStrokeCap(cap);
        Paint paint3 = this.f3440;
        Paint.Align align = Paint.Align.CENTER;
        paint3.setTextAlign(align);
        this.f3440.setTextSize(AndroidUtilities.dp(13.0f));
        this.f3440.setTypeface(FontHelper.createTypeface2("fonts/gilroy_extrabold.ttf"));
        this.f3426.setTextAlign(align);
        this.f3426.setTextSize(AndroidUtilities.dp(16.0f));
        this.f3426.setTypeface(FontHelper.createTypeface2("fonts/gilroy_extrabold.ttf"));
        this.f3459.setTextAlign(align);
        this.f3459.setTextSize(AndroidUtilities.dp(11.0f));
        this.f3459.setTypeface(FontHelper.createTypeface2("fonts/gilroy_extrabold.ttf"));
        this.f3429.setTextAlign(align);
        this.f3429.setTextSize(AndroidUtilities.dp(16.0f));
        this.f3429.setTypeface(FontHelper.createTypeface2("fonts/gilroy_extrabold.ttf"));
    }

    public final void m3545() {
        if (this.f3490) {
            return;
        }
        this.f3490 = true;
        postOnAnimation(this.f3479);
    }

    public final void m3546(Canvas canvas, BlurredBackgroundDrawable r4, RectF rectF) {
        if (rectF.isEmpty()) {
            return;
        }
        if (r4 != null) {
            r4.setBounds(Math.round(rectF.left), Math.round(rectF.top), Math.round(rectF.right), Math.round(rectF.bottom));
            r4.draw(canvas);
        } else {
            this.f3482.setColor(this.f3454);
            canvas.drawRoundRect(rectF, AndroidUtilities.dp(16.0f), AndroidUtilities.dp(16.0f), this.f3482);
        }
    }

    public final void m3547(int i, boolean z) {
        float fM3516 = m3516(i);
        if (z && isLaidOut()) {
            this.f3441.animateToFinalPosition(fM3516);
            return;
        }
        this.f3441.cancel();
        this.f3473 = fM3516;
        invalidate();
    }

    public void m3548(boolean z, boolean z2) {
        float compactWidth;
        float f;
        if (z) {
            compactWidth = getExpandedBackgroundWidth();
            f = 1.0f;
        } else {
            compactWidth = getCompactWidth();
            f = 0.0f;
        }
        if (this.f3506 == z && Math.abs(this.f3500 - f) < 1.0E-4f && Math.abs(this.f3502 - compactWidth) < 0.1f) {
            if (z) {
                m3578();
                return;
            }
            return;
        }
        this.f3506 = z;
        removeCallbacks(this.f3481);
        removeCallbacks(this.f3476);
        m3532(f, z2);
        if (z2 && isLaidOut()) {
            this.f3424.animateToFinalPosition(compactWidth);
        } else {
            this.f3424.cancel();
            this.f3502 = compactWidth;
            invalidate();
        }
        if (!z || this.f3508) {
            return;
        }
        m3578();
    }

    public final void m3549(boolean z, boolean z2) {
        if (z && z2) {
            m3565(4);
        }
        this.f3508 = false;
        this.f3421 = false;
        this.f3433 = false;
        this.f3489 = -1;
        this.f3451 = 0.0f;
        this.f3427 = 0.0f;
        this.f3432 = Integer.MIN_VALUE;
        this.f3416 = -1;
        setPressed(false);
        m3580(true);
        m3578();
        if (z) {
            performClick();
        }
    }

    public final void m3550(boolean z) {
        int iM3581 = m3581(this.f3455);
        if (iM3581 < 0) {
            this.f3453 = false;
            this.f3423 = -1;
            this.f3473 = 0.0f;
            return;
        }
        boolean z2 = Math.abs(this.f3455 - this.f3449[iM3581]) <= 0.001f;
        if (this.f3423 != iM3581) {
            this.f3423 = iM3581;
            this.f3453 = z2;
            m3547(iM3581, z);
        } else {
            this.f3453 = z2;
            if (!z) {
                this.f3441.cancel();
                this.f3473 = m3516(iM3581);
            }
        }
        invalidate();
    }

    public final void m3551() {
        double dLog = Math.log(this.f3503 / this.f3466);
        double d = f3410;
        float f = (float) (dLog / d);
        float f2 = this.f3466;
        float f3 = this.f3418;
        if (f2 >= f3 || this.f3503 < f3) {
            this.f3492 = -1;
            this.f3487 = Math.max(1, Math.round(f * 5.0f));
        } else {
            int iMax = Math.max(3, Math.round(((float) (Math.log(f3 / f2) / d)) * 5.0f));
            this.f3492 = iMax;
            float f4 = this.f3503;
            float f5 = this.f3418;
            this.f3487 = iMax + (f4 > f5 ? Math.max(1, Math.round(((float) (Math.log(f4 / f5) / d)) * 5.0f)) : 0);
        }
        this.f3493.clear();
        float[] fArr = this.f3435;
        int[] iArr = new int[fArr.length];
        int i = 0;
        for (float f6 : fArr) {
            if (f6 >= this.f3466 && f6 <= this.f3503) {
                int iRound = Math.round(m3577(f6));
                this.f3493.put(iRound, m3518(f6));
                int i2 = 0;
                while (true) {
                    if (i2 >= i) {
                        iArr[i] = iRound;
                        i++;
                        break;
                    } else if (iArr[i2] == iRound) {
                        break;
                    } else {
                        i2++;
                    }
                }
            }
        }
        int[] iArrCopyOf = Arrays.copyOf(iArr, i);
        this.f3434 = iArrCopyOf;
        Arrays.sort(iArrCopyOf);
    }

    public final void m3552() {
        this.f3508 = false;
        this.f3421 = false;
        this.f3433 = false;
        this.f3450 = false;
        this.f3416 = -1;
        this.f3489 = -1;
        this.f3451 = 0.0f;
        this.f3427 = 0.0f;
        this.f3432 = Integer.MIN_VALUE;
        setPressed(false);
        m3580(true);
    }

    public final void m3553(ValueAnimator valueAnimator) {
        this.f3500 = m3482(((Float) valueAnimator.getAnimatedValue()).floatValue(), 0.0f, 1.0f);
        invalidate();
    }

    public final void m3554(float f) {
        if (m3515()) {
            m3550(true);
        }
        this.f3508 = true;
        this.f3468 = f;
        float fM3577 = m3577(this.f3455);
        this.f3509 = fM3577;
        this.f3432 = Integer.MIN_VALUE;
        this.f3504 = (int) Math.floor(fM3577);
        this.f3489 = -1;
        this.f3451 = 0.0f;
        this.f3427 = 0.0f;
        removeCallbacks(this.f3476);
    }

    public final void m3555(float f, boolean z, boolean z2) {
        this.f3455 = m3482(f, this.f3466, this.f3503);
        if (z2) {
            m3550(!this.f3506);
        }
        invalidate();
        if (z) {
            m3531(this.f3455);
        }
    }

    public final int m3556(float f) {
        RectF rectF = this.f3439;
        float f2 = rectF.left;
        if (f < f2 || f > rectF.right) {
            return -1;
        }
        float[] fArr = this.f3449;
        if (fArr.length == 0) {
            return -1;
        }
        return Math.max(0, Math.min(fArr.length - 1, (int) ((f - f2) / this.f3477)));
    }

    public void unbindCamera() {
        this.f3456 = null;
        this.f3446 = 0;
        this.f3437 = null;
        removeCallbacks(this.f3494);
        m3572();
        hideImmediately();
    }

    public final void m3558(float f, final boolean z, int i) {
        final boolean z2 = i >= 0 && i < this.f3449.length;
        if (z2) {
            m3515();
        } else {
            m3524(true);
        }
        float fM3482 = m3482(f, this.f3466, this.f3503);
        if (z2) {
            this.f3423 = i;
            this.f3453 = true;
            m3547(i, true);
        }
        if (Math.abs(fM3482 - this.f3455) < 1.0E-4f) {
            m3555(fM3482, z, !z2);
            return;
        }
        float f2 = this.f3455;
        long jMin = Math.min(500L, (long) Math.rint(((Math.max(f2, fM3482) / Math.min(f2, fM3482)) * 500.0f) / 3.0f));
        ValueAnimator valueAnimatorOfFloat = ValueAnimator.ofFloat(f2, fM3482);
        this.f3510 = valueAnimatorOfFloat;
        this.f3422 = fM3482;
        valueAnimatorOfFloat.setDuration(jMin);
        valueAnimatorOfFloat.setInterpolator(f3413);
        valueAnimatorOfFloat.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: ࠀ
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                CherryZoomSliderView.this.m3588(z, z2, valueAnimator);
            }
        });
        valueAnimatorOfFloat.addListener(new C0376(this, fM3482, z, z2));
        valueAnimatorOfFloat.start();
    }

    public void prepareForCameraChange() {
        removeCallbacks(this.f3494);
        this.f3497 = false;
        this.f3437 = null;
        m3574();
        m3572();
        hideImmediately();
    }

    public final void m3560() {
        ValueAnimator valueAnimator = this.f3462;
        if (valueAnimator != null) {
            valueAnimator.cancel();
            this.f3462 = null;
        }
        this.f3424.cancel();
        this.f3441.cancel();
    }

    public final float m3561(float f) {
        float[] fArr = this.f3437;
        if (fArr != null && this.f3456 != null) {
            float zoomRatio = Float.isNaN(this.f3460) ? this.f3456.getZoomRatio() : this.f3460;
            for (float f2 : fArr) {
                float f3 = 0.96f * f2;
                float f4 = 1.04f * f2;
                if (f > f3 && f < f4) {
                    float f5 = f2 - 0.001f;
                    if (zoomRatio >= f5) {
                        f = Math.max(f, f2);
                    } else if (f < f5) {
                        f = f3;
                    }
                    return m3482(f, this.f3466, this.f3503);
                }
            }
        }
        return f;
    }

    public void scaleZoom(float f) {
        if (!Float.isFinite(f) || f <= 0.0f) {
            return;
        }
        setZoom(this.f3455 * f, true);
    }

    public final boolean m3563(long j) {
        if (!this.f3443 || this.f3510 == null) {
            return this.f3508 || j - this.f3464 < 300;
        }
        return false;
    }

    public final void m3564(int i, boolean z) {
        if (this.f3504 != i) {
            this.f3504 = i;
            if (z) {
                return;
            }
            m3565(4);
        }
    }

    public final void m3565(int i) {
        if (uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig.INSTANCE.getDisableVibration()) {
            return;
        }
        performHapticFeedback(i);
    }

    public void setLiquidGlassBackground(BlurredBackgroundDrawableViewFactory r3, BlurredBackgroundColorProvider r4) {
        BlurredBackgroundDrawable r5;
        this.f3495 = r3;
        this.f3475 = r4;
        Drawable drawable = this.f3505;
        if (drawable != null) {
            drawable.setCallback(null);
            this.f3505 = null;
        }
        if (r3 != null && r4 != null && (r5 = r3.create(this, r4)) != null) {
            r5.setRadius(AndroidUtilities.dp(24.0f));
            r5.setCallback(this);
            this.f3505 = r5;
        }
        if (this.f3461 == null && this.f3467 == null) {
            invalidate();
        } else {
            m3528();
        }
    }

    public final void m3567(Canvas canvas, Drawable drawable, RectF rectF) {
        float zoomButtonIconSize = getZoomButtonIconSize() / 2.0f;
        drawable.setBounds(Math.round(rectF.centerX() - zoomButtonIconSize), Math.round(rectF.centerY() - zoomButtonIconSize), Math.round(rectF.centerX() + zoomButtonIconSize), Math.round(rectF.centerY() + zoomButtonIconSize));
        drawable.draw(canvas);
    }

    public final void m3568(Canvas canvas) {
        String strM3585 = m3585(this.f3455);
        if (strM3585.isEmpty()) {
            return;
        }
        Paint.FontMetricsInt fontMetricsInt = this.f3429.getFontMetricsInt();
        float fMax = Math.max(AndroidUtilities.dp(40.0f), (float) Math.ceil(this.f3429.measureText(strM3585))) + (AndroidUtilities.dp(4.0f) * 2.0f);
        float bubbleHeight = getBubbleHeight() / 2.0f;
        float fCenterX = this.f3478.centerX();
        float f = (this.f3478.top - AndroidUtilities.dp(8.0f)) - bubbleHeight;
        float f2 = fMax / 2.0f;
        this.f3484.set(fCenterX - f2, f - bubbleHeight, fCenterX + f2, f + bubbleHeight);
        this.f3445.setColor(this.f3486);
        this.f3429.setColor(this.f3452);
        float f3 = (this.f3484.top + AndroidUtilities.dp(6.0f)) - fontMetricsInt.ascent;
        canvas.drawRoundRect(this.f3484, bubbleHeight, bubbleHeight, this.f3445);
        canvas.drawText(strM3585, this.f3484.centerX(), f3, this.f3429);
    }

    public final boolean m3569(float f, long j) {
        if (Float.isNaN(this.f3460) || this.f3420 == 0 || !m3563(j)) {
            return false;
        }
        double dLog = Math.log(f / this.f3460);
        return ((dLog > 0.0d ? 1 : (dLog == 0.0d ? 0 : -1)) > 0 ? 1 : -1) != this.f3420 && Math.abs(dLog) < 0.01d;
    }

    public final float m3570(float f) {
        double dRint;
        float f2 = f / this.f3418;
        float f3 = f2 * 10.0f;
        if (f2 < 1.0f) {
            dRint = Math.floor(f3);
        } else {
            double d = f3;
            float fFloor = (float) Math.floor(d);
            if (fFloor % 5.0f != 0.0f) {
                fFloor = (float) Math.ceil(d);
                if (fFloor % 5.0f == 0.0f) {
                    f3 = fFloor;
                }
            } else {
                f3 = fFloor;
            }
            dRint = Math.rint(f3);
        }
        return ((float) dRint) / 10.0f;
    }

    public final void m3571(float f, boolean z) {
        m3555(m3533(f), z, true);
    }

    public final void m3572() {
        m3573();
        this.f3460 = Float.NaN;
        this.f3485 = 0L;
        this.f3471 = Float.NaN;
        this.f3420 = 0;
    }

    public final void m3573() {
        removeCallbacks(this.f3479);
        this.f3490 = false;
        this.f3438 = Float.NaN;
    }

    public final void m3574() {
        m3524(false);
    }

    public final void m3575() {
        if (this.f3456 != null) {
            int i = this.f3446;
            this.f3446 = i + 1;
            if (i < 25) {
                postDelayed(this.f3494, 100L);
                return;
            }
        }
        hideImmediately();
    }

    public final void m3576(float f, boolean z) {
        m3558(f, z, -1);
    }

    public final float m3577(float f) {
        float fLog;
        int i;
        float fM3482 = m3482(f, this.f3466, this.f3503);
        float f2 = this.f3466;
        if (fM3482 <= f2) {
            return 0.0f;
        }
        if (fM3482 >= this.f3503) {
            return this.f3487;
        }
        int i2 = this.f3492;
        if (i2 >= 0) {
            float f3 = this.f3418;
            if (fM3482 == f3) {
                return i2;
            }
            if (fM3482 > f3) {
                float fLog2 = (float) (Math.log(fM3482 / f3) / Math.log(this.f3503 / this.f3418));
                int i3 = this.f3492;
                return i3 + (fLog2 * (this.f3487 - i3));
            }
            fLog = (float) (Math.log(fM3482 / f2) / Math.log(this.f3418 / this.f3466));
            i = this.f3492;
        } else {
            fLog = (float) (Math.log(fM3482 / f2) / Math.log(this.f3503 / this.f3466));
            i = this.f3487;
        }
        return fLog * i;
    }

    public final void m3578() {
        removeCallbacks(this.f3476);
        if (!this.f3506 || this.f3508) {
            return;
        }
        postDelayed(this.f3476, 1500L);
    }

    public void setZoom(float f, boolean z) {
        float fM3482 = m3482(f, this.f3466, this.f3503);
        this.f3464 = SystemClock.uptimeMillis();
        if (Math.abs(this.f3455 - fM3482) >= 0.001f) {
            m3574();
            m3537(this.f3455, fM3482);
            this.f3455 = fM3482;
            m3550(true);
            invalidate();
            if (z) {
                m3531(this.f3455);
            }
        }
        if (this.f3506) {
            m3578();
        } else {
            m3548(true, true);
        }
    }

    public final void m3580(boolean z) {
        ViewParent parent = getParent();
        if (parent != null) {
            parent.requestDisallowInterceptTouchEvent(!z);
        }
    }

    public final int m3581(float f) {
        int i;
        if (this.f3449.length == 0) {
            return -1;
        }
        int i2 = 0;
        int i3 = 0;
        while (true) {
            float[] fArr = this.f3449;
            if (i3 >= fArr.length) {
                int i4 = 1;
                while (true) {
                    int i5 = i4;
                    i = i2;
                    i2 = i5;
                    float[] fArr2 = this.f3449;
                    if (i2 >= fArr2.length || f <= fArr2[i2]) {
                        break;
                    }
                    i4 = i2 + 1;
                }
                return i;
            }
            if (Math.abs(f - fArr[i3]) <= 0.001f) {
                return i3;
            }
            i3++;
        }
    }

    public final void m3582() {
        VelocityTracker velocityTracker = this.f3447;
        if (velocityTracker != null) {
            velocityTracker.recycle();
            this.f3447 = null;
        }
    }

    public final int m3583(float f, float f2) {
        int[] iArr;
        int[] iArr2 = this.f3434;
        if (iArr2.length == 0) {
            return Integer.MIN_VALUE;
        }
        int i = 0;
        float f3 = iArr2[0];
        if (f < f3) {
            return -1;
        }
        if (f == f3 && f2 >= 0.0f) {
            return -1;
        }
        while (true) {
            iArr = this.f3434;
            if (i >= iArr.length - 1) {
                return iArr[iArr.length - 1];
            }
            int i2 = i + 1;
            float f4 = iArr[i2];
            if (f2 < 0.0f) {
                if (f < f4) {
                    break;
                }
                i = i2;
            } else {
                if (f <= f4) {
                    break;
                }
                i = i2;
            }
        }
        return iArr[i];
    }

    public void collapse() {
        m3548(false, true);
    }

    public final String m3585(float f) {
        return m3587(f) + "×";
    }

    public final void m3586() {
        float fMax = Math.max(0.0f, (getWidth() - getPaddingLeft()) - getPaddingRight());
        float fMax2 = Math.max(0.0f, fMax - (AndroidUtilities.dp(8.0f) * 2.0f));
        if (this.f3449.length > 0) {
            int i = AndroidUtilities.dp(44.0f);
            float[] fArr = this.f3449;
            this.f3477 = ((float) (i * fArr.length)) <= fMax2 ? AndroidUtilities.dp(44.0f) : fMax2 / fArr.length;
        }
        float height = getHeight() - getPaddingBottom();
        float f = height - AndroidUtilities.dp(56.0f);
        float f2 = this.f3477 + f;
        float fMin = Math.min(fMax2, Math.round(getExpandedBackgroundWidth()));
        float fMin2 = Math.min(fMax2, Math.round(getCompactWidth()));
        float f3 = this.f3502;
        if (f3 <= 0.0f) {
            if (!this.f3506) {
                fMin = fMin2;
            }
            this.f3502 = fMin;
            f3 = fMin;
        }
        float fMin3 = Math.min(fMax2, Math.round(f3));
        float fM3520 = m3520(fMax, fMin3);
        this.f3478.set(fM3520, f, fMin3 + fM3520, f2);
        float fM3521 = m3520(fMax, fMin2);
        this.f3439.set(fM3521, f, fMin2 + fM3521, f2);
        float fMin4 = Math.min(fMax2, getExpandedRulerWidth());
        float fM3522 = m3520(fMax, fMin4);
        this.f3469.set(fM3522, f, fMin4 + fM3522, height);
        this.f3417.set(this.f3439);
        this.f3417.bottom = height;
        this.f3472.set(this.f3469);
        float zoomButtonSize = getZoomButtonSize();
        float zoomButtonGap = getZoomButtonGap();
        float f4 = f + ((this.f3477 - zoomButtonSize) / 2.0f);
        RectF rectF = this.f3436;
        float f5 = this.f3439.left;
        float f6 = f4 + zoomButtonSize;
        rectF.set((f5 - zoomButtonGap) - zoomButtonSize, f4, f5 - zoomButtonGap, f6);
        RectF rectF2 = this.f3419;
        float f7 = this.f3439.right;
        rectF2.set(f7 + zoomButtonGap, f4, f7 + zoomButtonGap + zoomButtonSize, f6);
    }

    public final String m3587(float f) {
        float fM3570 = m3570(f);
        Locale locale = Locale.getDefault();
        if (fM3570 % 1.0f == 0.0f) {
            return String.format(locale, "%.0f", Float.valueOf(fM3570));
        }
        String str = String.format(locale, "%.1f", Float.valueOf(fM3570));
        return str.startsWith("0") ? str.substring(1) : str;
    }

    public final void m3588(boolean z, boolean z2, ValueAnimator valueAnimator) {
        m3555(((Float) valueAnimator.getAnimatedValue()).floatValue(), z, !z2);
    }

    public final void m3589() {
        this.f3490 = false;
        float f = this.f3438;
        if (Float.isNaN(f) || this.f3456 == null) {
            return;
        }
        if (Float.isNaN(this.f3471)) {
            this.f3471 = f;
        }
        long jUptimeMillis = SystemClock.uptimeMillis();
        float fMax = Math.max(1L, Math.min(50L, jUptimeMillis - this.f3428));
        this.f3428 = jUptimeMillis;
        double dLog = Math.log(this.f3471);
        double dLog2 = Math.log(f) - dLog;
        boolean z = Math.abs(dLog2) < 0.002d;
        if (z) {
            this.f3471 = f;
        } else {
            this.f3471 = (float) Math.exp(dLog + (dLog2 * (1.0d - Math.exp((-fMax) / 150.0f))));
        }
        ZoomController interfaceC0384 = this.f3456;
        if (!Float.isNaN(this.f3422)) {
            f = this.f3422;
        }
        interfaceC0384.setSelectedPreset(f);
        if (jUptimeMillis - this.f3485 >= 33 || z) {
            float fM3561 = (!this.f3443 || m3563(jUptimeMillis)) ? m3561(this.f3471) : this.f3471;
            if (fM3561 != this.f3460 && !m3569(fM3561, jUptimeMillis)) {
                if (!Float.isNaN(this.f3460)) {
                    this.f3420 = fM3561 <= this.f3460 ? -1 : 1;
                }
                this.f3460 = fM3561;
                this.f3485 = jUptimeMillis;
                this.f3456.setZoomRatio(fM3561);
            }
        }
        if (z) {
            return;
        }
        m3545();
    }
}
