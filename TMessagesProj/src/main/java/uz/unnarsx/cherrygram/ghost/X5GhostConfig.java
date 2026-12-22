package uz.unnarsx.cherrygram.ghost;

import android.content.SharedPreferences;
import java.util.Collections;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.UserConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;

/** Account/user-scoped choices. No slot-only keys and no absolute dialog IDs. */
public final class X5GhostConfig {
  public static final String MASTER = "enabled",
      READ = "read",
      STORIES = "stories",
      TYPING = "typing",
      ONLINE = "online",
      OFFLINE = "offline",
      AFTER_SEND = "after_send";

  private X5GhostConfig() {}

  public static boolean hasAccess(int account) {
    UserConfig user = UserConfig.getInstance(account);
    return user.isClientActivated()
        && DonatesManager.INSTANCE.didUserDonateForMarketplace(user.getClientUserId());
  }

  public static SharedPreferences prefs(int account) {
    return ApplicationLoader.applicationContext.getSharedPreferences(
        "x5_ghost_" + UserConfig.getInstance(account).getClientUserId(), 0);
  }

  public static boolean selected(int account, String key) {
    boolean defaultValue =
        key.equals(READ)
            || key.equals(STORIES)
            || key.equals(TYPING)
            || key.equals(ONLINE)
            || key.equals(OFFLINE);
    return prefs(account).getBoolean(key, defaultValue);
  }

  public static boolean active(int account) {
    return hasAccess(account) && selected(account, MASTER);
  }

  public static boolean enabled(int account, String key) {
    return active(account) && selected(account, key);
  }

  public static void set(int account, String key, boolean value) {
    if (value && !hasAccess(account)) return;
    prefs(account).edit().putBoolean(key, value).apply();
    if (value
        && (key.equals(MASTER) || key.equals(ONLINE))
        && active(account)
        && selected(account, ONLINE)) X5GhostController.goOffline(account);
  }

  public static boolean scope(int account, boolean privateChats, boolean read) {
    return prefs(account)
        .getBoolean((privateChats ? "private_" : "groups_") + (read ? "read" : "typing"), false);
  }

  public static void setScope(int account, boolean privateChats, boolean read, boolean value) {
    if (!hasAccess(account)) return;
    prefs(account)
        .edit()
        .putBoolean((privateChats ? "private_" : "groups_") + (read ? "read" : "typing"), value)
        .apply();
  }

  public static Set<String> dialogs(int account, boolean read) {
    return new HashSet<>(
        prefs(account)
            .getStringSet(read ? "read_exceptions" : "typing_exceptions", Collections.emptySet()));
  }

  public static ArrayList<Long> dialogIds(int account, boolean read) {
    ArrayList<Long> result = new ArrayList<>();
    for (String id : dialogs(account, read)) {
      try {
        result.add(Long.parseLong(id));
      } catch (NumberFormatException ignored) {
        // Ignore malformed legacy entries.
      }
    }
    return result;
  }

  public static void replaceExceptions(
      int account, boolean read, ArrayList<Long> ids, Set<String> unavailable) {
    if (!hasAccess(account)) return;
    Set<String> values = new HashSet<>(unavailable);
    values.retainAll(dialogs(account, read));
    for (long id : ids) if (id != 0) values.add(Long.toString(id));
    prefs(account).edit().putStringSet(read ? "read_exceptions" : "typing_exceptions", values).apply();
  }

  public static void removeStoredException(int account, boolean read, String id) {
    if (!hasAccess(account)) return;
    Set<String> values = dialogs(account, read);
    values.remove(id);
    prefs(account).edit().putStringSet(read ? "read_exceptions" : "typing_exceptions", values).apply();
  }

  public static boolean dialogException(int account, long dialog, boolean read) {
    return dialogs(account, read).contains(Long.toString(dialog));
  }

  public static boolean excluded(int account, long dialog, boolean read) {
    if (dialog == 0) return false;
    boolean privateChats = DialogObject.isEncryptedDialog(dialog) || dialog > 0;
    return dialogException(account, dialog, read) || scope(account, privateChats, read);
  }

  public static boolean suppressRead(int account, long dialog) {
    return enabled(account, READ) && !excluded(account, dialog, true);
  }
}
