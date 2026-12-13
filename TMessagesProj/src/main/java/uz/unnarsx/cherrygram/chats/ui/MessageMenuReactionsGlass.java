/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import org.telegram.messenger.AndroidUtilities;
import androidx.core.graphics.ColorUtils;
import org.telegram.ui.ActionBar.Theme;

/** Recovered from APK xx5. Provider adaptation is documented in APK_RECOVERY.md. */
public class MessageMenuReactionsGlass {

    public final RecoveredMenuMaterial f15920;

    public final RecoveredMenuMaterial f15921;

    public final RecoveredMenuMaterial f15922;

    public final RecoveredMenuMaterial f15923;

    public MessageMenuReactionsGlass(Theme.ResourcesProvider r2) {
        this.f15923 = createMaterial(r2);
        this.f15920 = createMaterial(r2);
        this.f15921 = createMaterial(r2);
        this.f15922 = createMaterial(r2);
    }

    public static RecoveredMenuMaterial createMaterial(Theme.ResourcesProvider r1) {
        return new RecoveredMenuMaterial(RecoveredMenuMaterial.createProvider(r1));
    }

    public void draw(Canvas canvas, RectF rectF, float f, int i, boolean z) {
        RecoveredMenuMaterial RecoveredMenuMaterialVar;
        if (rectF.width() <= 0.0f || rectF.height() <= 0.0f || i <= 0) {
            return;
        }
        float fM28871 = i / 255.0f;
        if (z) {
            if (f > 0.0f) {
                this.f15922.drawWithColor(canvas, rectF, f, fM28871, windowColor(rectF));
                return;
            }
            return;
        }
        float fHeight = rectF.height();
        if (fHeight < AndroidUtilities.dp(12.0f)) {
            RecoveredMenuMaterialVar = this.f15921;
        } else {
            RecoveredMenuMaterialVar = fHeight < ((float) AndroidUtilities.dp(24.0f)) ? this.f15920 : this.f15923;
        }
        if (RecoveredMenuMaterialVar == this.f15923 && i < 255) {
            fM28871 = adjustAlpha(fM28871);
        }
        RecoveredMenuMaterialVar.draw(canvas, rectF, f, fM28871);
    }

    public final float adjustAlpha(float f) {
        float fAlpha = Color.alpha(this.f15923.getBackgroundColor()) / 255.0f;
        return (fAlpha <= 0.0f || fAlpha >= 0.999f) ? f : Math.max(0.0f, Math.min(1.0f, (1.0f - ((1.0f - fAlpha) / (1.0f - ((1.0f - f) * fAlpha)))) / fAlpha));
    }

    public final int windowColor(RectF rectF) {
        int iM29024 = this.f15922.getBackgroundColor();
        float fMax = Math.max(0.0f, Math.min(1.0f, (rectF.height() - AndroidUtilities.dp(56.0f)) / AndroidUtilities.dp(80.0f)));
        int iAlpha = Color.alpha(iM29024);
        return ColorUtils.setAlphaComponent(iM29024, Math.round(iAlpha + ((Math.max(iAlpha, 240) - iAlpha) * fMax)));
    }
}
