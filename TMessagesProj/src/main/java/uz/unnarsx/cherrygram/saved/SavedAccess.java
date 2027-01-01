package uz.unnarsx.cherrygram.saved;

import uz.unnarsx.cherrygram.premium.PremiumLicense;

/**
 * Subscription gate for the saved deleted-messages feature (AyuGram port).
 * The acting account must own the full subscription, exactly like the
 * self-destructing media feature: a second, unsubscribed account cannot
 * use it through a license owned by another account.
 */
public final class SavedAccess {

    private SavedAccess() {
    }

    public static boolean hasAccess(int account) {
        return PremiumLicense.isFeatureUnlockedForAccount(
                PremiumLicense.FEATURE_SAVED_MESSAGES, account);
    }
}
