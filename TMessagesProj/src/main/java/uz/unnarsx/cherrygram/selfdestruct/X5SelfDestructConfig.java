package uz.unnarsx.cherrygram.selfdestruct;

import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;

/** Per-user choices; this class does not change message or media behavior. */
public final class X5SelfDestructConfig {
    public static final String MASTER = "enabled";
    public static final String PHOTO = "photo";
    public static final String VIDEO = "video";
    public static final String VOICE = "voice";
    public static final String ROUND = "round";

    private X5SelfDestructConfig() {}

    private static boolean validKey(String key) {
        return MASTER.equals(key) || PHOTO.equals(key) || VIDEO.equals(key)
                || VOICE.equals(key) || ROUND.equals(key);
    }

    public static boolean hasAccess(int account) {
        UserConfig user = UserConfig.getInstance(account);
        return user.isClientActivated() && user.getClientUserId() != 0
                && DonatesManager.INSTANCE.didUserDonateForMarketplace(user.getClientUserId());
    }

    private static SharedPreferences preferences(long userId) {
        return ApplicationLoader.applicationContext.getSharedPreferences("x5_self_destruct_" + userId, 0);
    }

    public static boolean selected(int account, String key) {
        if (!validKey(key)) return false;
        UserConfig user = UserConfig.getInstance(account);
        long userId = user.getClientUserId();
        return user.isClientActivated() && userId != 0 && preferences(userId).getBoolean(key, false);
    }

    public static boolean enabled(int account, String kind) {
        if (!validKey(kind) || MASTER.equals(kind)) return false;
        UserConfig user = UserConfig.getInstance(account);
        long userId = user.getClientUserId();
        if (!user.isClientActivated() || userId == 0
                || !DonatesManager.INSTANCE.didUserDonateForMarketplace(userId)) return false;
        SharedPreferences prefs = preferences(userId);
        return prefs.getBoolean(MASTER, false) && prefs.getBoolean(kind, false)
                && user.isClientActivated() && user.getClientUserId() == userId;
    }

    /** Do not alter retained choices while the account lacks the full subscription. */
    public static void set(int account, String key, boolean value) {
        if (!validKey(key)) return;
        UserConfig user = UserConfig.getInstance(account);
        long userId = user.getClientUserId();
        if (!user.isClientActivated() || userId == 0
                || !DonatesManager.INSTANCE.didUserDonateForMarketplace(userId)
                || !user.isClientActivated() || user.getClientUserId() != userId) return;
        preferences(userId).edit().putBoolean(key, value).apply();
    }
}
