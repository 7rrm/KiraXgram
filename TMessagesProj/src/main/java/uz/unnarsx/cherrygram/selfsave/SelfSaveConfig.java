package uz.unnarsx.cherrygram.selfsave;

import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;

/**
 * Per-user settings for the X5Gram self-save feature.
 *
 * Settings are owned by a Telegram user (never by a reusable account slot),
 * following the same ownership model as the deleted-messages archive — the two
 * features are independent siblings. Access requires the subscription of the
 * account itself (a client-activated account with the Marketplace donation);
 * a subscription of another account grants nothing. All keys default to off.
 */
public final class SelfSaveConfig {
  public static final String MASTER = "master";
  public static final String PHOTO = "photo";
  public static final String VIDEO = "video";
  public static final String VOICE = "voice";
  public static final String ROUND = "round";

  public static final int TYPE_NONE = 0;
  public static final int TYPE_PHOTO = 1;
  public static final int TYPE_VIDEO = 2;
  public static final int TYPE_VOICE = 3;
  public static final int TYPE_ROUND = 4;

  private SelfSaveConfig() {}

  public static long owner(int a) {
    return UserConfig.getInstance(a).getClientUserId();
  }

  /** Access is limited to the subscription of the account itself. */
  public static boolean access(int a) {
    return UserConfig.getInstance(a).isClientActivated()
        && DonatesManager.INSTANCE.didUserDonateForMarketplace(owner(a));
  }

  public static SharedPreferences prefs(int a) {
    return ApplicationLoader.applicationContext.getSharedPreferences("x5_self_save_" + owner(a), 0);
  }

  public static boolean master(int a) {
    return prefs(a).getBoolean(MASTER, false);
  }

  public static void master(int a, boolean v) {
    if (access(a)) prefs(a).edit().putBoolean(MASTER, v).apply();
  }

  public static boolean type(int a, int type) {
    String key = keyFor(type);
    if (key == null) return false;
    return prefs(a).getBoolean(key, false);
  }

  public static void type(int a, int type, boolean v) {
    String key = keyFor(type);
    if (key == null) return;
    prefs(a).edit().putBoolean(key, v).apply();
  }

  private static String keyFor(int type) {
    switch (type) {
      case TYPE_PHOTO: return PHOTO;
      case TYPE_VIDEO: return VIDEO;
      case TYPE_VOICE: return VOICE;
      case TYPE_ROUND: return ROUND;
      default: return null;
    }
  }

  /**
   * The self-save type of a message, or TYPE_NONE when the message is not view-once media.
   * Uses the app's own isSecretMedia() definition plus the four supported types.
   */
  public static int typeOf(MessageObject m) {
    if (m == null || m.messageOwner == null) return TYPE_NONE;
    if (!m.isSecretMedia()) return TYPE_NONE;
    if (m.isRoundVideo()) return TYPE_ROUND;
    if (m.isVoice()) return TYPE_VOICE;
    if (m.isVideo() && !m.isLivePhoto()) return TYPE_VIDEO;
    if (m.isPhoto() || m.isLivePhoto()) return TYPE_PHOTO;
    return TYPE_NONE;
  }

  /** Whether the feature may operate on this message on this account right now. */
  public static boolean enabled(int a, MessageObject m) {
    if (!access(a) || !master(a)) return false;
    int type = typeOf(m);
    if (type == TYPE_NONE) return false;
    return type(a, type);
  }
}
