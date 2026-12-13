/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.app.Activity;
import android.graphics.RenderEffect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import org.telegram.messenger.AndroidUtilities;
import android.graphics.Shader;

/**
 * Reconstructed from Cherrygram 11.7.0 arm64 class yqi (classes5.dex).
 * APK SHA-256: 5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721.
 * Naming adapted to public source call sites; no entitlement logic changed.
 */
public abstract class WindowBlurHelper {

    public static final class DimOverlayDrawable extends ColorDrawable {
        public DimOverlayDrawable(int i) {
            super(i);
        }
    }

    public static void setWindowBlur(Activity activity, boolean z, boolean z2, float f, float f2) {
        if (activity == null) {
            return;
        }
        hideStatusBar(activity.getWindow(), z2);
        setWindowBlurProgress(activity, z ? 1.0f : 0.0f, f, f2);
    }

    public static void setWindowBlurProgress(Activity activity, float f, float f2, float f3) {
        if (activity == null || Build.VERSION.SDK_INT < 31) {
            return;
        }
        applyBlur(activity.getWindow().getDecorView(), f, f2, f3);
    }

    public static void applyBlur(View view, float f, float f2, float f3) {
        float fM28979 = clamp(f);
        float f4 = (f2 < 0.0f ? 95.0f : AndroidUtilities.dp(f2)) * fM28979;
        view.setRenderEffect(f4 >= 1.0f ? RenderEffect.createBlurEffect(f4, f4, Shader.TileMode.DECAL) : null);
        applyDim(view, (f3 < 0.0f ? 0.1f : clamp(f3)) * fM28979);
    }

    public static void hideStatusBar(Window window, boolean z) {
        WindowInsetsController insetsController;
        if (window == null || Build.VERSION.SDK_INT < 30 || (insetsController = window.getInsetsController()) == null) {
            return;
        }
        if (!z) {
            insetsController.show(WindowInsets.Type.statusBars());
        } else {
            insetsController.setSystemBarsBehavior(2);
            insetsController.hide(WindowInsets.Type.statusBars());
        }
    }

    public static float clamp(float f) {
        return Math.max(0.0f, Math.min(1.0f, f));
    }

    public static void setWindowBlur(Activity activity, boolean z, boolean z2) {
        setWindowBlur(activity, z, z2, -1.0f, -1.0f);
    }

    public static void applyDim(View view, float f) {
        int iRound = Math.round(clamp(f) * 255.0f);
        if (iRound <= 0) {
            view.setForeground(null);
            return;
        }
        int i = iRound << 24;
        Drawable foreground = view.getForeground();
        if (!(foreground instanceof DimOverlayDrawable)) {
            view.setForeground(new DimOverlayDrawable(i));
            return;
        }
        DimOverlayDrawable c3117 = (DimOverlayDrawable) foreground;
        if (c3117.getColor() != i) {
            c3117.setColor(i);
        }
    }

    public static void setWindowBlurProgress(Activity activity, float f) {
        setWindowBlurProgress(activity, f, -1.0f, -1.0f);
    }
}
