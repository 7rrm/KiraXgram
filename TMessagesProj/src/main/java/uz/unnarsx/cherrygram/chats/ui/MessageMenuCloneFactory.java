/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of nw5.m4047. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.view.View;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ChatMessageCell;

/** Actual clone assembly; the concrete owner must provide its complete delegate factory. */
final class MessageMenuCloneFactory {
    interface DelegateFactory {
        MessageMenuDelegateBridge create(ChatActivity chat, MessageObject message, ChatMessageCell preview);
    }
    private MessageMenuCloneFactory() {}

    static MessageMenuCloneCell create(MessageMenuCloneCell.Host owner, DelegateFactory delegates,
            ChatActivity chat, MessageObject message, View source, boolean nonCellIsChat,
            boolean retainDocumentGroup) {
        MessageMenuCloneCell preview = new MessageMenuCloneCell(owner, chat.getContext(),
                chat.getCurrentAccount(), false, chat.sharedResources, chat.getResourceProvider(), chat);
        ChatMessageCell original = source instanceof ChatMessageCell ? (ChatMessageCell) source : null;
        if (original != null) {
            original.copyVisiblePartTo(preview);
            original.copyParamsTo(preview);
            preview.copySpoilerEffect2AttachIndexFrom(original);
            if (MediaController.getInstance().isPlayingMessage(original.getMessageObject()))
                preview.startProgressUpdater();
        }
        MessageMenuDelegateBridge delegate = delegates.create(chat, message, preview);
        if (original != null) delegate.setOriginalDelegate(original.getDelegate());
        preview.setDelegate(delegate);
        preview.setAvatar(message);
        preview.isChat = original != null ? original.isChat : nonCellIsChat;
        preview.setFullyDraw(true);
        preview.freezeCell(false);
        preview.setWillNotDraw(false);
        MessageObject.GroupedMessages group = original != null && retainDocumentGroup
                ? original.getCurrentMessagesGroup() : null;
        if (group != null) {
            preview.setMessageObject(message, group, original.isPinnedBottom(), original.isPinnedTop(), original.isFirstInChat());
        } else {
            preview.setMessageObject(message, null, false, false, false);
            preview.setCurrentMessagesGroup(null);
            preview.setCurrentPosition(null);
        }
        return preview;
    }
}
