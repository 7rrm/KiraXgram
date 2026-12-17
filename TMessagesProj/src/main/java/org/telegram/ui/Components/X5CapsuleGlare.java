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
    private final Rect drawableBounds = new Rect();
    private final RectF outer = new RectF(), extent = new RectF();
    private final float[] outerRadii = new float[8];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix shaderMatrix = new Matrix();
    private LinearGradient gradient;
    private boolean hasShape, scheduled, shaderDark;

    public X5CapsuleGlare(View host) {
        this.host = host;
        host.addOnAttachStateChangeListener(this);
    }

    public static boolean isEnabled() {
        return CherrygramChatsConfig.INSTANCE.getHeaderEdgeGlare()
            && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    }

    public void begin() {
        surface.rewind();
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
        float sx = child.getScaleX(), sy = child.getScaleY();
        float left = child.getX() + child.getPivotX() * (1f-sx);
        float top = child.getY() + child.getPivotY() * (1f-sy);
        outer.set(left, top, left+child.getWidth()*sx, top+child.getHeight()*sy);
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
            paint.setShader(gradient);
        }
        float halfBand = Math.max(AndroidUtilities.dp(12), extent.width()*.325f);
        float skew = extent.height()*.35f;
        float x = extent.left-halfBand-skew + (phase/(float)SWEEP_MS)*(extent.width()+2*(halfBand+skew));
        shaderMatrix.setScale(halfBand, 1f);
        shaderMatrix.postRotate(-16f);
        shaderMatrix.postTranslate(x, extent.centerY());
        gradient.setLocalMatrix(shaderMatrix);
        int save = canvas.save();
        canvas.clipPath(surface);
        canvas.drawRect(extent, paint);
        canvas.restoreToCount(save);
        schedule(16L);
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
