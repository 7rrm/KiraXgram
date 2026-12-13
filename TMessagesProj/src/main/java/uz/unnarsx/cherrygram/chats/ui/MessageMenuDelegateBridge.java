/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from APK nw5$ᾀ. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.RectF;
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
    private final MessageObject message;
    private final ChatMessageCell previewCell;
    private final MessageMenuActionRouter<ChatMessageCell, ChatMessageCellDelegate> router;
    private ChatMessageCellDelegate originalDelegate;
    private TextSelectionHelper.ChatListTextSelectionHelper selectionHelper;

    MessageMenuDelegateBridge(ChatActivity chat, MessageObject message, ChatMessageCell previewCell,
                              Consumer<Runnable> runAfterMenuClosed) {
        this.message = message;
        this.previewCell = previewCell;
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
}
