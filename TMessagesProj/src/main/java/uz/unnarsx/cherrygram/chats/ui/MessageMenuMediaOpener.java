/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of nw5$ᾀ m4118/m4120. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.content.Intent;
import android.view.View;
import androidx.core.content.FileProvider;
import java.io.File;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EmojiPacksAlert;
import org.telegram.ui.Components.StickersAlert;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.ThemePreviewActivity;
import uz.unnarsx.cherrygram.core.configs.backup.BackupHelper;

/** Media interactions of the menu clone, separate from the real chat's cell delegate. */
final class MessageMenuMediaOpener {
    private final ChatActivity chat;
    private final MessageMenuPhotoProviders.MessageProvider provider;

    MessageMenuMediaOpener(ChatActivity chat, ChatMessageCell preview) {
        this.chat = chat;
        provider = new MessageMenuPhotoProviders.MessageProvider(preview);
    }

    void setLocator(MessageMenuAlbumView.CellLocator locator) { provider.setLocator(locator); }

    private void openViewer(ChatMessageCell cell, MessageObject message) {
        PhotoViewer viewer = PhotoViewer.getInstance();
        viewer.setParentActivity(chat, chat.getResourceProvider());
        MediaController media = MediaController.getInstance();
        MessageObject playing = media.getPlayingMessageObject();
        if (cell != null && playing != null && playing.isVideo()) {
            chat.getFileLoader().setLoadingVideoForPlayer(playing.getDocument(), false);
            media.cleanupPlayer(true, true, false, playing.equals(message));
        }
        if (chat.getChatMode() == ChatActivity.MODE_SCHEDULED && (message.isVideo() || message.type == 1)) {
            viewer.setParentChatActivity(chat);
            ArrayList<MessageObject> messages = new ArrayList<>();
            for (MessageObject current : chat.messages) {
                if (current.isVideo() || current.type == 1) messages.add(0, current);
            }
            viewer.openPhoto(messages, messages.indexOf(message), chat.getDialogId(), 0L, chat.getTopicId(), provider);
        } else {
            viewer.openPhoto(message, chat, message.type != 0 ? chat.getDialogId() : 0L,
                    message.type != 0 ? chat.getMergeDialogId() : 0L,
                    message.type != 0 ? chat.getTopicId() : 0L, provider);
        }
        media.resetGoingToShowMessageObject();
    }

    private File existingFile(MessageObject message) {
        return MessageMenuMediaFiles.existing(message.messageOwner.attachPath,
                () -> chat.getFileLoader().getPathToMessage(message.messageOwner));
    }

    void pressImage(ChatMessageCell cell) {
        MessageObject message = cell.getMessageObject();
        if (!message.isVideo() || DownloadController.getInstance(chat.getCurrentAccount())
                .canDownloadMedia(message.messageOwner) == 1) message.putInDownloadsStore = true;
        if ((message.isAnimatedEmoji() && (!message.isAnimatedAnimatedEmoji()
                || (chat.emojiAnimationsOverlay.supports(MessageObject.findAnimatedEmojiEmoticon(message.getDocument()))
                && chat.getCurrentUser() != null))) || message.isPremiumSticker()) {
            chat.restartSticker(cell);
            chat.emojiAnimationsOverlay.onTapItem(cell, chat, true);
            chat.getChatListView().cancelClickRunnables(false);
            return;
        }
        if (MessageObject.isAnimatedEmoji(message.getDocument()) && MessageObject.getInputStickerSet(message.getDocument()) != null) {
            ArrayList<TLRPC.InputStickerSet> sets = new ArrayList<>(1);
            sets.add(MessageObject.getInputStickerSet(message.getDocument()));
            EmojiPacksAlert alert = new EmojiPacksAlert(chat, chat.getParentActivity(), chat.getResourceProvider(), sets);
            alert.setCalcMandatoryInsets(chat.isKeyboardVisible());
            chat.showDialog(alert);
            return;
        }
        if (message.getInputStickerSet() != null) {
            StickersAlert alert = new StickersAlert(chat.getParentActivity(), chat, message.getInputStickerSet(), null,
                    chat.bottomChannelButtonsLayout.getVisibility() != View.VISIBLE
                            && (chat.getCurrentChat() == null || ChatObject.canSendStickers(chat.getCurrentChat()))
                            ? chat.getChatActivityEnterView() : null,
                    chat.getResourceProvider(), false);
            alert.setCalcMandatoryInsets(chat.isKeyboardVisible());
            chat.showDialog(alert);
            return;
        }
        if (message.type == 13 || message.type == 15) {
            int width = 0, height = 0;
            for (TLRPC.DocumentAttribute attribute : message.getDocument().attributes) {
                if (attribute instanceof TLRPC.TL_documentAttributeImageSize) {
                    width = attribute.w;
                    height = attribute.h;
                    break;
                }
            }
            if (width > 512 || height > 512) openViewer(cell, message);
            return;
        }
        if (message.isVideo() || message.type == 1 || (message.type == 0 && !message.isWebpageDocument()) || message.isGif()) {
            if (message.getDuration() > 0.0 && message.getVideoStartsTimestamp() > 0 && !message.openedInViewer)
                message.forceSeekTo = (float) (message.getVideoStartsTimestamp() / message.getDuration());
            openViewer(cell, message);
            return;
        }
        if (message.type == 3) {
            try {
                File file = MessageMenuMediaFiles.forExternalVideo(message.messageOwner.attachPath,
                        () -> chat.getFileLoader().getPathToMessage(message.messageOwner));
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.setDataAndType(FileProvider.getUriForFile(chat.getParentActivity(),
                        ApplicationLoader.getApplicationId() + ".provider", file), "video/mp4");
                chat.getParentActivity().startActivityForResult(intent, 500);
            } catch (Exception error) {
                FileLog.e(error);
                chat.alertUserOpenError(message);
            }
            return;
        }
        if (message.type == 9 || message.type == 0) {
            if (message.getDocumentName().toLowerCase().endsWith("attheme")) {
                Theme.ThemeInfo info = Theme.applyThemeFile(existingFile(message), message.getDocumentName(), null, true);
                if (info != null) {
                    if (chat.scrimPopupWindow != null) chat.closeMenu();
                    chat.presentFragment(new ThemePreviewActivity(info));
                    return;
                }
                chat.scrollToPositionOnRecreate = -1;
            } else if (message.getDocumentName().toLowerCase().endsWith(".cherry")) {
                File file = existingFile(message);
                if (file != null) {
                    BackupHelper.INSTANCE.importSettings(file, chat.getContext());
                    return;
                }
            }
            if (message.canPreviewDocument()) {
                openViewer(cell, message);
                return;
            }
            try {
                AndroidUtilities.openForView(message, chat.getParentActivity(), chat.getResourceProvider(), false);
            } catch (Exception error) {
                FileLog.e(error);
                chat.alertUserOpenError(message);
            }
        }
    }
}
