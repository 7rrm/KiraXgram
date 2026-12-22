package uz.unnarsx.cherrygram.selfsave;

import android.content.Context;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import uz.unnarsx.cherrygram.core.CherrygramLogger;

import java.io.File;
import java.util.ArrayList;

/**
 * Orchestration for the self-save flows.
 *
 * Safety invariants:
 *  - Media is never burned before it is confirmed saved to its final destination.
 *  - The temp file produced by SelfSaveMedia is owned by the caller and is NOT
 *    deleted while an upload/send may still use it.
 *  - A burn is only ever triggered by an explicit user confirmation that matches
 *    the account, the target chat and this exact message.
 */
public final class SelfSaveService {
  public static final String TAG = "SelfSave";

  private SelfSaveService() {}

  public static void deleteTempFile(File tempFile) {
    if (tempFile == null) return;
    try {
      if (tempFile.exists() && !tempFile.delete()) tempFile.deleteOnExit();
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }

  /**
   * Explicit burn via the app's own pipeline.
   * Mirrors ChatActivity.sendSecretMediaDelete / sendSecretMessageRead:
   * view-once (ttl == 0x7FFFFFFF) uses the dedicated delete-show-once task;
   * timer-expired media uses markMessageAsRead2 with delete=true.
   */
  public static void burnNow(ChatActivity chatActivity, MessageObject message) {
    if (chatActivity == null || message == null || message.messageOwner == null) return;
    int account = message.currentAccount;
    long dialogId = message.getDialogId();
    int mid = message.getId();
    try {
      MessagesController controller = MessagesController.getInstance(account);
      int ttl = message.messageOwner.ttl;
      if (ttl == 0x7FFFFFFF) {
        // View-once: dedicated show-once delete pipeline.
        long taskId = controller.createDeleteShowOnceTask(dialogId, mid);
        message.forceExpired = true;
        if (message.isOutOwner() || !message.isRoundOnce() && !message.isVoiceOnce()) {
          ArrayList<MessageObject> msgs = new ArrayList<>();
          msgs.add(message);
          chatActivity.updateMessages(msgs, true);
        }
        controller.doDeleteShowOnceTask(taskId, dialogId, mid);
      } else {
        // Timer-expired: mark read with delete (same as the app after the viewer closes).
        int readTtl = ttl == 0x7FFFFFFF ? 0 : ttl;
        controller.markMessageAsRead2(dialogId, mid, null, readTtl, 0, true);
      }
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }

  /**
   * Device-save-then-burn. Photos/videos → gallery (0=pictures/1=movies);
   * voice/round → Downloads (2). The burn fires ONLY after the copy into the
   * final destination is confirmed (MediaController.saveFile onSaved callback).
   *
   * @param onFailure called when the save could not be confirmed (no burn)
   */
  public static void saveDeviceThenBurn(ChatActivity chatActivity, MessageObject message, int type,
                                        Runnable onFailure) {
    if (chatActivity == null || message == null) return;
    final int account = message.currentAccount;
    final Context ctx = chatActivity.getParentActivity() != null
        ? chatActivity.getParentActivity()
        : chatActivity.getContext();
    if (ctx == null) return;

    final File tempFile = SelfSaveMedia.resolveDecryptedTempFile(ctx, account, message);
    if (tempFile == null) {
      showError(chatActivity, "Saved-file preparation failed. Nothing was burned.");
      if (onFailure != null) onFailure.run();
      return;
    }

    final boolean photoOrVideo = (type == SelfSaveConfig.TYPE_PHOTO || type == SelfSaveConfig.TYPE_VIDEO);
    final int mediaType = photoOrVideo ? (type == SelfSaveConfig.TYPE_VIDEO ? 1 : 0) : 2;
    final String mime = type == SelfSaveConfig.TYPE_VOICE ? "audio/mpeg" : (type == SelfSaveConfig.TYPE_ROUND || type == SelfSaveConfig.TYPE_VIDEO ? "video/mp4" : null);
    final String finalName = tempFile.getName();

    try {
      MediaController.saveFile(
          tempFile.getAbsolutePath(),
          ctx,
          mediaType,
          finalName,
          mime,
          uri -> {
            // Save confirmed: burn now, and only after the final destination is published.
            burnNow(chatActivity, message);
            deleteTempFile(tempFile);
            showSuccess(chatActivity, "Media saved and burned.");
          });
    } catch (Exception e) {
      CherrygramLogger.e(e);
      showError(chatActivity, "Save failed. Media was NOT burned.");
      deleteTempFile(tempFile);
      if (onFailure != null) onFailure.run();
    }
  }

  /** Burn-only flow (explicit). Confirmation is shown by the caller. */
  public static void burnOnly(ChatActivity chatActivity, MessageObject message, Runnable onDone) {
    if (chatActivity == null || message == null) return;
    burnNow(chatActivity, message);
    if (onDone != null) onDone.run();
  }

  public static File resolveTempFile(Context context, int account, MessageObject message) {
    return SelfSaveMedia.resolveDecryptedTempFile(context, account, message);
  }

  private static void showError(ChatActivity activity, String text) {
    if (activity == null) return;
    try {
      BulletinFactory.of(activity).createErrorBulletin(text).show();
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }

  private static void showSuccess(ChatActivity activity, String text) {
    if (activity == null) return;
    try {
      BulletinFactory.of(activity).createSimpleBulletin(org.telegram.messenger.R.raw.fire_on, text).show();
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }
}
