/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.premium

import androidx.annotation.Keep
import org.telegram.messenger.UserConfig
import uz.unnarsx.cherrygram.donates.DonatesManager

@Keep
object PremiumLicense {

    const val FEATURE_IOS_MESSAGE_MENU = "ios_message_menu"
    const val FEATURE_MESSAGE_FILTERS = "message_filters"
    const val FEATURE_FOLDERS_AT_BOTTOM = "folders_at_bottom"
    const val FEATURE_SELF_DESTRUCT_MEDIA = "self_destruct_media"
    const val FEATURE_SAVED_MESSAGES = "saved_messages"

    @JvmStatic
    fun isFeatureUnlocked(feature: String): Boolean {
        return hasLicense(marketplaceOnly = feature != FEATURE_FOLDERS_AT_BOTTOM)
    }

    /**
     * Same entitlement as [isFeatureUnlocked] (full subscription), but checked only against the
     * account that performs the action instead of "any activated account". Required by features
     * that touch data belonging to the acting account, so that a second, unsubscribed account
     * cannot use them through a license owned by another one.
     */
    @JvmStatic
    fun isFeatureUnlockedForAccount(feature: String, account: Int): Boolean {
        if (account < 0 || account >= UserConfig.MAX_ACCOUNT_COUNT) return false
        val userConfig = UserConfig.getInstance(account)
        val userId = userConfig.clientUserId
        if (!userConfig.isClientActivated || userId == 0L) return false
        return hasLicenseFor(userId, feature != FEATURE_FOLDERS_AT_BOTTOM)
    }

    private fun hasLicense(marketplaceOnly: Boolean): Boolean {
        for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val userConfig = UserConfig.getInstance(a)
            val userId = userConfig.clientUserId
            if (!userConfig.isClientActivated || userId == 0L) continue

            if (hasLicenseFor(userId, marketplaceOnly)) {
                return true
            }
        }
        return false
    }

    private fun hasLicenseFor(userId: Long, marketplaceOnly: Boolean): Boolean {
        return if (marketplaceOnly) DonatesManager.didUserDonateForMarketplace(userId) else DonatesManager.didUserDonate(userId)
    }

}
