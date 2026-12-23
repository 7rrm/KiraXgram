/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import org.telegram.messenger.AndroidUtilities;
import androidx.core.graphics.ColorUtils;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProvider;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.ActionBar.Theme;

/** Renderer recovered from APK class yv5, Cherrygram 11.7.0.
 * Provider factory and theme keys were subsequently recovered from DEX.
 * Visual parity still requires Android rendering/device tests.
 */
public final class RecoveredMenuMaterial extends Drawable {

    public int f16239;

    public final RectF f16240;

    public final Paint f16241;

    public float f16242;

    public float f16243;

    public float f16244;

    private final Path f16245;

    public final Paint f16246;

    public final Paint f16247;

    public boolean f16248;

    public int f16249;

    public final Paint f16250;

    public int f16251;

    public final RectF f16252;

    private final Path f16253;

    public final Paint f16254;

    public final BlurredBackgroundColorProvider f16255;

    public RecoveredMenuMaterial(BlurredBackgroundColorProvider interfaceC3730) {
        Paint paint = new Paint(1);
        this.f16241 = paint;
        Paint paint2 = new Paint(1);
        this.f16246 = paint2;
        Paint paint3 = new Paint(1);
        this.f16250 = paint3;
        Paint paint4 = new Paint(1);
        this.f16247 = paint4;
        Paint paint5 = new Paint(1);
        this.f16254 = paint5;
        this.f16252 = new RectF();
        this.f16240 = new RectF();
        this.f16253 = new Path();
        this.f16245 = new Path();
        this.f16239 = 255;
        this.f16244 = Float.NaN;
        this.f16242 = Float.NaN;
        this.f16255 = interfaceC3730;
        Paint.Style style = Paint.Style.FILL;
        paint.setStyle(style);
        paint2.setStyle(style);
        paint2.setColor(-16777216);
        Paint.Style style2 = Paint.Style.STROKE;
        paint3.setStyle(style2);
        paint4.setStyle(style2);
        paint5.setStyle(style2);
    }

    public static int multiplyAlpha(int i, float f) {
        return ColorUtils.setAlphaComponent(i, (int) (Color.alpha(i) * Math.max(0.0f, Math.min(1.0f, f))));
    }

    public static BlurredBackgroundColorProvider createProvider(Theme.ResourcesProvider r0) {
        return RecoveredMenuProviders.reactions(r0);
    }

    public static void clipOut(Canvas canvas, Path path) {
        if (Build.VERSION.SDK_INT >= 26) {
            canvas.clipOutPath(path);
        } else {
            canvas.clipPath(path, Region.Op.DIFFERENCE);
        }
    }

    @Override // android.graphics.drawable.Drawable
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        this.f16252.set(bounds);
        RectF rectF = this.f16252;
        drawMaterial(canvas, rectF, Math.min(this.f16243, Math.min(rectF.width(), this.f16252.height()) / 2.0f), this.f16239 / 255.0f, 0);
    }

    @Override // android.graphics.drawable.Drawable
    public int getAlpha() {
        return this.f16239;
    }

    @Override // android.graphics.drawable.Drawable
    public int getOpacity() {
        return -3;
    }

    @Override // android.graphics.drawable.Drawable
    public void setAlpha(int i) {
        if (this.f16239 != i) {
            this.f16239 = i;
            invalidateSelf();
        }
    }

    public void draw(Canvas canvas, RectF rectF, float f, float f2) {
        drawWithColor(canvas, rectF, f, f2, 0);
    }

    public final float strokeWidth(boolean z) {
        BlurredBackgroundColorProvider r1 = this.f16255;
        if (!(r1 instanceof BlurredBackgroundProvider)) {
            return AndroidUtilities.dpf2(z ? 1.0f : 0.6666667f);
        }
        BlurredBackgroundProvider r2 = (BlurredBackgroundProvider) r1;
        return z ? r2.getStrokeWidthTop() : r2.getStrokeWidthBottom();
    }

    public void setRadius(float f) {
        if (this.f16243 != f) {
            this.f16243 = f;
            invalidateSelf();
        }
    }

    public void drawWithColor(Canvas canvas, RectF rectF, float f, float f2, int i) {
        if (f2 <= 0.0f || rectF.width() <= 0.0f || rectF.height() <= 0.0f) {
            return;
        }
        drawMaterial(canvas, rectF, f, f2 * (this.f16239 / 255.0f), i);
    }

    public final void drawInsetStroke(Canvas canvas, RectF rectF, float f, float f2, Paint paint) {
        this.f16240.set(rectF);
        float f3 = f2 / 2.0f;
        this.f16240.inset(f3, f3);
        float fMax = Math.max(0.0f, f - f3);
        this.f16245.rewind();
        this.f16245.addRoundRect(this.f16240, fMax, fMax, Path.Direction.CW);
        canvas.drawPath(this.f16245, paint);
    }

    public final void drawMaterial(Canvas canvas, RectF rectF, float f, float f2, int i) {
        int i2;
        Canvas canvas2 = canvas;
        RectF rectF2 = rectF;
        float f3 = 2.0f;
        float fMax = Math.max(0.0f, Math.min(f, Math.min(rectF2.width(), rectF2.height()) / 2.0f));
        this.f16253.rewind();
        this.f16253.addRoundRect(rectF2, fMax, fMax, Path.Direction.CW);
        int iMo5209 = this.f16255.getShadowColor();
        if (Color.alpha(iMo5209) > 0) {
            float fMo30102 = this.f16255.getShadowRadiusOverride() >= 0.0f ? this.f16255.getShadowRadiusOverride() : AndroidUtilities.dp(14.0f);
            float fMo30103 = this.f16255.getShadowDyOverride() >= 0.0f ? this.f16255.getShadowDyOverride() : AndroidUtilities.dp(2.0f);
            if (fMo30102 > 0.0f) {
                this.f16246.setShadowLayer(fMo30102, 0.0f, fMo30103, multiplyAlpha(iMo5209, f2));
                canvas2.save();
                clipOut(canvas2, this.f16253);
                canvas2.drawPath(this.f16253, this.f16246);
                canvas2.restore();
            }
        }
        this.f16241.setColor(multiplyAlpha(i != 0 ? i : getBackgroundColor(), f2));
        canvas2.drawPath(this.f16253, this.f16241);
        float fM29018 = strokeWidth(true);
        float fM29019 = strokeWidth(false);
        int iMo5208 = this.f16255.getStrokeColorTop();
        int iMo5207 = this.f16255.getStrokeColorBottom();
        if (Color.alpha(iMo5208) > 0 || Color.alpha(iMo5207) > 0) {
            float f4 = this.f16244;
            float f5 = rectF2.top;
            if (f4 == f5 && this.f16242 == rectF2.bottom && this.f16251 == iMo5208 && this.f16249 == iMo5207) {
                i2 = iMo5207;
            } else {
                this.f16244 = f5;
                this.f16242 = rectF2.bottom;
                this.f16251 = iMo5208;
                this.f16249 = iMo5207;
                float fMin = Math.min(rectF2.height() / 2.0f, Math.max(1.5f * fMax, AndroidUtilities.dp(24.0f)));
                Paint paint = this.f16250;
                float f6 = rectF2.top;
                Shader.TileMode tileMode = Shader.TileMode.CLAMP;
                paint.setShader(new LinearGradient(0.0f, f6, 0.0f, f6 + fMin, iMo5208, iMo5208 & 16777215, tileMode));
                Paint paint2 = this.f16247;
                float f7 = rectF2.bottom;
                i2 = iMo5207;
                paint2.setShader(new LinearGradient(0.0f, f7 - fMin, 0.0f, f7, iMo5207 & 16777215, i2, tileMode));
            }
            int i3 = (int) (255.0f * f2);
            if (fM29018 > 0.0f && Color.alpha(iMo5208) > 0) {
                this.f16250.setStrokeWidth(fM29018);
                this.f16250.setAlpha(i3);
                drawInsetStroke(canvas2, rectF2, fMax, fM29018, this.f16250);
            }
            if (fM29019 <= 0.0f || Color.alpha(i2) <= 0) {
                canvas2 = canvas;
                rectF2 = rectF;
            } else {
                this.f16247.setStrokeWidth(fM29019);
                this.f16247.setAlpha(i3);
                canvas2 = canvas;
                rectF2 = rectF;
                drawInsetStroke(canvas2, rectF2, fMax, fM29019, this.f16247);
            }
        } else {
            f3 = 2.0f;
        }
        int iMo30105 = this.f16255.getOutlineColor();
        float fMo30104 = this.f16255.getOutlineWidth();
        if (fMo30104 <= 0.0f || Color.alpha(iMo30105) <= 0) {
            return;
        }
        this.f16254.setStrokeWidth(fMo30104);
        this.f16254.setColor(multiplyAlpha(iMo30105, f2));
        this.f16240.set(rectF2);
        float f8 = (-fMo30104) / f3;
        this.f16240.inset(f8, f8);
        float f9 = fMax + (fMo30104 / f3);
        canvas2.drawRoundRect(this.f16240, f9, f9, this.f16254);
    }

    public void setAllowTranslucency(boolean z) {
        this.f16248 = z;
    }

    public int getBackgroundColor() {
        int iMo5210 = this.f16255.getBackgroundColor();
        return (this.f16248 || Build.VERSION.SDK_INT >= 31) ? iMo5210 : ColorUtils.setAlphaComponent(iMo5210, Math.max(Color.alpha(iMo5210), 240));
    }

    @Override // android.graphics.drawable.Drawable
    public void setColorFilter(ColorFilter colorFilter) {
    }
}
