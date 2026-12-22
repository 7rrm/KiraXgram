package org.telegram.ui.Components;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;

import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig;

/** Aras-style diagonal surface shine clipped to existing native capsule geometry. */
public final class X5CapsuleGlare implements Runnable, View.OnAttachStateChangeListener {
    private static final long SWEEP_MS = 2400L, IDLE_MS = 1800L;
    private final View host;
    private final Path surface = new Path();
    private final Path rim = new Path();
    private final RectF inner = new RectF();
    private final float[] innerRadii = new float[8];
    private final Rect drawableBounds = new Rect();
    private final RectF outer = new RectF(), extent = new RectF();
    private final float[] outerRadii = new float[8];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix shaderMatrix = new Matrix();
    private LinearGradient gradient, rimGradient;
    private boolean hasShape, scheduled, shaderDark;

    public X5CapsuleGlare(View host) {
        this.host = host;
        host.addOnAttachStateChangeListener(this);
    }

    public static boolean isEnabled() {
        return (CherrygramChatsConfig.INSTANCE.getHeaderEdgeGlare() || CherrygramChatsConfig.INSTANCE.getCapsuleRimGlare())
            && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    }

    public void begin() {
        surface.rewind();
        rim.rewind();
        rim.setFillType(Path.FillType.EVEN_ODD);
        extent.setEmpty(); hasShape = false;
    }

    public void addDrawable(BlurredBackgroundDrawable drawable) {
        if (drawable == null || drawable.getAlpha() == 0) return;
        drawable.getBoundsWithPaddingInset(drawableBounds);
        outer.set(drawableBounds);
        drawable.copyCornerRadii(outerRadii);
        addSurface();
    }

    public void addCapsule(View child) {
        if (child == null || child.getVisibility() != View.VISIBLE || child.getAlpha() < .5f
                || child.getWidth() == 0 || child.getHeight() == 0) return;
        if (child instanceof X5ChatsHeaderButton) {
            X5ChatsHeaderButton button = (X5ChatsHeaderButton) child;
            button.getVisualBounds(outer);
            float radius = button.getVisualRadius();
            for (int i=0; i<8; i++) outerRadii[i] = radius;
            addSurface();
            return;
        }
        float left = 0f, top = 0f, right = child.getWidth(), bottom = child.getHeight();
        View current = child;
        while (current != host) {
            if (!(current.getParent() instanceof View)) return;
            float sx = current.getScaleX(), sy = current.getScaleY();
            float pivotX = current.getPivotX(), pivotY = current.getPivotY();
            left = current.getLeft() + current.getTranslationX() + pivotX + (left - pivotX) * sx;
            right = current.getLeft() + current.getTranslationX() + pivotX + (right - pivotX) * sx;
            top = current.getTop() + current.getTranslationY() + pivotY + (top - pivotY) * sy;
            bottom = current.getTop() + current.getTranslationY() + pivotY + (bottom - pivotY) * sy;
            current = (View) current.getParent();
        }
        outer.set(Math.min(left, right), Math.min(top, bottom), Math.max(left, right), Math.max(top, bottom));
        float radius = Math.min(outer.width(), outer.height())/2f;
        for (int i=0; i<8; i++) outerRadii[i] = radius;
        addSurface();
    }

    private void addSurface() {
        if (outer.width() <= 2 || outer.height() <= 2) return;
        float maxRadius = Math.min(outer.width(), outer.height())/2f;
        for (int i=0; i<8; i++) {
            outerRadii[i] = Math.max(0f, Math.min(maxRadius, outerRadii[i]));
        }
        surface.addRoundRect(outer, outerRadii, Path.Direction.CW);
        float thickness = Math.max(1f, AndroidUtilities.dpf2(.5f));
        for (int i = 0; i < 8; i++) innerRadii[i] = Math.max(0f, outerRadii[i] - thickness);
        inner.set(outer);
        inner.inset(thickness, thickness);
        rim.addRoundRect(outer, outerRadii, Path.Direction.CW);
        rim.addRoundRect(inner, innerRadii, Path.Direction.CW);
        if (hasShape) extent.union(outer); else extent.set(outer);
        hasShape = true;
    }

    public void draw(Canvas canvas, Theme.ResourcesProvider provider) {
        if (!isEnabled() || !hasShape || !canRun()) { stop(); return; }
        long phase = SystemClock.uptimeMillis() % (SWEEP_MS+IDLE_MS);
        if (phase >= SWEEP_MS) {
            schedule(SWEEP_MS+IDLE_MS-phase); // no animation frames during the idle interval
            return;
        }
        boolean dark = provider != null ? provider.isDark() : Theme.isCurrentThemeDark();
        if (gradient == null || shaderDark != dark) {
            shaderDark = dark;
            int shine = dark ? 0x2EFFFFFF : 0x42636B75;
            gradient = new LinearGradient(-1f, 0, 1f, 0,
                new int[]{shine & 0x00FFFFFF, shine, shine & 0x00FFFFFF},
                new float[]{0f, .5f, 1f}, Shader.TileMode.CLAMP);
            int rimShine = dark ? 0xBFFFFFFF : 0x88636B75;
            rimGradient = new LinearGradient(-1f, 0, 1f, 0,
                new int[]{rimShine & 0x00FFFFFF, rimShine, rimShine & 0x00FFFFFF},
                new float[]{0f, .5f, 1f}, Shader.TileMode.CLAMP);
        }
        // Both styles share the original phase/timer, but retain their own exact band and intensity.
        if (CherrygramChatsConfig.INSTANCE.getHeaderEdgeGlare()) {
            positionGradient(gradient, .325f, phase);
            paint.setShader(gradient);
            drawClipped(canvas, surface, 255);
        }
        if (CherrygramChatsConfig.INSTANCE.getCapsuleRimGlare()) {
            positionGradient(rimGradient, .20f, phase);
            paint.setShader(rimGradient);
            drawClipped(canvas, rim, 255);
        }
        schedule(16L);
    }

    private void positionGradient(LinearGradient shader, float widthFraction, long phase) {
        float halfBand = Math.max(AndroidUtilities.dp(12), extent.width()*widthFraction);
        float skew = extent.height()*.35f;
        float x = extent.left-halfBand-skew + (phase/(float)SWEEP_MS)*(extent.width()+2*(halfBand+skew));
        shaderMatrix.setScale(halfBand, 1f);
        shaderMatrix.postRotate(-16f);
        shaderMatrix.postTranslate(x, extent.centerY());
        shader.setLocalMatrix(shaderMatrix);
    }

    private void drawClipped(Canvas canvas, Path clip, int alpha) {
        int save = canvas.save();
        canvas.clipPath(clip);
        paint.setAlpha(alpha);
        canvas.drawRect(extent, paint);
        canvas.restoreToCount(save);
    }

    private boolean canRun() {
        return host.isAttachedToWindow() && host.getWindowVisibility() == View.VISIBLE && host.isShown();
    }

    private void schedule(long delay) {
        if (scheduled) return;
        scheduled = true;
        host.postDelayed(this, Math.max(1L, delay));
    }

    public void stop() {
        if (scheduled) host.removeCallbacks(this);
        scheduled = false;
    }

    @Override public void run() {
        scheduled = false;
        if (isEnabled() && canRun()) host.invalidate();
    }
    @Override public void onViewAttachedToWindow(View v) { if (isEnabled()) host.invalidate(); }
    @Override public void onViewDetachedFromWindow(View v) { stop(); }
}
