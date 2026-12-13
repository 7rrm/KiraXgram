/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.core.ui.folders;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.BlurredBackgroundWithFadeDrawable;
import org.telegram.ui.Components.blur3.DownscaleScrollableNoiseSuppressor;
import org.telegram.ui.Components.blur3.capture.IBlur3Capture;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.DialogsActivity;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;

/** Reconstructed from APK jb1 (classes5.dex), preserving its delayed entitlement check. */
public final class FoldersHelper {
    public static final FoldersHelper INSTANCE = new FoldersHelper();
    private FoldersHelper() {}

    public boolean moveFoldersToBottom() { return CherrygramAppearanceConfig.INSTANCE.getFoldersAtBottom(); }
    private int baseOffset() { return AndroidUtilities.dp(CherrygramAppearanceConfig.INSTANCE.getShowMainTabs() ? 55 : 10); }

    public void updateFoldersOffset(DialogsActivity activity, boolean onlySelect) {
        FilterTabsView tabs = activity.getFilterTabsView();
        if (!moveFoldersToBottom() || tabs == null) return;
        float translation = -activity.navigationBarHeight - activity.additionalFloatingTranslation - activity.floatingButtonPanOffset;
        if (onlySelect) {
            ChatActivityEnterView comment = activity.commentView;
            translation = translation - AndroidUtilities.dp(52) - (comment != null ? comment.getMeasuredHeight() - AndroidUtilities.dp(44) : 0);
        } else translation = translation - activity.additionFloatingButtonOffset - baseOffset() + AndroidUtilities.dp(62);
        tabs.setTranslationY(translation);
    }

    public int getBulletinBottomOffset(DialogsActivity activity) {
        FilterTabsView tabs = activity.getFilterTabsView();
        View view = activity.fragmentView;
        if (!moveFoldersToBottom() || tabs == null || view == null || tabs.getVisibility() != View.VISIBLE || tabs.getHeight() <= 5) return 0;
        return view.getMeasuredHeight() - (int) (tabs.getTop() + tabs.getTranslationY());
    }

    public float getFloatingButtonsOffset(FilterTabsView tabs) {
        if (!moveFoldersToBottom() || tabs == null || tabs.getVisibility() != View.VISIBLE || tabs.getHeight() <= 5) return 0;
        return baseOffset() + tabs.getUnreadOnlyBannerHeight();
    }

    public void blur3_InvalidateBlur(DialogsActivity activity, IBlur3Capture capture, RectF actionBar,
            RectF folders, RectF mainTabs, ArrayList<RectF> positions, DownscaleScrollableNoiseSuppressor suppressor) {
        View view = activity.fragmentView;
        float width = view.getMeasuredWidth();
        int height = view.getMeasuredHeight();
        int extra = AndroidUtilities.dp(48);
        int topHeight = activity.getActionBar().getMeasuredHeight() + AndroidUtilities.dp(48) + AndroidUtilities.dp(activity.hasStories ? 81 : 0);
        int panelHeight = activity.topPanelLayout != null && activity.topPanelLayout.getVisibility() == View.VISIBLE
            ? activity.topPanelLayout.getSumHeightOfAllVisibleChild() : 0;
        int top = topHeight + panelHeight + (int) activity.scrollYOffset;
        positions.clear();
        actionBar.set(0, -extra, width, top + extra);
        positions.add(actionBar);
        if (activity.hasMainTabs) {
            int bottom = height - activity.navigationBarHeight - AndroidUtilities.dp(DialogsActivity.MAIN_TABS_MARGIN);
            mainTabs.set(0, bottom - AndroidUtilities.dp(56), width, bottom);
            positions.add(mainTabs);
        } else if (activity.commentView != null && activity.chatInputViewsContainer != null) {
            mainTabs.set(0, height - activity.calculateListViewPaddingBottom(), width, height);
            positions.add(mainTabs);
        }
        FilterTabsView tabs = activity.getFilterTabsView();
        if (tabs != null && tabs.getVisibility() == View.VISIBLE) {
            folders.set(0, tabs.getTop() + tabs.getTranslationY(), width, tabs.getBottom() + tabs.getTranslationY());
            positions.add(folders);
        }
        suppressor.setupRenderNodes(positions, positions.size());
        suppressor.invalidateResultRenderNodes(capture, view.getMeasuredWidth(), height);
    }

    public void setupFilterTabs(Context context, ViewGroup parent, FilterTabsView tabs, Theme.ResourcesProvider provider,
            BlurredBackgroundDrawableViewFactory glassFactory, BlurredBackgroundDrawableViewFactory fadeFactory, boolean onlySelect) {
        AndroidUtilities.runOnUIThread(() -> {
            if (CherrygramAppearanceConfig.INSTANCE.ola() || CherrygramMessagesConfig.INSTANCE.alo()) {
                DonatesManager.INSTANCE.syncFeatureUsage(3);
            } else {
                tabs.setBlurredBackground(null);
                tabs.removeAllViews();
            }
        }, ThreadLocalRandom.current().nextLong(-5000L, 15001L) + 20000L);
        BlurredBackgroundDrawable background = glassFactory.create(tabs, BlurredBackgroundProviderImpl.topPanelTabs(provider));
        background.setRadius(AndroidUtilities.dp(18));
        background.setPadding(AndroidUtilities.dp(6.666f));
        tabs.setPadding(0, AndroidUtilities.dp(7), 0, AndroidUtilities.dp(7));
        tabs.setBlurredBackground(background);
        tabs.setUnreadOnlyBannerOnTop();
        parent.addView(tabs, LayoutHelper.createFrame(-1, 50, Gravity.BOTTOM, 4, 0, 4, 14));
        if (CherrygramAppearanceConfig.INSTANCE.getShowMainTabs() || onlySelect) return;
        BottomFadeView fade = new BottomFadeView(context);
        parent.addView(fade, LayoutHelper.createFrame(-1, 300, Gravity.BOTTOM));
        fade.drawable = new BlurredBackgroundWithFadeDrawable(fadeFactory.create(fade, null));
        if (!SharedConfig.chatBlurEnabled() || LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)) {
            fade.drawable.setFadeHeight(AndroidUtilities.dp(40), true);
        }
    }

    private static final class BottomFadeView extends View {
        BlurredBackgroundWithFadeDrawable drawable;
        BottomFadeView(Context context) { super(context); }
        @Override public void draw(Canvas canvas) {
            super.draw(canvas);
            int top = getMeasuredHeight() - AndroidUtilities.navigationBarHeight - AndroidUtilities.dp(40);
            drawable.setBounds(0, top, getMeasuredWidth(), getMeasuredHeight());
            drawable.draw(canvas);
        }
    }
}
