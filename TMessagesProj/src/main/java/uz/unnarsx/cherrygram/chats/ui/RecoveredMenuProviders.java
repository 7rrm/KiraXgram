/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.Color;
import androidx.core.graphics.ColorUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProvider;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProviderBuilder;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;

/** APK factories ᛉ.ኤ and ᛉ.ࢽ; theme field names recovered from czf's key registry. */
public final class RecoveredMenuProviders {
    private RecoveredMenuProviders() {}
    public static BlurredBackgroundProvider reactions(Theme.ResourcesProvider provider) {
        return new BlurredBackgroundProviderBuilder(provider) {
            private int stroke(int value) {
                return Theme.isCompactMode(provider) && Color.alpha(Theme.getColor(Theme.key_chat_compact_glassOutline, provider)) != 0 ? 0 : value;
            }
            @Override public int getStrokeColorTop() { return stroke(super.getStrokeColorTop()); }
            @Override public int getStrokeColorBottom() { return stroke(super.getStrokeColorBottom()); }
            @Override public int getShadowColor() {
                return Theme.isCompactMode(provider) ? Theme.getColor(Theme.key_chat_compact_glassShadow, provider) : super.getShadowColor();
            }
            @Override public float getShadowRadius() { return Theme.isCompactMode(provider) ? AndroidUtilities.dpf2(2.25f) : super.getShadowRadius(); }
            @Override public float getShadowDy() { return Theme.isCompactMode(provider) ? AndroidUtilities.dpf2(1f) : super.getShadowDy(); }
            @Override public float getOutlineWidth() { return AndroidUtilities.dpf2(0.6f); }
            @Override public int getOutlineColor() { return Theme.isCompactMode(provider) ? Theme.getColor(Theme.key_chat_compact_glassOutline, provider) : 0; }
            @Override public int getOutlineShadowColor() { return Theme.isCompactMode(provider) ? Theme.getColor(Theme.key_chat_compact_glassHairline, provider) : 0; }
        }.setBackgroundColor((p, dark) -> {
            if (BlurredBackgroundProviderImpl.checkBlurEnabled(provider)) {
                return Theme.multAlpha(Theme.getColor(Theme.key_chat_topPanelBackground, p), LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS) ? 0.85f : 0.76f);
            }
            return ColorUtils.setAlphaComponent(Theme.getColor(dark ? Theme.key_actionBarDefault : Theme.key_chat_topPanelBackground, p), 255);
        }).setStrokeColorTop(0xFFFFFFFF, 0x20FFFFFF)
          .setStrokeColorBottom(0xFFFFFFFF, 0x14FFFFFF)
          .setShadowColor(0x20000000, 0)
          .setStrokeWidth(AndroidUtilities.dpf2(0.55f), AndroidUtilities.dpf2(0.55f)).build();
    }
    static BlurredBackgroundProvider popup(Theme.ResourcesProvider provider) {
        return new BlurredBackgroundProviderBuilder(provider)
            .setBackgroundColor((p, dark) -> solveOverlay(Theme.getColor(Theme.key_windowBackgroundWhite, p),
                Theme.getColor(Theme.key_glass_targetMainTopPanel, p), LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS) ? 0.85f : 0.76f))
            .setStrokeColorTop(0x11000000, 0x06FFFFFF)
            .setStrokeColorBottom(0x20000000, 0x11FFFFFF)
            .setShadowColor(0x20000000, 0x04FFFFFF)
            .setShadowLayer(AndroidUtilities.dpf2(2.667f), 0, AndroidUtilities.dpf2(0.85f))
            .setStrokeWidth(AndroidUtilities.dpf2(0.4f), AndroidUtilities.dpf2(0.4f)).build();
    }
    private static int clamp(int value) { return Math.max(0, Math.min(255, value)); }
    private static int solveOverlay(int background, int target, float opacity) {
        float alpha = Math.max(0, Math.min(1, opacity));
        if (alpha <= 0) return 0;
        if (alpha >= 1) return ColorUtils.setAlphaComponent(target, 255);
        float inverse = 1 - alpha;
        return Color.argb(clamp(Math.round(alpha * 255)),
            clamp(Math.round((Color.red(target) - Color.red(background) * inverse) / alpha)),
            clamp(Math.round((Color.green(target) - Color.green(background) * inverse) / alpha)),
            clamp(Math.round((Color.blue(target) - Color.blue(background) * inverse) / alpha)));
    }
}
