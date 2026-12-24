package uz.unnarsx.cherrygram.burn;

import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import uz.unnarsx.cherrygram.premium.PremiumLicense;

/**
 * Account-scoped switch for the self-destructing media feature.
 *
 * Same shape as the other X5 features ({@code X5GhostConfig}, {@code SavedConfig}): one prefs file
 * per acting account, keyed by the client user id and never by a slot number, so switching accounts
 * never leaks another account's choice. The switch only controls whether the menu entry is shown;
 * nothing here downloads, saves or burns media by itself, and turning it on starts no work at all.
 */
public final class X5BurnConfig {
  public static final String MASTER = "enabled";

  /**
   * State used before the user ever touches the switch. Kept in one place on purpose, because the
   * product decision is not final yet: flipping this constant is the only change needed.
   */
  public static final boolean DEFAULT_ENABLED = false;

  private X5BurnConfig() {}

  /** Full subscription of the account that performs the action, not of any other account. */
  public static boolean hasAccess(int account) {
    return PremiumLicense.isFeatureUnlockedForAccount(
        PremiumLicense.FEATURE_SELF_DESTRUCT_MEDIA, account);
  }

  public static SharedPreferences prefs(int account) {
    return ApplicationLoader.applicationContext.getSharedPreferences(
        "x5_burn_" + UserConfig.getInstance(account).getClientUserId(), 0);
  }

  /** Raw stored choice of this account, ignoring whether it is entitled. */
  public static boolean selected(int account) {
    return prefs(account).getBoolean(MASTER, DEFAULT_ENABLED);
  }

  /** Whether the feature may be used now: entitled by the subscription and switched on. */
  public static boolean active(int account) {
    return hasAccess(account) && selected(account);
  }

  public static void set(int account, boolean value) {
    if (value && !hasAccess(account)) return;
    prefs(account).edit().putBoolean(MASTER, value).apply();
  }
}
