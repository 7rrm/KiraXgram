/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation of APK 11.7.0 jw5.
 * See LICENSE, ADDITIONAL_TERMS.md and docs/recovery/menu-main-coordinator.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.text.TextUtils;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.ui.Stars.StarsIntroActivity;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatActionCell;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatScrimPopupContainerLayout;
import org.telegram.ui.Components.ReactionsContainerLayout;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.premium.PremiumLicense;

/** Per-account menu lifecycle. Collaborators retain the recovered typed APK algorithms. */
public final class MessageMenuHelper {
    public static final long LONG_PRESS_DURATION = 320L;
    private static final MessageMenuHelper[] INSTANCES = new MessageMenuHelper[UserConfig.MAX_ACCOUNT_COUNT];
    private final MessageMenuPressController press = new MessageMenuPressController();
    private final ArrayList<Runnable> afterClose = new ArrayList<>();
    private final int[] location = new int[2];
    private ChatActivity chat;
    private Activity activity;
    private View source, preview, reactions;
    private MessageMenuPopupContainer popup;
    private ScrollView scroll;
    private MessageMenuScrollView scrollController;
    private MessageMenuAlbumView album;
    private MessageMenuCloneOwner owner;
    private MessageMenuVideoHandoff video;
    private MessageMenuSelectionController selection;
    private MessageMenuTransitionFrame frame;
    private MessageMenuTransitionAnimator transition;
    private ViewTreeObserver.OnPreDrawListener preDraw;
    private boolean closing, keyboardWasVisible, nativeBlur;
    private MessageObject temporaryCaption;
    private CharSequence originalCaption;
    private String originalText;
    private boolean touchDown, tracking, dragged, cancelChatTouch;
    private float touchX, touchY, startX, startY;
    private View dragRoot, pressedItem;
    private long generation;
    private int keyboardStableFrames;
    private long keyboardDeadline;
    private final Runnable keyboardGuard = new Runnable() {
        @Override public void run() {
            if (chat == null || closing || activity == null) return;
            boolean visible = chat.windowInsetsStateHolder.getHolderAnimatedImeBottomInset() > AndroidUtilities.dp(1)
                    || chat.isKeyboardVisible();
            keyboardStableFrames = visible ? 0 : keyboardStableFrames + 1;
            if (keyboardStableFrames >= 3) WindowBlurHelper.hideStatusBar(activity.getWindow(), true);
            else if (System.currentTimeMillis() <= keyboardDeadline) AndroidUtilities.runOnUIThread(this, 16L);
        }
    };

    private MessageMenuHelper() {}
    public static MessageMenuHelper getInstance(int account) {
        if (account < 0 || account >= INSTANCES.length) throw new IllegalArgumentException("account");
        synchronized (INSTANCES) {
            if (INSTANCES[account] == null) INSTANCES[account] = new MessageMenuHelper();
            return INSTANCES[account];
        }
    }
    public boolean allowNewMessageMenu() {
        return Build.VERSION.SDK_INT >= 30
                && PremiumLicense.isFeatureUnlocked(PremiumLicense.FEATURE_IOS_MESSAGE_MENU)
                && CherrygramMessagesConfig.INSTANCE.vA()
                && CherrygramMessagesConfig.INSTANCE.getBlurMessageMenuBackground();
    }
    public boolean allowNewMessageMenu(MessageObject message) {
        return (message == null || !(message.messageOwner.action instanceof TLRPC.TL_messageActionSetMessagesTTL))
                && allowNewMessageMenu();
    }
    public static boolean useNativeBlur() {
        return Build.VERSION.SDK_INT >= 31 && CherrygramMessagesConfig.INSTANCE.getMsgMenuNativeBlur();
    }
    public static boolean isMenuOnRight(View view, MessageObject message) {
        return view instanceof ChatMessageCell && message != null && message.isOutOwner();
    }
    public static int getMessageMenuGapColor(Theme.ResourcesProvider provider) {
        return Theme.multAlpha(Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, provider),
                Theme.isCurrentThemeDay() ? .1f : .06f);
    }
    public boolean showGap() { return !Theme.getActiveTheme().isMonet(); }
    public ActionBarPopupWindow.GapView createGap(Context context, Theme.ResourcesProvider provider) {
        ActionBarPopupWindow.GapView gap = !showGap() ? new ActionBarPopupWindow.GapView(context, 0)
                : allowNewMessageMenu() ? new ActionBarPopupWindow.GapView(context, getMessageMenuGapColor(provider))
                : new ActionBarPopupWindow.GapView(context, provider);
        if (!showGap()) gap.setVisibility(View.GONE);
        return gap;
    }
    public boolean openMenuByLongPress() {
        return allowNewMessageMenu() && CherrygramMessagesConfig.INSTANCE.getMsgMenuOpenByLongPress();
    }
    public long getLongPressDuration() {
        return openMenuByLongPress() ? LONG_PRESS_DURATION : ViewConfiguration.getLongPressTimeout();
    }
    public long getCloseAnimationDuration() {
        return animationDuration(MessageMenuSpring.duration(.32f, 1) + 90L) + 64L;
    }
    private long animationDuration(long value) {
        if (chat == null || !CherrygramMessagesConfig.INSTANCE.getFixMsgMenuAnimation()) return value;
        float scale = Settings.Global.getFloat(chat.getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1);
        return scale > .5f ? value / 2 : value;
    }
    public void setMessagePressed(View view, boolean pressed) { press.setPressed(view, pressed, openMenuByLongPress()); }
    public void activatePress(View view) { press.activate(view); }
    public void releasePress(View view) { press.release(view); }
    public void applyPressScale(Canvas canvas, View view) {
        if (press.contains(view) && view.getScaleX() != 1)
            canvas.scale(view.getScaleX(), view.getScaleY(), view.getX() + view.getPivotX(), view.getY() + view.getPivotY());
    }
    public boolean checkMenuTextSelectionTap(MotionEvent event) {
        return selection != null && selection.checkSelectionTap(event);
    }
    public void runAfterMenuClosed(Runnable runnable) {
        if (chat == null) AndroidUtilities.runOnUIThread(runnable);
        else afterClose.add(runnable);
    }

    public void createMenu(ChatActivity host, View original, ChatScrimPopupContainerLayout root,
            ReactionsContainerLayout reactionView, MessageObject message,
            ActionBarPopupWindow.ActionBarPopupWindowLayout menu) {
        MessageMenuTrace.mark(menu, "ios-createMenu-enter");
        if (chat != null) cleanup();
        long token = ++generation;
        chat = host;
        activity = host.getParentActivity();
        source = original;
        nativeBlur = useNativeBlur();
        closing = false;
        // jw5.m521: use the parent position plus the child's translated position.
        if (original.getParent() instanceof View) {
            ((View) original.getParent()).getLocationOnScreen(location);
            location[0] += (int) original.getX();
            location[1] += (int) original.getY();
        } else original.getLocationOnScreen(location);
        boolean right = isMenuOnRight(original, message);
        album = CherrygramMessagesConfig.INSTANCE.getMsgMenuShowWholeAlbum()
                ? MessageMenuAlbumView.create(host.getContext(), original) : null;
        if (album == null && original instanceof ChatMessageCell) {
            ChatMessageCell cell = (ChatMessageCell) original;
            if (message.messageOwner.grouped_id != 0) {
                CharSequence caption = host.getChatsHelper().getMessageCaption(cell.getPrimaryMessageObject(), host.getValidGroupedMessage(message));
                CharSequence selected = host.getChatsHelper().getMessageCaption(message, null);
                if (!android.text.TextUtils.isEmpty(caption) && android.text.TextUtils.isEmpty(selected)) {
                    temporaryCaption = message;
                    originalCaption = message.caption;
                    originalText = message.messageOwner.message;
                    message.caption = caption;
                    message.messageOwner.message = caption.toString();
                }
            }
        }
        owner = new MessageMenuCloneOwner(host, () -> !host.isPeerNoForwards() && !message.messageOwner.noforwards,
                this::runAfterMenuClosed, this::animationDuration, selected -> selected == temporaryCaption);
        MessageMenuCloneCell clone = album == null && original instanceof ChatMessageCell
                ? owner.createClone(message, original, false, MessageMenuTransitionGeometry.isDocumentGroup((ChatMessageCell) original)) : null;
        if (album != null) {
            owner.bindAlbum(album);
            preview = album;
        } else if (clone != null) preview = clone;
        else if (original instanceof ChatActionCell) {
            ChatActionCell action = new ChatActionCell(host.getContext(), false, host.getResourceProvider());
            action.setDelegate(((ChatActionCell) original).getDelegate());
            action.setMessageObject(message);
            preview = action;
        }
        scrollController = new MessageMenuScrollView();
        scroll = scrollController.create(host);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        int top = AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight()
                + host.windowInsetsStateHolder.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars()).top;
        int height = AndroidUtilities.displaySize.y + top + AndroidUtilities.navigationBarHeight;
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, height));
        LinearLayout stack = new LinearLayout(host.getContext());
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        stack.setClipChildren(false);
        stack.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        // Original APK m521 uses an empty FrameLayout, NOT a plain View.
        // View.onMeasure/getDefaultSize consumes the entire AT_MOST height;
        // in this vertical stack that starves the action panel to height zero.
        // FrameLayout resolves WRAP_CONTENT against its suggested minimum.
        FrameLayout spacer = new FrameLayout(host.getContext());
        spacer.setMinimumHeight(top + Math.min((top + AndroidUtilities.dp(72) + (album != null ? album.getAlbumHeight() : original.getHeight())) / 4, AndroidUtilities.displaySize.y / 2));
        stack.addView(spacer, new LinearLayout.LayoutParams(-1, -2));
        reactions = reactionView;
        if (reactionView != null) {
            detach(reactionView);
            LinearLayout.LayoutParams reactionParams = new LinearLayout.LayoutParams(reactionWidth(host, message), AndroidUtilities.dp(72));
            reactionParams.gravity = Gravity.CENTER_HORIZONTAL;
            stack.addView(reactionView, reactionParams);
            scrollController.setReactions(reactionView);
        }
        if (clone != null && message.isRoundVideo() && MediaController.getInstance().isPlayingMessage(message)) {
            video = new MessageMenuVideoHandoff(host, clone, owner);
            owner.setVideo(video);
            stack.addView(video.container, centered());
            video.start(message);
        } else if (preview != null) stack.addView(preview, centered());
        else if (message.isRoundVideo() && MediaController.getInstance().isPlayingMessage(message))
            MediaController.getInstance().cleanupPlayer(true, true);
        scrollController.setCell(clone);
        scrollController.setAlbum(album);
        root.setPopupWindowLayout(menu);
        Rect padding = new Rect(menu.getPadding());
        detach(menu);
        popup = new MessageMenuPopupContainer(host.getContext(), menu, right, host.getResourceProvider());
        popup.setPadding(padding.left, padding.top, padding.right, padding.bottom);
        LinearLayout.LayoutParams popupParams = new LinearLayout.LayoutParams(-2, -2);
        popupParams.gravity = right ? Gravity.RIGHT : Gravity.LEFT;
        popupParams.leftMargin = AndroidUtilities.dp(right ? 36 : 16);
        popupParams.rightMargin = AndroidUtilities.dp(right ? 16 : 36);
        stack.addView(popup, popupParams);
        addNotices(host, root, message, menu, padding, stack, right);
        View footer = new View(host.getContext()) {
            private int initialHeight;
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int current = menu.getMeasuredHeight();
                if (initialHeight == 0) initialHeight = current;
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(Math.max(top, AndroidUtilities.navigationBarHeight)
                        + Math.max(0, initialHeight - current), MeasureSpec.EXACTLY));
            }
        };
        stack.addView(footer, new LinearLayout.LayoutParams(-1, -2));
        if (clone != null) {
            selection = new MessageMenuSelectionController(host, scroll, stack, this::runAfterMenuClosed);
            selection.setOnSelectionStarted(owner::cancelTouch);
            owner.setSelection(selection);
            scroll.addView(selection.getContainer());
        } else scroll.addView(stack);
        root.addView(scroll);
        MessageMenuTrace.mark(menu, "ios-stack-attached selection=" + (selection != null)
                + " preview=" + (preview == null ? "none" : preview.getClass().getSimpleName())
                + " nativeBlur=" + nativeBlur);
        // Original m521 uses display height, not the expanded scroll height.
        if (nativeBlur) root.setMinimumHeight(AndroidUtilities.displaySize.y);
        root.setClipChildren(false);
        scroll.setClipChildren(false);
        if (touchDown) {
            tracking = true;
            cancelChatTouch = true;
            startX = touchX;
            startY = touchY;
            dragRoot = popup;
            constrainDraggedMenuToWindow(host, scroll, popup);
        }
        scrollController.setPopup(menu);
        scrollController.scrollToMessage(scroll, popup);
        if (clone != null) scroll.post(() -> {
            if (token == generation && !closing) owner.updateVisiblePart(scroll, clone);
        });
        if (preview == null) {
            prepareWindow();
            if (nativeBlur) WindowBlurHelper.setWindowBlur(activity, true, false);
            return;
        }
        frame = new MessageMenuTransitionFrame(preview, popup, reactions, owner, scrollController, scroll,
                host.getChatListView(), () -> { host.contentView.invalidate(); host.invalidateGlassBlurSources(); },
                progress -> { if (nativeBlur) WindowBlurHelper.setWindowBlurProgress(activity, (float) progress); });
        frame.setVideo(video);
        frame.setBottomView(root.getBottomView());
        frame.setLayout(right, clone != null && clone.getAvatarImage() != null, host.getChatListViewPadding());
        transition = new MessageMenuTransitionAnimator(preview, frame, this::animationDuration, this::showSource);
        View measuredPreview = preview;
        preDraw = new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                measuredPreview.getViewTreeObserver().removeOnPreDrawListener(this);
                if (token != generation || closing || preview != measuredPreview) return true;
                preDraw = null;
                MessageMenuTrace.mark(menu, "ios-preview-preDraw");
                if (clone != null) owner.updateVisiblePart(scroll, clone);
                transition.open(source, location, press.isHeld(), () -> {
                    MessageMenuTrace.mark(menu, "ios-animation-start");
                    setLayers(true); prepareWindow();
                }, () -> {
                    MessageMenuTrace.mark(menu, "ios-animation-end");
                    showSource(false); setLayers(false);
                });
                return true;
            }
        };
        preview.getViewTreeObserver().addOnPreDrawListener(preDraw);
    }
    private static void addNotices(ChatActivity host, ChatScrimPopupContainerLayout root,
            MessageObject message, ActionBarPopupWindow.ActionBarPopupWindowLayout menu,
            Rect padding, LinearLayout stack, boolean right) {
        ArrayList<CharSequence> notices = new ArrayList<>();
        boolean restricted = host.isPeerNoForwards()
                || host.getMessagesController().isChatNoForwards(host.getCurrentChat()) || message.messageOwner.noforwards;
        if (restricted && message.messageOwner.action == null && message.isSent() && !message.isEditing()
                && host.getChatMode() != ChatActivity.MODE_SCHEDULED && host.getChatMode() != ChatActivity.MODE_SAVED
                && host.getDialogId() != UserObject.VERIFY) {
            CharSequence text;
            if (!host.isPeerNoForwards()) text = LocaleController.getString(R.string.ForwardsRestrictedInfoBot);
            else if (host.getDialogId() <= 0) {
                TLRPC.Chat current = host.getCurrentChat();
                text = LocaleController.getString(ChatObject.isChannel(current) && !current.megagroup
                        ? R.string.ForwardsRestrictedInfoChannel : R.string.ForwardsRestrictedInfoGroup);
            } else {
                TLRPC.UserFull full = host.getCurrentUserInfo();
                TLRPC.User user = host.getCurrentUser();
                if (full != null && user != null && full.noforwards_peer_enabled)
                    text = LocaleController.formatString(R.string.ForwardsRestrictedInfoUserBecauseUser, DialogObject.getShortName(user));
                else text = LocaleController.getString(full != null && user != null && full.noforwards_my_enabled
                        ? R.string.ForwardsRestrictedInfoUserBecauseYou : R.string.ForwardsRestrictedInfoUser);
            }
            notices.add(AndroidUtilities.replaceTags(text));
        }
        if (message.isSendError() && message.messageOwner.errorNewPriceStars > 0) {
            notices.add(TextUtils.concat(StarsIntroActivity.replaceStars(LocaleController.formatPluralString(
                    "PaidMessagesSendErrorState1", (int) message.messageOwner.errorAllowedPriceStars)), " ",
                    StarsIntroActivity.replaceStars(LocaleController.formatPluralString(
                    "PaidMessagesSendErrorState2", (int) message.messageOwner.errorNewPriceStars))));
        }
        if (notices.isEmpty()) return;
        menu.measure(0, 0);
        for (CharSequence notice : notices) {
            TextView text = new TextView(host.getContext());
            text.setTextSize(14);
            text.setTextColor(host.getThemedColor(Theme.key_actionBarDefaultSubmenuItem));
            text.setLinkTextColor(host.getThemedColor(Theme.key_actionBarDefaultSubmenuItem));
            text.setLineSpacing(AndroidUtilities.dp(2), 1);
            text.setText(notice);
            text.setMaxWidth(menu.getMeasuredWidth() - AndroidUtilities.dp(38));
            FrameLayout container = new FrameLayout(host.getContext());
            container.setBackground(new GlassPopupBackground(GlassPopupBackground.colors(host.getResourceProvider()),
                    new Rect(), AndroidUtilities.dp(22)));
            FrameLayout.LayoutParams textParams = new FrameLayout.LayoutParams(-1, -2);
            textParams.setMargins(AndroidUtilities.dp(16), AndroidUtilities.dp(10), AndroidUtilities.dp(16), AndroidUtilities.dp(10));
            container.addView(text, textParams);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(menu.getMeasuredWidth(), -2);
            params.gravity = right ? Gravity.RIGHT : Gravity.LEFT;
            params.leftMargin = right ? 0 : AndroidUtilities.dp(16) + padding.left;
            params.rightMargin = right ? AndroidUtilities.dp(16) + padding.right : 0;
            stack.addView(container, params);
            root.applyViewBottom(container);
        }
    }

    /** Direct port of jw5.m481 / OnPreDrawListenerC0035. */
    private static void constrainDraggedMenuToWindow(ChatActivity host, ScrollView scroll, View menu) {
        Activity window = host.getParentActivity();
        if (window == null) return;
        scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                if (menu.getHeight() != 0 && menu.getParent() instanceof View) {
                    int[] decorLocation = new int[2];
                    int[] parentLocation = new int[2];
                    View decor = window.getWindow().getDecorView();
                    decor.getLocationOnScreen(decorLocation);
                    ((View) menu.getParent()).getLocationOnScreen(parentLocation);
                    int bottomInset = Math.max(host.windowInsetsStateHolder.getInsets(
                            androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom,
                            AndroidUtilities.navigationBarHeight);
                    int overflow = (int) Math.ceil(parentLocation[1] + menu.getTop()
                            + menu.getHeight() - menu.getPaddingBottom()
                            - (decorLocation[1] + decor.getHeight() - bottomInset - AndroidUtilities.dp(12)));
                    if (overflow > 0) scroll.scrollBy(0, overflow);
                }
                return true;
            }
        });
    }

    private static LinearLayout.LayoutParams centered() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        return params;
    }
    private static void detach(View view) {
        if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).removeView(view);
    }
    private static int reactionWidth(ChatActivity chat, MessageObject message) {
        TLRPC.ChatFull full = chat.getMessagesController().getChatFull(-message.messageOwner.dialog_id);
        if (full != null && full.available_reactions instanceof TLRPC.TL_chatReactionsSome) {
            int count = ((TLRPC.TL_chatReactionsSome) full.available_reactions).reactions.size() + (full.paid_reactions_available ? 1 : 0);
            if (count > 7) return Math.min(count * AndroidUtilities.dp(30), AndroidUtilities.dp(300));
        }
        return -2;
    }
    private void prepareWindow() {
        if (chat == null) return;
        keyboardWasVisible = chat.isKeyboardVisible();
        AndroidUtilities.hideKeyboard(chat.getFragmentView());
        AndroidUtilities.cancelRunOnUIThread(keyboardGuard);
        keyboardStableFrames = 0;
        if (activity != null) {
            if (!keyboardWasVisible && chat.windowInsetsStateHolder.getHolderAnimatedImeBottomInset() <= AndroidUtilities.dp(1))
                WindowBlurHelper.hideStatusBar(activity.getWindow(), true);
            else {
                keyboardDeadline = System.currentTimeMillis() + animationDuration(MessageMenuSpring.duration(.42f, .82f) + 35L);
                AndroidUtilities.runOnUIThread(keyboardGuard, 16L);
            }
        }
    }
    private void setLayers(boolean enabled) {
        for (View view : new View[] {preview, popup, reactions}) {
            if (view != null) view.setLayerType(enabled && view.getHeight() < AndroidUtilities.displaySize.y * 2
                    ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE, null);
        }
    }
    private void showSource(boolean visible) { setSourceHidden(source, !visible); }
    private void setSourceHidden(View view, boolean hidden) {
        if (view == null) return;
        if (album != null && album.containsCell(view)) { album.setCellsHidden(hidden); return; }
        if (view instanceof ChatMessageCell) {
            ChatMessageCell cell = (ChatMessageCell) view;
            if (cell.getCurrentMessagesGroup() != null) {
                view.setAlpha(1);
                if (MessageMenuTransitionGeometry.isDocumentGroup(cell) || cell.getPhotoImage() == null)
                    view.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
                else {
                    view.setVisibility(View.VISIBLE);
                    cell.getPhotoImage().setVisible(!hidden, true);
                }
                return;
            }
        }
        view.setVisibility(hidden ? View.GONE : View.VISIBLE);
        view.setAlpha(1);
        if (hidden && press.contains(view)) press.reset();
    }
    public void hideMessageView(View view, ChatActivity host, ChatActivity.ChatActivityAdapter adapter, Activity window, boolean hidden) {
        hideMessageView(view, host, adapter, window, hidden, true);
    }
    public void hideMessageView(View view, ChatActivity host, ChatActivity.ChatActivityAdapter adapter, Activity window, boolean hidden, boolean animated) {
        if (view == null) return;
        if (chat == null) {
            if (!hidden) setSourceHidden(view, false);
            return;
        }
        if (hidden) {
            if (view != source) setSourceHidden(view, true);
            return;
        }
        if (closing) return;
        closing = true;
        if (selection != null) { selection.dispose(); selection = null; }
        clearDrag();
        if (source != null && source instanceof ChatMessageCell) {
            MessageObject message = ((ChatMessageCell) source).getMessageObject();
            View current = message == null ? null : host.findMessageCell(message.getId(), false);
            if (current != null && current != source && album == null) {
                setSourceHidden(source, false);
                source = current;
            }
        }
        if (!animated || (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled())
                || transition == null || preview == null || !preview.isAttachedToWindow()) {
            cleanup();
            return;
        }
        transition.close(() -> source != null && source.isAttachedToWindow() ? source : null,
                press::isHeld, video, 0, 0, () -> setLayers(true), this::cleanup);
    }
    private void cleanup() {
        ++generation;
        AndroidUtilities.cancelRunOnUIThread(keyboardGuard);
        if (transition != null) transition.cancel();
        if (preDraw != null && preview != null && preview.getViewTreeObserver().isAlive())
            preview.getViewTreeObserver().removeOnPreDrawListener(preDraw);
        preDraw = null;
        showSource(true);
        if (video != null) video.dispose();
        if (album != null) { album.setCellsHidden(false); album.restoreDelegates(); }
        if (selection != null) selection.dispose();
        press.reset();
        clearDrag();
        setLayers(false);
        WindowBlurHelper.setWindowBlur(activity, false, false);
        ChatActivity previousChat = chat;
        MessageObject caption = temporaryCaption;
        if (caption != null) {
            caption.caption = originalCaption;
            caption.messageOwner.message = originalText;
            caption.forceUpdate = true;
        }
        if (previousChat != null) {
            if (keyboardWasVisible && CherrygramMessagesConfig.INSTANCE.getRememberKeyboardState()
                    && previousChat.getChatActivityEnterView() != null)
                previousChat.getChatActivityEnterView().openKeyboard();
            previousChat.contentView.invalidate();
            previousChat.invalidateGlassBlurSources();
            if (caption != null && previousChat.chatAdapter != null)
                previousChat.chatAdapter.updateRowWithMessageObject(caption, true, false);
        }
        temporaryCaption = null; originalCaption = null; originalText = null;
        chat = null; activity = null; source = null; preview = null; reactions = null; popup = null;
        scroll = null; scrollController = null; album = null; owner = null; video = null;
        selection = null; frame = null; transition = null; closing = false; keyboardWasVisible = false;
        ArrayList<Runnable> pending = new ArrayList<>(afterClose);
        afterClose.clear();
        for (Runnable runnable : pending) AndroidUtilities.runOnUIThread(runnable);
    }
    public void drawCopyInChat(Canvas canvas, View ancestor) {
        if (chat == null || preview == null || source == null || !preview.isAttachedToWindow() || frame == null) return;
        View parent = source;
        while (parent != ancestor) {
            if (!(parent.getParent() instanceof View)) return;
            parent = (View) parent.getParent();
        }
        MessageMenuTransitionFrame.State state = frame.snapshot();
        float alpha = MessageMenuTransitionMath.clamp(state.copyAlpha)
                * (1 - MessageMenuTransitionMath.clamp((state.blur - 1f / 3) / (1f / 3)));
        if (alpha <= 0) return;
        int[] a = new int[2], b = new int[2];
        ancestor.getLocationOnScreen(a); preview.getLocationOnScreen(b);
        float sx = 1, sy = 1;
        for (View view = preview; view != null; view = view.getParent() instanceof View ? (View) view.getParent() : null) {
            sx *= view.getScaleX(); sy *= view.getScaleY();
        }
        int saved = canvas.save();
        boolean previousClipDisabled = owner != null && owner.isClippingDisabled();
        if (owner != null) owner.setClipState(owner.getClipPath(), true, owner.isAlbumClipped(),
                owner.getClipTop(), owner.getClipBottom(), owner.getRevealProgress());
        try {
            canvas.translate(b[0] - a[0], b[1] - a[1]); canvas.scale(sx, sy);
            if (frame.isClipActive() && !(preview instanceof ChatMessageCell)) canvas.clipRect(frame.getClipRect());
            if (alpha < 1) canvas.saveLayerAlpha(0, 0, preview.getWidth(), preview.getHeight(), (int) (alpha * 255));
            preview.draw(canvas);
        } finally {
            if (owner != null) owner.setClipState(owner.getClipPath(), previousClipDisabled, owner.isAlbumClipped(),
                    owner.getClipTop(), owner.getClipBottom(), owner.getRevealProgress());
            canvas.restoreToCount(saved);
        }
    }
    public boolean takeChatListCancel() {
        boolean result = cancelChatTouch; cancelChatTouch = false; return result;
    }
    public boolean onChatListTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            touchDown = true; touchX = event.getRawX(); touchY = event.getRawY(); clearDrag(); return false;
        }
        if (!tracking) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) touchDown = false;
            else if (action == MotionEvent.ACTION_MOVE) { touchX = event.getRawX(); touchY = event.getRawY(); }
            return false;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (!dragged && dragRoot != null && Math.hypot(event.getRawX() - startX, event.getRawY() - startY)
                    > ViewConfiguration.get(dragRoot.getContext()).getScaledTouchSlop()) dragged = true;
            if (dragged) updatePressed(event.getRawX(), event.getRawY());
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (action == MotionEvent.ACTION_UP && dragged) updatePressed(event.getRawX(), event.getRawY());
            View clicked = action == MotionEvent.ACTION_UP && dragged ? pressedItem : null;
            touchDown = false;
            clearDrag();
            if (clicked != null) clicked.performClick();
        }
        return true;
    }
    private void clearDrag() {
        if (pressedItem != null) pressedItem.setPressed(false);
        pressedItem = null; dragRoot = null; tracking = false; dragged = false;
    }
    private void updatePressed(float x, float y) {
        View item = dragRoot == null ? null : findClickable(dragRoot, x, y, 1, 1);
        if (item != pressedItem) {
            if (pressedItem != null) pressedItem.setPressed(false);
            pressedItem = item;
            if (item != null) { item.setPressed(true); item.performHapticFeedback(Build.VERSION.SDK_INT >= 27 ? 9 : 4); }
        }
        if (item != null) {
            item.getLocationOnScreen(location);
            item.drawableHotspotChanged(x - location[0], y - location[1]);
        }
    }
    private View findClickable(View view, float x, float y, float scaleX, float scaleY) {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() <= 0) return null;
        scaleX *= view.getScaleX(); scaleY *= view.getScaleY();
        int[] point = new int[2]; view.getLocationOnScreen(point);
        if (x < point[0] || y < point[1] || x >= point[0] + view.getWidth() * scaleX || y >= point[1] + view.getHeight() * scaleY) return null;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                View result = findClickable(group.getChildAt(i), x, y, scaleX, scaleY);
                if (result != null) return result;
            }
        }
        return view != dragRoot && view.isClickable() && view.isEnabled() && view.hasOnClickListeners()
                && !(view instanceof ActionBarPopupWindow.GapView) ? view : null;
    }
    public static class MaxHeightLinearLayout extends LinearLayout {
        private int maxWidth = Integer.MAX_VALUE, maxHeight = Integer.MAX_VALUE;
        public MaxHeightLinearLayout(Context context) { super(context); }
        public void setMaxWidth(int value) { maxWidth = value; requestLayout(); }
        public void setMaxHeight(int value) { maxHeight = value; requestLayout(); }
        @Override protected void onMeasure(int width, int height) {
            super.onMeasure(limit(width, maxWidth), limit(height, maxHeight));
        }
        private static int limit(int spec, int maximum) {
            if (maximum == Integer.MAX_VALUE) return spec;
            int mode = MeasureSpec.getMode(spec);
            return MeasureSpec.makeMeasureSpec(mode == MeasureSpec.UNSPECIFIED ? maximum : Math.min(MeasureSpec.getSize(spec), maximum),
                    mode == MeasureSpec.UNSPECIFIED ? MeasureSpec.AT_MOST : mode);
        }
    }
}
