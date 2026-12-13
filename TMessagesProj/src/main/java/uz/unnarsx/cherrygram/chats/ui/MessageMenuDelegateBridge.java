/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from APK nw5$ᾀ. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.RectF;
import android.text.style.CharacterStyle;
import android.view.View;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.messenger.utils.tlutils.TLKeyboardHelper;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.tgnet.tl.TL_iv;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.Reactions.ReactionsLayoutInBubble;
import org.telegram.ui.Components.Premium.PremiumFeatureBottomSheet;
import org.telegram.ui.PremiumPreviewFragment;
import java.util.ArrayList;
import java.util.function.Consumer;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.BaseCell;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.ChatMessageCell.ChatMessageCellDelegate;
import org.telegram.ui.Cells.TextSelectionHelper;

/** Recovered dismissal/re-resolution and unambiguous forwarding portion of nw5's delegate.
 * Abstract deliberately: media viewers, playback, todo/premium and remaining callbacks
 * still require the recovered concrete owner. This is NOT a complete delegate replacement.
 */
abstract class MessageMenuDelegateBridge implements ChatMessageCellDelegate {
    private final ChatActivity chat;
    private final MessageMenuMediaOpener mediaOpener;
    private final MessageObject message;
    private MessageMenuVideoHandoff videoHandoff;
    private final ChatMessageCell previewCell;
    private final MessageMenuActionRouter<ChatMessageCell, ChatMessageCellDelegate> router;
    private ChatMessageCellDelegate originalDelegate;
    private TextSelectionHelper.ChatListTextSelectionHelper selectionHelper;

    MessageMenuDelegateBridge(ChatActivity chat, MessageObject message, ChatMessageCell previewCell,
                              Consumer<Runnable> runAfterMenuClosed) {
        this.chat = chat;
        this.message = message;
        this.previewCell = previewCell;
        mediaOpener = new MessageMenuMediaOpener(chat, previewCell);
        router = new MessageMenuActionRouter<>(
                new MessageMenuActionRouter.Host<ChatMessageCell, ChatMessageCellDelegate>() {
                    @Override public boolean isMenuShowing() { return chat.scrimPopupWindow != null; }
                    @Override public void runAfterMenuClosed(Runnable action) { runAfterMenuClosed.accept(action); }
                    @Override public void closeMenu() { chat.closeMenu(); }
                    @Override public ChatMessageCell findCell(int id) {
                        BaseCell current = chat.findMessageCell(id, false);
                        return current instanceof ChatMessageCell ? (ChatMessageCell) current : null;
                    }
                    @Override public ChatMessageCellDelegate getDelegate(ChatMessageCell current) {
                        return current.getDelegate();
                    }
                }, this);
    }

    final void setOriginalDelegate(ChatMessageCellDelegate delegate) {
        originalDelegate = delegate == this ? null : delegate;
    }

    final void setSelectionHelper(TextSelectionHelper.ChatListTextSelectionHelper helper) {
        selectionHelper = helper;
    }

    private void dispatch(ChatMessageCell cell,
                          MessageMenuActionRouter.Action<ChatMessageCell, ChatMessageCellDelegate> action) {
        MessageObject current = cell != null ? cell.getMessageObject() : null;
        router.dispatch((current != null ? current : message).getId(), action);
    }

    @Override public TextSelectionHelper.ChatListTextSelectionHelper getTextSelectionHelper() {
        return selectionHelper;
    }

    @Override public boolean isAdmin(long id) {
        return originalDelegate != null && originalDelegate.isAdmin(id);
    }

    @Override public boolean isOwner(long id) {
        return originalDelegate != null && originalDelegate.isOwner(id);
    }

    @Override public boolean canPerformActions() {
        return message.needDrawShareButton() || message.isMusic() || message.isVoice()
                || message.isRoundVideo() || message.isPhoto() || message.isVideo()
                || message.type == MessageObject.TYPE_ARTICLE;
    }

    @Override public String getAdminRank(long id) {
        return originalDelegate != null ? originalDelegate.getAdminRank(id) : null;
    }

    @Override public void didToggleRichMessageCheckbox(ChatMessageCell cell, boolean checked, Runnable revert) {
        if (originalDelegate != null) originalDelegate.didToggleRichMessageCheckbox(cell, checked, revert);
        else if (revert != null) revert.run();
    }

    @Override public void didPressChannelAvatar(ChatMessageCell cell, TLRPC.Chat chat, int postId,
                                                float x, float y, boolean asForward) {
        dispatch(cell, (live, delegate) -> delegate.didPressChannelAvatar(live, chat, postId, x, y, asForward));
    }

    @Override public void didPressUserAvatar(ChatMessageCell cell, TLRPC.User user,
                                             float x, float y, boolean asForward) {
        dispatch(cell, (live, delegate) -> delegate.didPressUserAvatar(live, user, x, y, asForward));
    }

    @Override public void didPressUserStatus(ChatMessageCell cell, TLRPC.User user,
                                             TLRPC.Document document, String giftSlug) {
        dispatch(cell, (live, delegate) -> delegate.didPressUserStatus(live, user, document, giftSlug));
    }

    @Override public void didPressReplyMessage(ChatMessageCell cell, int id, float x, float y, boolean longPress) {
        dispatch(cell, (live, delegate) -> delegate.didPressReplyMessage(live, id, x, y, longPress));
    }

    @Override public void didPressCodeCopy(ChatMessageCell cell, MessageObject.TextLayoutBlock block) {
        dispatch(cell, (live, delegate) -> delegate.didPressCodeCopy(live, block));
    }

    @Override public void didPressChannelRecommendation(ChatMessageCell cell, TLObject peer, boolean longPress) {
        dispatch(cell, (live, delegate) -> delegate.didPressChannelRecommendation(live, peer, longPress));
    }

    @Override public void didPressRichDocumentOptions(ChatMessageCell cell, TLRPC.Document document, RectF bounds) {
        dispatch(cell, (live, delegate) -> delegate.didPressRichDocumentOptions(live, document, bounds));
    }

    @Override public void didPressViaBot(ChatMessageCell cell, String username) {
        dispatch(cell, (live, delegate) -> delegate.didPressViaBot(live, username));
    }

    @Override public void didPressViaBotNotInline(ChatMessageCell cell, long botId) {
        dispatch(cell, (live, delegate) -> delegate.didPressViaBotNotInline(live, botId));
    }

    @Override public void needOpenWebView(MessageObject message, String url, String title, String description,
                                          String originalUrl, int width, int height) {
        dispatch(previewCell, (live, delegate) -> delegate.needOpenWebView(message, url, title, description,
                originalUrl, width, height));
    }

    @Override public void didPressRichCodeCopy(ChatMessageCell cell, String code, String language) {
        dispatch(cell, (live, delegate) -> delegate.didPressRichCodeCopy(live, code, language));
    }

    @Override public void didPressFactCheckWhat(ChatMessageCell cell, int x, int y) {
        dispatch(cell, (live, delegate) -> delegate.didPressFactCheckWhat(live, x, y));
    }

    @Override public void didPressWebPage(ChatMessageCell cell, TLRPC.WebPage webPage, String url, boolean safe) {
        dispatch(cell, (live, delegate) -> delegate.didPressWebPage(live, webPage, url, safe));
    }

    @Override public void didPressVoteButtons(ChatMessageCell cell, ArrayList<TLRPC.PollAnswer> buttons,
                                              int showCount, int x, int y) {
        dispatch(cell, (live, delegate) -> delegate.didPressVoteButtons(live, buttons, showCount, x, y));
    }

    @Override public void didPressHiddenForward(ChatMessageCell cell) {
        dispatch(cell, (live, delegate) -> delegate.didPressHiddenForward(live));
    }

    @Override public void didPressBoostCounter(ChatMessageCell cell) {
        dispatch(cell, (live, delegate) -> delegate.didPressBoostCounter(live));
    }

    @Override public void didPressTime(ChatMessageCell cell) {
        dispatch(cell, (live, delegate) -> delegate.didPressTime(live));
    }

    @Override public void didPressCommentButton(ChatMessageCell cell) {
        dispatch(cell, (live, delegate) -> delegate.didPressCommentButton(live));
    }

    @Override public void didPressAdmin(ChatMessageCell cell) {
        dispatch(cell, (live, delegate) -> delegate.didPressAdmin(live));
    }

    @Override public void didLongPressReply(ChatMessageCell cell) {
        dispatch(cell, (live, delegate) -> delegate.didLongPressReply(live));
    }

    @Override public void didPressSummarize(ChatMessageCell cell, boolean byReply) {
        dispatch(cell, (live, delegate) -> delegate.didPressSummarize(live, byReply));
    }

    final void setVideoHandoff(MessageMenuVideoHandoff handoff) {
        videoHandoff = handoff;
    }

    /** Implemented by the real nw5 owner; no empty refresh fallback is provided. */
    protected abstract void refreshCell(ChatMessageCell cell, boolean notifyChatAdapter);

    private void scheduleRefresh(ChatMessageCell cell) {
        if (cell != null) AndroidUtilities.runOnUIThread(() -> refreshCell(cell, true));
    }

    @Override public void forceUpdate(ChatMessageCell cell, boolean anchorScroll) {
        scheduleRefresh(cell);
    }

    @Override public void forceUpdateNoAnimation(ChatMessageCell cell, boolean anchorScroll) {
        scheduleRefresh(cell);
    }

    @Override public boolean needPlayMessage(ChatMessageCell cell, MessageObject selected, boolean muted) {
        MediaController media = MediaController.getInstance();
        if (selected.isVoice()) {
            boolean played = media.playMessage(selected, muted);
            media.setVoiceMessagesPlaylist(null, false);
            if (played) cell.startProgressUpdater();
            return played;
        }
        if (selected.isRoundVideo()) {
            if (videoHandoff != null && videoHandoff.getCell() == cell && videoHandoff.isPlaying(selected)) {
                return media.playMessage(selected);
            }
            dispatch(cell, (live, delegate) -> delegate.needPlayMessage(live, live.getMessageObject(), muted));
            return false;
        }
        if (!selected.isMusic()) return false;
        cell.startProgressUpdater();
        boolean played = media.setPlaylist(chat.chatAdapter.getMessages(), selected, chat.getMergeDialogId(),
                !chat.chatAdapter.isFiltered, null);
        if (played) cell.startProgressUpdater();
        return played;
    }

    @Override public void didPressUrl(ChatMessageCell cell, CharacterStyle url, boolean longPress) {
        if (chat.scrimPopupWindow != null) chat.closeMenu();
        chat.didPressMessageUrl(url, longPress, cell.getMessageObject(), cell);
    }

    @Override public void didPressBotButton(ChatMessageCell cell, TL_keyboard.KeyboardButtonProto button) {
        if (chat.isInPreviewMode() || chat.isQuickRepliesOrWelcomeMessagesMode()) return;
        TL_keyboard.TL_inlineButtonTypeUrl url = TLKeyboardHelper.getType(button, TL_keyboard.TL_inlineButtonTypeUrl.class);
        if (chat.getParentActivity() == null) return;
        if (chat.bottomChannelButtonsLayout.getVisibility() == View.VISIBLE && url == null
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeSwitchInline.class)
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeCallback.class)
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeGame.class)
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeBuy.class)
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeUrlAuth.class)
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeUserProfile.class)
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_buttonTypeRequestPeer.class)
                && !TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeCopy.class)) return;
        chat.getChatActivityEnterView().didPressedBotButton(button, cell.getMessageObject(), cell.getMessageObject(),
                chat.makeProgressForBotButton(cell, url != null ? url.url : null));
    }

    @Override public boolean didPressToDoButton(ChatMessageCell cell, TLRPC.TodoItem task, boolean enable) {
        if (chat.scrimPopupWindow != null) chat.closeMenu();
        MessageObject selected = cell.getMessageObject();
        MessageMenuTodoPolicy.Decision decision = MessageMenuTodoPolicy.evaluate(
                selected.isForwarded(), selected::canCompleteTodo, () -> chat.getUserConfig().isPremium());
        if (decision == MessageMenuTodoPolicy.Decision.FORWARDED
                || decision == MessageMenuTodoPolicy.Decision.NOT_ALLOWED) {
            long fromId = DialogObject.getPeerDialogId(selected.getFromPeer());
            int label = decision == MessageMenuTodoPolicy.Decision.FORWARDED
                    ? R.string.TodoCompleteForbiddenForward : R.string.TodoCompleteForbidden;
            BulletinFactory.of(chat).createSimpleBulletin(R.raw.passcode_lock_close,
                    AndroidUtilities.replaceTags(LocaleController.formatString(label,
                            DialogObject.getName(chat.getCurrentAccount(), fromId)))).show(true);
            return false;
        }
        if (decision == MessageMenuTodoPolicy.Decision.PREMIUM_REQUIRED) {
            BulletinFactory.of(chat).createSimpleBulletin(R.raw.star_premium_2,
                    AndroidUtilities.premiumText(LocaleController.getString(R.string.TodoPremiumRequired),
                            () -> chat.showDialog(new PremiumFeatureBottomSheet(chat,
                                    PremiumPreviewFragment.PREMIUM_FEATURE_TODO, false)))).show(true);
            return false;
        }
        long sendAs = ChatObject.getSendAsPeerId(chat.getCurrentChat(), chat.getCurrentChatInfo(), true);
        chat.getSendMessagesHelper().toggleTodo(sendAs, selected, task, enable, null);
        return true;
    }

    @Override public void didPressReaction(ChatMessageCell cell, TLRPC.ReactionCount reaction,
                                           boolean longPress, float x, float y) {
        if (longPress) {
            dispatch(cell, (live, delegate) -> delegate.didPressReaction(live, reaction, true, x, y));
        } else {
            chat.selectReaction(cell, cell.getPrimaryMessageObject(), null, null, x, y,
                    ReactionsLayoutInBubble.VisibleReaction.fromTL(reaction.reaction), false, false, false, false);
        }
    }

    @Override public boolean openArticlePhoto(ChatMessageCell cell, TL_iv.PageBlock block) {
        if (cell == null || block == null || chat.getParentActivity() == null) return false;
        MessageObject current = cell.getMessageObject();
        if (current == null || current.messageOwner == null || current.richLayout == null
                || current.messageOwner.rich_message == null) return false;
        ArrayList<TL_iv.PageBlock> blocks = new ArrayList<>();
        current.richLayout.collectMediaBlocks(blocks);
        int index = blocks.indexOf(block);
        if (index < 0) return false;
        PhotoViewer viewer = PhotoViewer.getInstance();
        viewer.setParentActivity(chat.getParentActivity(), chat.getResourceProvider());
        return viewer.openPhoto(index, new MessageMenuArticleAdapter(current.messageOwner.rich_message, blocks),
                new MessageMenuPhotoProviders.ArticleProvider(previewCell, blocks));
    }

    final void setCellLocator(MessageMenuAlbumView.CellLocator locator) {
        mediaOpener.setLocator(locator);
    }

    @Override public void didPressImage(ChatMessageCell cell, float x, float y, boolean fullPreview) {
        // The APK menu clone has its own media path, not ChatActivity's full-preview URL branch.
        mediaOpener.pressImage(cell);
    }

    @Override public boolean canToggleRichMessageCheckbox(ChatMessageCell cell) {
        return originalDelegate != null && originalDelegate.canToggleRichMessageCheckbox(cell);
    }

    @Override public boolean canSaveRichDocument(ChatMessageCell cell) {
        return originalDelegate != null && originalDelegate.canSaveRichDocument(cell);
    }

    @Override public boolean canPerformReply() {
        // APK m4126 is false; the retained default delegates to canPerformActions(),
        // which would incorrectly enable compact reply gestures inside the clone.
        return false;
    }

    @Override public void didPressSideButton(ChatMessageCell cell) {
        MessageMenuShare.open(chat, message);
    }

    @Override public void didTogglePollPreview(ChatMessageCell cell) {
        scheduleRefresh(cell);
    }
}
