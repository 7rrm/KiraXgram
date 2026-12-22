package uz.unnarsx.cherrygram.selfsave;

import android.content.Context;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.secretmedia.EncryptedFileInputStream;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * Resolves a plain, decrypted temp file for a view-once / self-destruct message.
 *
 * Media in this repo (including view-once photos/videos/voice/round) is stored
 * encrypted as "&lt;base&gt;.enc" with a companion key file "&lt;base&gt;.enc.key" in the
 * internal cache dir. The app itself decrypts such files through the same
 * .enc + key pattern (ImageLoader / EncryptedFileDataSource / VideoPlayer).
 * We never extract keys beyond the app's own declared interfaces.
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

      String mediaExt = detectExtension(message);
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

  private static String detectExtension(MessageObject message) {
    if (message == null) return "bin";
    if (message.isRoundVideo()) return "mp4";
    if (message.isVoice()) return "mp3";
    if (message.isVideo()) return "mp4";
    if (message.isPhoto() || message.isLivePhoto()) return "jpg";
    return "bin";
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
