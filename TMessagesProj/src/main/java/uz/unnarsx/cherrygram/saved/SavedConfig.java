package uz.unnarsx.cherrygram.saved;

import android.content.SharedPreferences;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import uz.unnarsx.cherrygram.donates.DonatesManager;

/** Settings are owned by a Telegram user, never by a reusable account slot. */
public final class SavedConfig {
  public static final String ENABLE = "enabled",
      PRIVATE = "private",
      GROUPS = "groups",
      CHANNELS = "channels",
      BOT_SENDERS = "bot_senders",
      BOT_DIALOGS = "bot_dialogs",
      ONLY = "only",
      ARCHIVED = "archived",
      MEDIA = "media",
      MEDIA_PRIVATE = "media_private",
      MEDIA_PUBLIC_GROUPS = "media_public_groups",
      MEDIA_PRIVATE_GROUPS = "media_private_groups",
      MEDIA_PUBLIC_CHANNELS = "media_public_channels",
      MEDIA_PRIVATE_CHANNELS = "media_private_channels",
      QUOTE = "quote",
      DIM = "dim",
      ICON = "icon",
      TEXT = "text",
      COLOR = "color";

  private SavedConfig() {}

  public static long owner(int a) {
    return UserConfig.getInstance(a).getClientUserId();
  }

  public static boolean access(int a) {
    return UserConfig.getInstance(a).isClientActivated()
        && DonatesManager.INSTANCE.didUserDonateForMarketplace(owner(a));
  }

  public static SharedPreferences prefs(int a) {
    return ApplicationLoader.applicationContext.getSharedPreferences("x5_saved_" + owner(a), 0);
  }

  public static boolean selected(int a, String k) {
    boolean def =
        k.equals(PRIVATE)
            || k.equals(GROUPS)
            || k.equals(CHANNELS)
            || k.equals(ARCHIVED)
            || k.equals(ICON)
            || k.startsWith("media_");
    return prefs(a).getBoolean(k, def);
  }

  public static boolean active(int a) {
    return access(a) && selected(a, ENABLE);
  }

  /** Per-dialog "View Deleted" toggle: archived deletions are injected into a
   * chat only when the user explicitly enabled them for that dialog. */
  public static boolean deletedVisible(int a, long did) {
    return did != 0 && prefs(a).getBoolean("show_deleted_" + did, false);
  }

  public static void deletedVisible(int a, long did, boolean value) {
    if (did != 0 && access(a)) prefs(a).edit().putBoolean("show_deleted_" + did, value).apply();
  }

  public static void set(int a, String k, boolean b) {
    if (access(a)) prefs(a).edit().putBoolean(k, b).apply();
  }

  public static int color(int a) {
    return prefs(a).getInt(COLOR, 0);
  }

  public static void color(int a, int c) {
    if (access(a)) prefs(a).edit().putInt(COLOR, c).apply();
  }

  public static String text(int a) {
    return prefs(a).getString(TEXT, "");
  }

  public static void text(int a, String s) {
    if (access(a)) prefs(a).edit().putString(TEXT, s).apply();
  }

  public static Set<String> exceptions(int a) {
    return new HashSet<>(prefs(a).getStringSet("exceptions", Collections.emptySet()));
  }

  public static void exception(int a, long id, boolean sender, boolean add) {
    if (!access(a) || id == 0) return;
    Set<String> ids = exceptions(a);
    String key = (sender ? "u:" : "c:") + id;
    if (add) ids.add(key);
    else ids.remove(key);
    prefs(a).edit().putStringSet("exceptions", ids).apply();
  }

  public static java.util.ArrayList<Long> exceptionIds(int account, boolean sender) {
    java.util.ArrayList<Long> result = new java.util.ArrayList<>();
    String prefix = sender ? "u:" : "c:";
    for (String key : exceptions(account))
      if (key.startsWith(prefix))
        try {
          result.add(Long.parseLong(key.substring(2)));
        } catch (NumberFormatException ignored) {
        }
    java.util.Collections.sort(result);
    return result;
  }

  public static void replaceExceptions(int account, boolean sender, java.util.List<Long> selected) {
    if (!active(account)) return;
    Set<String> result = exceptions(account);
    String prefix = sender ? "u:" : "c:";
    result.removeIf(key -> key.startsWith(prefix));
    for (long id : selected)
      if (id != 0 && (!sender || (id > 0 && !DialogObject.isEncryptedDialog(id))))
        result.add(prefix + id);
    prefs(account).edit().putStringSet("exceptions", result).apply();
  }

  public static long sizeLimit(int account) {
    return prefs(account).getLong("size_limit", 0);
  }

  public static void sizeLimit(int account, long bytes) {
    if (access(account)) prefs(account).edit().putLong("size_limit", Math.max(0, bytes)).apply();
  }

  public static boolean accepts(int a, long did, TLRPC.Message m) {
    if (!active(a)
        || did == 0
        || m == null
        || m.id == 0
        || m instanceof TLRPC.TL_messageService
        || m instanceof TLRPC.TL_messageEmpty) return false;
    // Do not silently turn this feature into a bypass of view-once/secret-media protections.
    if (MessageObject.isEphemeral(m) || MessageObject.isSecretMedia(m) || m.ttl > 0) return false;
    if (m.media != null && m.media.ttl_seconds != 0) return false;
    MessagesController mc = MessagesController.getInstance(a);
    boolean priv = did > 0 || DialogObject.isEncryptedDialog(did);
    TLRPC.Chat chat = priv ? null : mc.getChat(-did);
    String kind =
        priv
            ? PRIVATE
            : chat != null && ChatObject.isChannelAndNotMegaGroup(chat) ? CHANNELS : GROUPS;
    if (!selected(a, kind)) return false;
    TLRPC.Dialog dialog = mc.dialogs_dict.get(did);
    if (!selected(a, ARCHIVED) && dialog != null && dialog.folder_id == 1) return false;
    TLRPC.User peer = priv && !DialogObject.isEncryptedDialog(did) ? mc.getUser(did) : null;
    if (peer != null && peer.bot && !selected(a, BOT_DIALOGS)) return false;
    long sender = m.from_id == null ? 0 : m.from_id.user_id;
    TLRPC.User from = sender == 0 ? null : mc.getUser(sender);
    if (from != null && from.bot && !selected(a, BOT_SENDERS)) return false;
    Set<String> ids = exceptions(a);
    boolean match = ids.contains("c:" + did) || (sender != 0 && ids.contains("u:" + sender));
    return selected(a, ONLY) ? match : !match;
  }

  public static boolean media(int a, long did, TLRPC.Message m) {
    if (!accepts(a, did, m) || !selected(a, MEDIA)) return false;
    if (did > 0 || DialogObject.isEncryptedDialog(did)) return selected(a, MEDIA_PRIVATE);
    TLRPC.Chat chat = MessagesController.getInstance(a).getChat(-did);
    if (chat == null) return false;
    boolean channel = ChatObject.isChannelAndNotMegaGroup(chat), pub = ChatObject.isPublic(chat);
    return selected(
        a,
        channel
            ? (pub ? MEDIA_PUBLIC_CHANNELS : MEDIA_PRIVATE_CHANNELS)
            : (pub ? MEDIA_PUBLIC_GROUPS : MEDIA_PRIVATE_GROUPS));
  }
}
