/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (bw5).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.PopupSwipeBackLayout;

/** APK popup material, clipping and swipe-back background coordination.
 * Not yet wired into MessageMenuHelper; device rendering parity remains untested.
 */
public final class MessageMenuPopupContainer extends FrameLayout {
    private final RectF bounds = new RectF();
    private final RectF drawnBounds = new RectF();
    private final RectF pendingBounds = new RectF();
    private final Path clipPath = new Path();
    private final RecoveredMenuMaterial material;
    final ActionBarPopupWindowLayout popup;
    private final ViewTreeObserver.OnPreDrawListener preDrawListener = () -> {
        getMaterialBounds(pendingBounds);
        if (!pendingBounds.equals(drawnBounds)) {
            invalidate();
        }
        return true;
    };

    public MessageMenuPopupContainer(Context context, ActionBarPopupWindowLayout popup,
                              boolean alignRight, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.popup = popup;
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
        material = new RecoveredMenuMaterial(RecoveredMenuMaterial.createProvider(resourcesProvider));
        configureBackgrounds(resourcesProvider);
        addView(popup, new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT, Gravity.TOP | (alignRight ? Gravity.RIGHT : Gravity.LEFT)));
    }

    private static void clearBackground(ActionBarPopupWindowLayout layout, int verticalPadding) {
        layout.setBackground(null);
        layout.setBackgroundDrawable(null);
        layout.setPadding(0, verticalPadding, 0, verticalPadding);
    }

    private void configureBackgrounds(Theme.ResourcesProvider resourcesProvider) {
        clearBackground(popup, AndroidUtilities.dp(5));
        int gapColor = Theme.multAlpha(Theme.getColor(Theme.key_actionBarDefaultSubmenuItem,
                resourcesProvider), Theme.isCurrentThemeDay() ? 0.1f : 0.06f);
        ItemOptions.setGapBackgroundColor(popup, gapColor);
        popup.updateRadialSelectors();
        PopupSwipeBackLayout swipeBack = popup.getSwipeBack();
        if (swipeBack != null) {
            swipeBack.setForegroundOnGlass(true);
            swipeBack.addOnSwipeBackProgressListener((layout, target, progress) -> invalidate());
            for (int i = 1; i < swipeBack.getChildCount(); i++) {
                View child = swipeBack.getChildAt(i);
                if (child instanceof ActionBarPopupWindowLayout) {
                    ActionBarPopupWindowLayout nested = (ActionBarPopupWindowLayout) child;
                    clearBackground(nested, 0);
                    ItemOptions.setGapBackgroundColor(nested, gapColor);
                    nested.updateRadialSelectors();
                }
            }
        }
    }

    void getMaterialBounds(RectF out) {
        float width = popup.getMeasuredWidth() * popup.getBackScaleX();
        float height = popup.getMeasuredHeight() * popup.getBackScaleY();
        float left = popup.getLeft() + popup.getTranslationX();
        float top = popup.getTop() + popup.getTranslationY();
        PopupSwipeBackLayout swipeBack = popup.getSwipeBack();
        if (swipeBack != null && (swipeBack.stickToRight || popup.swipeBackGravityRight)) {
            float right = left + popup.getMeasuredWidth();
            out.set(right - width, top, right, top + height);
        } else {
            out.set(left, top, left + width, top + height);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        getMaterialBounds(bounds);
        drawnBounds.set(bounds);
        if (bounds.isEmpty()) {
            return;
        }
        float radius = Math.min(AndroidUtilities.dp(22), Math.min(bounds.width(), bounds.height()) / 2f);
        material.draw(canvas, bounds, radius, 1f);
        int save = canvas.save();
        try {
            clipPath.rewind();
            clipPath.addRoundRect(bounds, radius, radius, Path.Direction.CW);
            canvas.clipPath(clipPath);
            super.dispatchDraw(canvas);
        } finally {
            canvas.restoreToCount(save);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(preDrawListener);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (getViewTreeObserver().isAlive()) {
            getViewTreeObserver().removeOnPreDrawListener(preDrawListener);
        }
        super.onDetachedFromWindow();
    }
}
