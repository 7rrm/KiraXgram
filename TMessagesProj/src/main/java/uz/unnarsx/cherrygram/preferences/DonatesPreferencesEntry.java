/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.os.Build;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.SimpleActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.StickerImageView;
import org.telegram.ui.Components.TableView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;

import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;
import uz.unnarsx.cherrygram.chats.ui.WindowBlurHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.firebase.remoteConfig.RemoteConfigHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.donates.DonatesManager;
import uz.unnarsx.cherrygram.misc.Constants;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class DonatesPreferencesEntry extends BaseCGPreferencesEntry implements NotificationCenter.NotificationCenterDelegate {

    private final boolean isTestBackend = getConnectionsManager().isTestBackend();
    private boolean didDonate = DonatesManager.INSTANCE.checkAllDonatedAccounts() || DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace();
    private boolean showDonates = !isTestBackend && (ApplicationLoader.isStandaloneBuild() || didDonate);
    public DonatesPreferencesEntry forceShowDonates(boolean force) {
        if (force) this.showDonates = !isTestBackend;
        return this;
    }

    private static final float BADGE_BLUR_RADIUS_DP = 10f;

    private static final int MENU_REFRESH = 1;

    private FrameLayout stickerFrame;
    private StickerImageView stickerImageView;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("donates_screen");
        return getString(R.string.DP_SupportOptions);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Support;
    }

    @Override
    public boolean onFragmentCreate() {
        getNotificationCenter().addObserver(this, NotificationCenter.cgDonatesLoaded);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        getNotificationCenter().removeObserver(this, NotificationCenter.cgDonatesLoaded);
    }

    @Override
    public View createView(Context context) {
        if (!isTestBackend) {
            simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
                @Override
                public void onItemClick(int id) {
                    if (id == -1) {
                        finishFragment();
                    } else if (id == MENU_REFRESH) {
                        Continuation<Object> suspendResult = new Continuation<>() {
                            @NonNull
                            @Override
                            public CoroutineContext getContext() {
                                return EmptyCoroutineContext.INSTANCE;
                            }

                            @Override
                            public void resumeWith(@NonNull Object o) {

                            }
                        };
                        DonatesManager.INSTANCE.startAutoRefresh(getContext(), true, false, suspendResult);
                        RemoteConfigHelper.INSTANCE.fetchAndActivate(true, suspendResult);
                    }
                }
            });

            SimpleActionBarMenu menu = simpleActionBar.createMenu();
            SimpleActionBarMenuItem otherItem = menu.addItem(0, R.drawable.ic_ab_other);
            otherItem.setContentDescription(getString(R.string.AccDescrMoreOptions));
            otherItem.addSubItem(MENU_REFRESH, R.drawable.msg_retry, getString(R.string.Refresh));
        }

        return super.createView(context);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (stickerFrame == null) {
            stickerFrame = new FrameLayout(getContext()) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY), heightMeasureSpec);
                }
            };
            stickerImageView = new StickerImageView(getContext(), getCurrentAccount());
            stickerImageView.setStickerPackName(isTestBackend ? AndroidUtilities.STICKERS_PLACEHOLDER_PACK_NAME : "HotCherry");
            stickerImageView.getImageReceiver().setAutoRepeat(1);
            stickerFrame.addView(stickerImageView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        }
        int width = 180, height = 180, top = dp(4), bottom = dp(4);
        if (showDonates && DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace()) {
            stickerImageView.setStickerNum(33);
            width = dp(65);
            height = dp(55);
            top = 0;
            bottom = dp(2);
        } else if (showDonates && DonatesManager.INSTANCE.checkAllDonatedAccounts()) {
            stickerImageView.setStickerNum(24);
        } else {
            stickerImageView.setStickerNum(7);
        }
        stickerImageView.setLayoutParams(LayoutHelper.createFrame(width, height, Gravity.CENTER, 0, top, 0, bottom));
        stickerImageView.invalidate();
        items.add(UItem.asFullyCustom(stickerFrame));

        TableView stickerInfoTable = new TableView(getContext(), getResourceProvider());
        stickerInfoTable.setPadding(dp(15), 0, dp(15), dp(10));
        CharSequence moreInfoText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_DonatesMoreInfo),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), Constants.CG_AUTHOR_URL)
        );
        stickerInfoTable.addFullRow(
                didDonate && !isTestBackend ? getString(R.string.DP_DonatesThanks) : moreInfoText,
                false, true, 15, true
        );
        items.add(UItem.asFullyCustom(stickerInfoTable));

        if (!showDonates) return;

        items.add(UItem.asHeader(getString(R.string.DP_DonateBadge)));
        TableView bonusesPriceTable = new TableView(getContext(), getResourceProvider());
        bonusesPriceTable.setPadding(dp(15), 0, dp(15), dp(10));
        bonusesPriceTable.setFirstColumnWidthFraction(.35f);
        bonusesPriceTable.addRow(getString(R.string.X5_SubscriptionPrice), getString(R.string.X5_SubscriptionBenefits), null);
        bonusesPriceTable.addRow(getString(R.string.X5_StarsStandardPrice), generateDescForDonates(bonusesPriceTable));
        bonusesPriceTable.addRow(getString(R.string.X5_StarsFullPrice), generateDescForMarketplace(bonusesPriceTable));

        bonusesPriceTable.addFullRow(AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Cheque),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), uz.unnarsx.cherrygram.misc.Constants.CG_AUTHOR_URL)
        ));
        int counter = DonatesManager.INSTANCE.donatesCounter(2);
        if (counter > 1) {
            CharSequence countText = AndroidUtilities.replaceSingleTag(formatPluralString("DP_Donate_Counter", counter),
                    Theme.key_windowBackgroundWhiteLinkText,
                    AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                    null
            );
            bonusesPriceTable.addFullRow(countText, false, true, 15, false);
        }
        items.add(SettingsHelper.asCustomWithBackground(bonusesPriceTable));
        items.add(UItem.asShadow(AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Terms),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), Constants.CG_DONATIONS_AND_TERMS_URL)
        )));

        CharSequence paymentInstructions = AndroidUtilities.replaceSingleTag(getString(R.string.X5_StarsManualInstructions),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), Constants.CG_AUTHOR_URL));
        items.add(UItem.asShadow(paymentInstructions));
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.cgDonatesLoaded) {
            didDonate = DonatesManager.INSTANCE.checkAllDonatedAccounts() || DonatesManager.INSTANCE.checkAllDonatedAccountsForMarketplace();
            updateRows(true);
        }
    }


    private SpannableStringBuilder generateDescForDonates(TableView tableView) {
        CharSequence badgeTitle = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_Badge_desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> {
                    WindowBlurHelper.setWindowBlur(getParentActivity(), true, true, BADGE_BLUR_RADIUS_DP, 0f);
                    ItemOptions.makeOptions(DonatesPreferencesEntry.this, tableView)
                            .addEmojiStatus(getUserConfig().getCurrentUser(), Constants.CHERRY_EMOJI_ID_VERIFIED, false)
                            .forceTop(true)
                            .setDrawScrim(false)
                            .setGravity(Gravity.RIGHT)
                            .translate(-dp(30), dp(50))
                            .setOnDismiss(() -> WindowBlurHelper.setWindowBlur(getParentActivity(), false, false))
                            .show();
                }
        );

        CharSequence compactMessageMenuText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_MsgMenuCompactView_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/message_menu?r=compactMsgMenu")
        );

        CharSequence foldersAtTheBottomText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_FoldersAtBottom_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/folders?r=foldersAtBottom")
        );

        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(badgeTitle);
        sb.append("\n");
        sb.append(compactMessageMenuText);
        sb.append("\n");
        sb.append(foldersAtTheBottomText);
        CharSequence edgeLink = AndroidUtilities.replaceSingleTag(getString(R.string.X5_GlareBenefitEdges),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/chats?r=capsuleRimGlare")
        );
        CharSequence capsuleLink = AndroidUtilities.replaceSingleTag(getString(R.string.X5_GlareBenefitCapsules),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/chats?r=headerEdgeGlare")
        );
        sb.append("\n");
        sb.append(android.text.TextUtils.expandTemplate(getString(R.string.X5_GlareBenefit), edgeLink, capsuleLink));

        return formatSubscriptionBenefits(sb);
    }

    private SpannableStringBuilder generateDescForMarketplace(TableView tableView) {
        CharSequence epicBadgeTitle = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_EpicBadge_desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> {
                    WindowBlurHelper.setWindowBlur(getParentActivity(), true, true, BADGE_BLUR_RADIUS_DP, 0f);
                    ItemOptions.makeOptions(DonatesPreferencesEntry.this, tableView)
                            .addEmojiStatus(getUserConfig().getCurrentUser(), Constants.CHERRY_EMOJI_ID_VERIFIED, true)
                            .forceTop(true)
                            .setDrawScrim(false)
                            .setGravity(Gravity.RIGHT)
                            .translate(-dp(30), dp(100))
                            .setOnDismiss(() -> WindowBlurHelper.setWindowBlur(getParentActivity(), false, false))
                            .show();
                }
        );
        CharSequence marketPlaceText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_GiftMarket_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> presentFragment(new SettingsActivity())
        );
        CharSequence filterText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_MessageFilter_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> CherrygramPreferencesNavigator.INSTANCE.createMessageFilter(DonatesPreferencesEntry.this)
        );
        CharSequence messageMenuText = AndroidUtilities.replaceSingleTag(getString(R.string.DP_Donate_MessageMenu_Desc),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> Browser.openUrl(getContext(), "https://t.me/cgSettings/message_menu?r=iosMsgMenu")
        );

        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(epicBadgeTitle);
        sb.append("\n");
        sb.append(marketPlaceText);
        sb.append("\n");
        sb.append(filterText);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sb.append("\n");
            sb.append(messageMenuText);
        }

        sb.append("\n");
        sb.append(AndroidUtilities.replaceSingleTag(getString(R.string.X5_MaterialBenefit),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> presentFragment(new MaterialPreferencesEntry())));

        sb.append("\n");
        sb.append(AndroidUtilities.replaceSingleTag(getString(R.string.X5GhostBenefit),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> presentFragment(new GhostPreferencesEntry())));

        sb.append("\n");
        sb.append(AndroidUtilities.replaceSingleTag(getString(R.string.X5SavedBenefit),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> presentFragment(new SavedMessagesPreferencesEntry())));

        sb.append("\n");
        sb.append(AndroidUtilities.replaceSingleTag(getString(R.string.X5BurnBenefit),
                Theme.key_windowBackgroundWhiteLinkText,
                AndroidUtilities.REPLACING_TAG_TYPE_LINKBOLD,
                () -> CherrygramPreferencesNavigator.INSTANCE.createMessageMenu(DonatesPreferencesEntry.this)));

        return formatSubscriptionBenefits(sb);
    }

    /** Preserve clickable spans while putting each number on its own themed line. */
    private SpannableStringBuilder formatSubscriptionBenefits(CharSequence text) {
        SpannableStringBuilder result = new SpannableStringBuilder(text);
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?m)^[\\t ]*([0-9٠-٩]+\\.)[\\t ]*").matcher(text);
        ArrayList<int[]> markers = new ArrayList<>();
        while (matcher.find()) markers.add(new int[]{matcher.start(), matcher.end(), matcher.start(1), matcher.end(1)});
        for (int i = markers.size() - 1; i >= 0; i--) {
            int[] marker = markers.get(i);
            String number = text.subSequence(marker[2], marker[3]).toString();
            // A number alone has no strong RTL character, so Android otherwise aligns it left.
            // RLM aligns the paragraph right; LRI/PDI isolate the entire number-dot token.
            String direction = org.telegram.messenger.LocaleController.isRTL ? "\u200F\u2066" : "\u2066";
            String endDirection = "\u2069";
            // The existing separator already starts this item on a new line: no extra blank line.
            result.replace(marker[0], marker[1], direction + number + endDirection + "\n");
            int start = marker[0] + direction.length();
            result.setSpan(new android.text.style.CharacterStyle() {
                @Override public void updateDrawState(android.text.TextPaint paint) {
                    paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteLinkText, getResourceProvider()));
                }
            }, start, start + number.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return result;
    }


}
