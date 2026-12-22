package uz.unnarsx.cherrygram.selfsave;

import android.content.Context;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.secretmedia.EncryptedFileInputStream;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Locale;

/**
 * Resolves a plain, decrypted temp file for a view-once / self-destruct message.
 *
 * Media in this repo (including view-once photos/videos/voice/round) is stored
 * encrypted as "&lt;base&gt;.enc" with a companion key file "&lt;base&gt;.enc.key" in the
 * internal cache dir. The app itself decrypts such files through the same
 * .enc + key pattern (ImageLoader / EncryptedFileDataSource / VideoPlayer).
 * We never extract keys beyond the app's own declared interfaces.
 *
 * Per-type MIME and extension are resolved from the message itself (document MIME,
 * media type, file extension) — never force a single MIME on every media type.
 *
 * The temp file returned here is deliberately NOT deleted by this helper: the
 * caller owns its lifecycle (it must not be deleted while an upload/send may
 * still use it). The caller deletes it once the save is confirmed or abandoned.
 */
public final class SelfSaveMedia {
  private static final String TEMP_PREFIX = "self_save_";

  private SelfSaveMedia() {}

  /** Whether this message is view-once media we can handle. */
  public static boolean isViewOnceMedia(MessageObject message) {
    return SelfSaveConfig.typeOf(message) != SelfSaveConfig.TYPE_NONE;
  }

  /** Which self-save type this message belongs to, or -1. */
  public static int typeOf(MessageObject message) {
    if (message == null) return -1;
    int t = SelfSaveConfig.typeOf(message);
    return t == SelfSaveConfig.TYPE_NONE ? -1 : t;
  }

  private static String detectMime(MessageObject message) {
    try {
      if (message == null) return "application/octet-stream";
      // Prefer the document MIME stored on the message.
      TLRPC.Document doc = message.getDocument();
      if (doc != null && doc.mime_type != null && doc.mime_type.length() > 0) {
        return doc.mime_type;
      }
      if (message.isRoundVideo() || message.isVideo()) return "video/mp4";
      if (message.isVoice()) return "audio/mpeg";
      if (message.isPhoto() || message.isLivePhoto()) return "image/jpeg";
      return "application/octet-stream";
    } catch (Exception e) {
      try {
        if (message != null && (message.isRoundVideo() || message.isVideo())) return "video/mp4";
      } catch (Exception ignore) { }
      return "application/octet-stream";
    }
  }

  private static String extForMime(String mime) {
    if (mime == null) return "bin";
    switch (mime.toLowerCase(Locale.US)) {
      case "image/jpeg": case "image/jpg": return "jpg";
      case "image/png": return "png";
      case "image/webp": return "webp";
      case "image/gif": return "gif";
      case "video/mp4": return "mp4";
      case "video/quicktime": return "mov";
      case "video/webm": return "webm";
      case "audio/mpeg": case "audio/mp3": return "mp3";
      case "audio/mp4": case "audio/aac": return "m4a";
      case "audio/ogg": return "ogg";
      case "audio/wav": case "audio/x-wav": return "wav";
      case "audio/3gpp": return "3gp";
      case "application/pdf": return "pdf";
      default: {
        // Fall back to the MIME itself, sanitized.
        String last = mime.substring(mime.lastIndexOf('/') + 1);
        if (last != null && last.length() >= 2 && last.length() <= 10 && last.matches("[a-zA-Z0-9]+")) {
          return last;
        }
        return "bin";
      }
    }
  }

  /**
   * Resolves a plain temp file for the message's media. Returns null when the
   * media cannot be resolved (already burned, missing, unavailable, or not
   * supported). Never burns anything.
   */
  public static File resolveDecryptedTempFile(Context context, int account, MessageObject message) {
    if (context == null || message == null || message.messageOwner == null) return null;
    try {
      // 1) The on-disk path the viewer/player would use.
      File base = null;
      String attachPath = message.messageOwner.attachPath;
      if (attachPath != null && !attachPath.isEmpty()) {
        File f = new File(attachPath);
        if (f.exists()) base = f;
      }
      if (base == null) {
        base = FileLoader.getInstance(account).getPathToMessage(message.messageOwner);
      }
      if (base == null || base.getName() == null || base.getName().isEmpty()) return null;

      String baseName = base.getName();
      if (!base.exists()) {
        // Only the encrypted companion may exist (mirrors SecretMediaViewer).
        File enc = new File(base.getParentFile(), base.getName() + ".enc");
        if (enc.exists()) {
          base = enc;
          baseName = base.getName();
        } else {
          return null;
        }
      }

      String mime = detectMime(message);
      String mediaExt = extForMime(mime);
      String tempName = TEMP_PREFIX + System.currentTimeMillis() + "_" + message.getId() + "." + mediaExt;
      File tempFile = new File(FileLoader.getInternalCacheDir(), tempName);

      if (baseName.endsWith(".enc")) {
        // Encrypted view-once media: decrypt to a plain temp file using the app's own key pattern.
        File keyFile = new File(FileLoader.getInternalCacheDir(), baseName + ".key");
        if (!keyFile.exists()) return null;
        if (decryptToTemp(base, keyFile, tempFile)) return tempFile;
        return null;
      } else {
        // Plain, already-readable file: copy it to a temp file so the caller
        // can race with the app-managed cache safely.
        if (copyFile(base, tempFile)) return tempFile;
        return null;
      }
    } catch (Exception e) {
      return null;
    }
  }

  /** The MIME of the resolved media for this message (used for gallery/downloads saves). */
  public static String mimeOf(MessageObject message) {
    return detectMime(message);
  }

  private static boolean decryptToTemp(File srcEnc, File keyFile, File tempFile) {
    try (EncryptedFileInputStream in = new EncryptedFileInputStream(srcEnc, keyFile);
         FileOutputStream out = new FileOutputStream(tempFile)) {
      byte[] buf = new byte[65536];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      out.flush();
      return tempFile.length() > 0;
    } catch (Exception e) {
      try { tempFile.delete(); } catch (Exception ignore) { }
      return false;
    }
  }

  private static boolean copyFile(File src, File dest) {
    try (FileInputStream in = new FileInputStream(src);
         FileOutputStream out = new FileOutputStream(dest)) {
      byte[] buf = new byte[65536];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      out.flush();
      return dest.length() > 0;
    } catch (Exception e) {
      try { dest.delete(); } catch (Exception ignore) { }
      return false;
    }
  }
}
