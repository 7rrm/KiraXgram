/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;

/** APK uw1: glass menu background preserving the existing popup's padding. */
public final class GlassPopupBackground extends Drawable {
    private final Rect padding;
    private final RectF bounds = new RectF();
    private final float radius;
    private final RecoveredMenuMaterial material;
    private int alpha = 255;
    public GlassPopupBackground(BlurredBackgroundColorProvider colors, Rect padding, float radius) {
        material = new RecoveredMenuMaterial(colors);
        material.setAllowTranslucency(true);
        this.padding = new Rect(padding);
        this.radius = radius;
    }
    public static BlurredBackgroundColorProvider colors(Theme.ResourcesProvider provider) { return RecoveredMenuProviders.popup(provider); }
    public static void apply(ItemOptions options, Theme.ResourcesProvider provider) {
        BlurredBackgroundColorProvider colors = colors(provider);
        ViewGroup layout = options.getLayout();
        if (layout instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout) apply((ActionBarPopupWindow.ActionBarPopupWindowLayout) layout, colors);
        else if (layout != null) {
            for (int i=0;i<layout.getChildCount();i++) {
                View child=layout.getChildAt(i);
                if (child instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout) apply((ActionBarPopupWindow.ActionBarPopupWindowLayout) child, colors);
            }
        }
        options.setSelectorColor(Theme.multAlpha(Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, provider), Theme.isCurrentThemeDark() ? 0.1f : 0.06f));
    }
    public static void apply(ActionBarPopupWindow.ActionBarPopupWindowLayout layout, BlurredBackgroundColorProvider colors) {
        if (layout == null) return;
        layout.setBackground(new GlassPopupBackground(colors, layout.getPadding(), AndroidUtilities.dp(12)));
        if (layout.getSwipeBack()!=null) layout.getSwipeBack().setForegroundOnGlass(true);
    }
    @Override public void draw(Canvas canvas) {
        Rect b=getBounds();
        bounds.set(b.left+padding.left,b.top+padding.top,b.right-padding.right,b.bottom-padding.bottom);
        material.draw(canvas,bounds,radius,alpha/255f);
    }
    @Override public int getAlpha(){return alpha;}
    @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    @Override public boolean getPadding(Rect out){out.set(padding);return true;}
    @Override public void setAlpha(int value){if(alpha!=value){alpha=value;invalidateSelf();}}
    @Override public void setColorFilter(ColorFilter filter){}
}
