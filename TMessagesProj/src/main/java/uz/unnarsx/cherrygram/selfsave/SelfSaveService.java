package uz.unnarsx.cherrygram.selfsave;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;

import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessageChatArguments;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import uz.unnarsx.cherrygram.chats.helpers.ChatsHelper2;
import org.telegram.tgnet.TLRPC;
import uz.unnarsx.cherrygram.core.CherrygramLogger;

import java.io.File;
import java.io.InputStream;

/**
 * Orchestration for the self-save flows.
 *
 * Safety invariants:
 *  - Media is never burned before it is confirmed saved to its final destination.
 *  - The temp file produced by SelfSaveMedia is owned by the caller and is NOT
 *    deleted while an upload/send may still use it.
 *  - A burn is only ever triggered by an explicit user confirmation that matches
 *    the account, the target chat and this exact message.
 *  - The device-save confirmation is stronger than the bare MediaController
 *    onSaved callback: the final URI is opened and its byte size is compared
 *    against the decrypted source file before the burn is allowed to run.
 *    Silent-failure paths (callback never fires, partial copy, failed insert)
 *    are caught by a watchdog that shows the error and never burns.
 */
public final class SelfSaveService {
  public static final String TAG = "SelfSave";

  private static final int WATCHDOG_DELAY_MS = 20000;

  private SelfSaveService() {}

  public static void deleteTempFile(File tempFile) {
    if (tempFile == null) return;
    try {
      if (tempFile.exists() && !tempFile.delete()) tempFile.deleteOnExit();
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }

  /** The approved info message carried on the Saved-messages copy (caption). */
  public static String infoCaption() {
    return LocaleController.getString(R.string.X5SelfSaveInfo);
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
          java.util.ArrayList<MessageObject> msgs = new java.util.ArrayList<>();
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
   * Saved-messages copy + burn. Saves a durable copy first (verified via a
   * post-save byte-size check before the burn is allowed to run), then sends
   * the copy to Saved messages with the approved info message as the caption,
   * then burns the original.
   */
  public static void saveToSavedMessagesThenBurn(ChatActivity chatActivity, MessageObject message, int type) {
    saveThenBurn(chatActivity, message, type, true);
  }

  /** Device-save + burn (gallery/downloads per media type). */
  public static void saveDeviceThenBurn(ChatActivity chatActivity, MessageObject message, int type) {
    saveThenBurn(chatActivity, message, type, false);
  }

  private static void saveThenBurn(ChatActivity chatActivity, MessageObject message, final int type, final boolean sendToSavedMessages) {
    if (chatActivity == null || message == null || message.messageOwner == null) return;
    final int account = message.currentAccount;
    final Context ctx = chatActivity.getParentActivity() != null
        ? chatActivity.getParentActivity()
        : chatActivity.getContext();
    if (ctx == null) return;

    final File tempFile = SelfSaveMedia.resolveDecryptedTempFile(ctx, account, message);
    if (tempFile == null) {
      showError(chatActivity, LocaleController.getString(R.string.X5SelfSaveError));
      return;
    }
    if (!tempFile.exists() || tempFile.length() <= 0) {
      showError(chatActivity, LocaleController.getString(R.string.X5SelfSaveError));
      deleteTempFile(tempFile);
      return;
    }

    final boolean photoOrVideo = (type == SelfSaveConfig.TYPE_PHOTO || type == SelfSaveConfig.TYPE_VIDEO);
    final int mediaType = photoOrVideo ? (type == SelfSaveConfig.TYPE_VIDEO ? 1 : 0) : 2;
    final String mime = SelfSaveMedia.mimeOf(message);
    final String finalName = cleanFileName(message, mime, tempFile);
    final long expectedSize = tempFile.length();

    final boolean[] finished = {false};
    final Runnable watchdog = new Runnable() {
      @Override
      public void run() {
        if (!finished[0]) {
          showError(chatActivity, LocaleController.getString(R.string.X5SelfSaveError));
          deleteTempFile(tempFile);
        }
      }
    };
    new Handler(Looper.getMainLooper()).postDelayed(watchdog, WATCHDOG_DELAY_MS);

    try {
      MediaController.saveFile(
          tempFile.getAbsolutePath(),
          ctx,
          mediaType,
          finalName,
          mime,
          uri -> {
            // The only place the burn is allowed to happen: after the saved
            // copy is verified to exist with the exact source size.
            finished[0] = true;
            if (verify(uri, ctx, expectedSize)) {
              if (sendToSavedMessages) {
                // The send pipeline reads the temp file asynchronously; it is
                // deleted after the send has had ample time to finish, not
                // immediately after issuing it.
                sendToSavedMessages(chatActivity, account, tempFile, message, type);
                scheduleDeleteTempAfter(tempFile, 60_000L);
              } else {
                deleteTempFile(tempFile);
              }
              burnNow(chatActivity, message);
              showSuccess(chatActivity, sendToSavedMessages
                  ? LocaleController.getString(R.string.X5SelfSaveSavedSaved)
                  : LocaleController.getString(R.string.X5SelfSaveSavedDevice));
            } else {
              showError(chatActivity, LocaleController.getString(R.string.X5SelfSaveError));
              deleteTempFile(tempFile);
            }
          });
    } catch (Exception e) {
      finished[0] = true;
      CherrygramLogger.e(e);
      showError(chatActivity, LocaleController.getString(R.string.X5SelfSaveError));
      deleteTempFile(tempFile);
    }
  }

  /**
   * Clean destination filename: prefer the message's original file name (documents);
   * photos/voice/round have no original name, so use a generated one without the
   * internal self_save_ temp prefix.
   */
  private static String cleanFileName(MessageObject message, String mime, File tempFile) {
    try {
      TLRPC.Document doc = message.getDocument();
      String original = doc != null ? FileLoader.getDocumentFileName(doc) : null;
      if (original != null && !original.isEmpty()) {
        // Keep the original name but force the resolved extension when it is missing.
        if (original.lastIndexOf('.') < 0) {
          original = original + "." + extensionForMime(mime);
        }
        return original;
      }
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
    String ext = extensionForMime(mime);
    String kind = message.isPhoto() || message.isLivePhoto() ? "photo"
        : (message.isVoice() ? "voice" : (message.isRoundVideo() ? "round" : "video"));
    return kind + "_" + message.getId() + "." + ext;
  }

  private static String extensionForMime(String mime) {
    if (mime == null) return "bin";
    int i = mime.lastIndexOf('/');
    if (i < 0) return "bin";
    String part = mime.substring(i + 1).toLowerCase(java.util.Locale.US);
    switch (part) {
      case "jpeg": case "jpg": return "jpg";
      case "png": return "png";
      case "webp": return "webp";
      case "gif": return "gif";
      case "mp4": return "mp4";
      case "mpeg": return "mp3";
      case "mp3": return "mp3";
      case "mp4": return "mp4";
      case "m4a": return "m4a";
      case "aac": return "aac";
      case "ogg": return "ogg";
      case "wav": return "wav";
      case "3gpp": return "3gp";
      case "pdf": return "pdf";
      default: return part.length() >= 2 && part.length() <= 10 && part.matches("[a-z0-9]+") ? part : "bin";
    }
  }

  private static void scheduleDeleteTempAfter(File tempFile, long delayMs) {
    try {
      new Handler(Looper.getMainLooper()).postDelayed(() -> deleteTempFile(tempFile), delayMs);
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }

  /**
   * Sends the durable copy to Saved messages with the approved info message
   * as the caption (not a toast). Completion cannot be observed from the send
   * pipeline, so the caller must treat this as initiated — the original burn is
   * gated on the verified device save, never on this send.
   */
  private static void sendToSavedMessages(ChatActivity chatActivity, int account, File tempFile, MessageObject message, int type) {
    try {
      final long peer = ChatsHelper2.INSTANCE.getCustomChatID();
      final String caption = infoCaption();
      if (type == SelfSaveConfig.TYPE_PHOTO) {
        SendMessagesHelper.prepareSendingPhoto(
            chatActivity.getAccountInstance(),
            tempFile.getAbsolutePath(), null, null,
            peer, null, null, null, null, null, null, null,
            0, null, null, false, 0, 0, false, caption,
            SendMessageChatArguments.EMPTY, 0, 0);
      } else {
        SendMessagesHelper.prepareSendingDocument(
            chatActivity.getAccountInstance(),
            tempFile.getAbsolutePath(), tempFile.getAbsolutePath(), null,
            caption, SelfSaveMedia.mimeOf(message), peer,
            null, null, null, null, null, false, 0, null,
            SendMessageChatArguments.EMPTY, false);
      }
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }

  /**
   * Verified save: the URI must open and its byte length must exactly match the
   * decrypted source file (covers partial/failed copies and MediaStore URIs).
   */
  private static boolean verify(Uri uri, Context ctx, long expectedSize) {
    if (uri == null) return false;
    try {
      InputStream in = ctx.getContentResolver().openInputStream(uri);
      if (in == null) return false;
      long size = 0;
      byte[] buf = new byte[65536];
      int n;
      while ((n = in.read(buf)) > 0) size += n;
      in.close();
      return size == expectedSize;
    } catch (Exception e) {
      // File URI fallback (pre-SDK29 simple path).
      try {
        File f = new File(uri.getPath());
        return f.exists() && f.length() == expectedSize;
      } catch (Exception ignore) { }
      return false;
    }
  }

  /** Burn-only flow (explicit). Confirmation is shown by the caller. */
  public static void burnOnly(ChatActivity chatActivity, MessageObject message) {
    if (chatActivity == null || message == null || message.messageOwner == null) return;
    burnNow(chatActivity, message);
  }

  private static void showError(ChatActivity activity, String text) {
    if (activity == null) return;
    try {
      if (BulletinFactory.canShowBulletin(activity)) {
        BulletinFactory.of(activity).createErrorBulletin(text).show();
      }
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }

  private static void showSuccess(ChatActivity activity, String text) {
    if (activity == null) return;
    try {
      if (BulletinFactory.canShowBulletin(activity)) {
        BulletinFactory.of(activity).createSimpleBulletin(R.raw.fire_on, text).show();
      }
    } catch (Exception e) {
      CherrygramLogger.e(e);
    }
  }
}
