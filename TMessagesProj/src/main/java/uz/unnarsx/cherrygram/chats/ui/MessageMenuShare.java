/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of nw5$ᾀ.m4128 / C0354. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.text.TextUtils;
import android.view.View;
import androidx.collection.LongSparseArray;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ShareDialogCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ShareAlert;
import org.telegram.ui.Components.UndoView;
import org.telegram.ui.Stories.recorder.StoryEntry;
import org.telegram.ui.Stories.recorder.StoryRecorder;

/** Share sheet of the menu clone. Uses the selected message, including its whole album. */
final class MessageMenuShare {
    private MessageMenuShare() {}

    private static ArrayList<MessageObject> messages(ChatActivity chat, MessageObject message, boolean copy) {
        MessageObject.GroupedMessages group = message.getGroupId() != 0
                ? chat.groupedMessagesMap.get(message.getGroupId()) : null;
        if (group != null) return copy ? new ArrayList<>(group.messages) : group.messages;
        ArrayList<MessageObject> result = new ArrayList<>();
        result.add(message);
        return result;
    }

    static void open(ChatActivity chat, MessageObject message) {
        boolean includeStory = chat.getMessagesController().storiesEnabled() && StoryEntry.canRepostMessage(message);
        chat.showDialog(new ShareAlert(chat.getContext(), chat, messages(chat, message, false), null, null,
                ChatObject.isChannel(chat.getCurrentChat()), null, null, false, false, includeStory,
                null, chat.getResourceProvider()) {
            { includeStoryFromMessage = includeStory; }

            @Override public void dismissInternal() {
                AndroidUtilities.requestAdjustResize(chat.getParentActivity(), chat.getClassGuid());
                super.dismissInternal();
                if (chat.getChatActivityEnterView().getVisibility() == View.VISIBLE)
                    chat.getFragmentView().requestLayout();
            }

            @Override protected void onShareStory(View cell) {
                StoryRecorder.SourceView source = cell instanceof ShareDialogCell
                        ? StoryRecorder.SourceView.fromShareCell((ShareDialogCell) cell) : null;
                StoryRecorder editor = StoryRecorder.getInstance(chat.getParentActivity(), currentAccount);
                editor.setOnPrepareCloseListener((time, close, sent, dialogId) -> {
                    if (sent) {
                        AndroidUtilities.runOnUIThread(() -> {
                            TLRPC.Chat destination = dialogId < 0 ? chat.getMessagesController().getChat(-dialogId) : null;
                            String title = destination == null ? "" : destination.title;
                            BulletinFactory.of(chat).createSimpleBulletin(R.raw.contact_check,
                                    AndroidUtilities.replaceTags(TextUtils.isEmpty(title)
                                            ? LocaleController.getString(R.string.RepostedToProfile)
                                            : LocaleController.formatString(R.string.RepostedToChannelProfile, title))).show();
                        });
                        dismiss();
                        editor.replaceSourceView(null);
                    } else {
                        StoryRecorder.SourceView returning = cell instanceof ShareDialogCell && cell.isAttachedToWindow()
                                ? StoryRecorder.SourceView.fromShareCell((ShareDialogCell) cell) : null;
                        editor.replaceSourceView(returning);
                    }
                    AndroidUtilities.runOnUIThread(close);
                });
                editor.openRepost(source, StoryEntry.repostMessage(messages(chat, message, true)));
            }

            @Override protected void onSend(LongSparseArray<TLRPC.Dialog> dialogs, int count,
                    TLRPC.TL_forumTopic topic, boolean showToast) {
                chat.createUndoView();
                UndoView undo = chat.getUndoView();
                if (undo == null || !showToast) return;
                if (chat.scrimPopupWindow != null) chat.closeMenu();
                if (dialogs.size() == 1) {
                    long id = dialogs.valueAt(0).id;
                    if (id == chat.getUserConfig().getClientUserId()
                            && BulletinFactory.of(chat).showForwardedBulletinWithTag(id, count)) return;
                    undo.showWithAction(id, UndoView.ACTION_FWD_MESSAGES, count, topic, null, null);
                } else {
                    undo.showWithAction(0L, UndoView.ACTION_FWD_MESSAGES, count, dialogs.size(), null, null);
                }
            }
        });
        AndroidUtilities.setAdjustResizeToNothing(chat.getParentActivity(), chat.getClassGuid());
        chat.getFragmentView().requestLayout();
    }
}
