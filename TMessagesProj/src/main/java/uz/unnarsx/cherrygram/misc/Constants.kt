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

package uz.unnarsx.cherrygram.misc

import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig

object Constants {

    @JvmField
    var CG_AUTHOR = "@Lx5x5"

    @JvmField
    var CG_AUTHOR_URL = "https://t.me/Lx5x5"

    /** CG Links start */
    @JvmField
    var CG_CHANNEL_USERNAME = "ArasGram1"
    @JvmField
    var CG_CHANNEL_URL = "https://t.me/ArasGram1"

    @JvmField
    var CG_APKS_CHANNEL_USERNAME = "ArasGram1"
    @JvmField
    var CG_APKS_CHANNEL_URL = "https://t.me/ArasGram1"

    @JvmField
    var CG_BETA_APKS_CHANNEL_USERNAME = "ArasGram1"
    @JvmField
    var CG_BETA_APKS_CHANNEL_URL = "https://t.me/ArasGram1"

    @JvmField
    var CG_CHAT_USERNAME = "Lx5x5"
    @JvmField
    var CG_CHAT_URL = "https://t.me/Lx5x5"

    @JvmField
    var CG_OFFTOPIC_CHAT_USERNAME = "InaRaS5"

    @JvmField
    var UPDATE_APP_URL = CG_APKS_CHANNEL_URL

    @JvmField
    var CG_WEB_SITE_URL = "https://ksidhdnkddbos.github.io/x5gram-pages/"
    @JvmField
    var CG_PRIVACY_URL = "https://ksidhdnkddbos.github.io/x5gram-pages/privacy.html"
    @JvmField
    var CG_DONATIONS_AND_TERMS_URL = "https://ksidhdnkddbos.github.io/x5gram-pages/donation-terms.html"

    @JvmField
    var CG_CROWDIN_URL = "https://ksidhdnkddbos.github.io/x5gram-pages/translation.html"
    @JvmField
    var CG_GITHUB_URL = "https://github.com/7rrm/KiraXgram/tree/x5gram/branding-icons"

    @JvmField
    var TIKTOK_URL = "https://t.me/InaRaS5"
    /** CG Links finish */

    const val PACKAGE_NAME = "uz.unnarsx.cherrygram"

    /** CG Chats IDs start */
    // KiraXgram operator identities: central source for all local role comparisons.
    const val KIRAX_OWNER_ID = 5434102966L
    const val KIRAX_CO_OWNER_ID = 5427469031L
    @JvmStatic
    fun isKiraXOperator(id: Long): Boolean = id == KIRAX_OWNER_ID || id == KIRAX_CO_OWNER_ID
    // Compatibility names retained for existing source callers; no upstream team IDs.
    const val Cherrygram_Owner = KIRAX_OWNER_ID
    const val Cherrygram_Channel = 0L // Legacy numeric identity disabled; use username resolution.
    const val Cherrygram_Support = 0L // Legacy numeric identity disabled; use username resolution.
    const val Cherrygram_APKs = 0L // Legacy numeric identity disabled; use username resolution.
    const val Cherrygram_Beta = 0L // Legacy numeric identity disabled; use username resolution.
    const val Cherrygram_Archive = 0L // Legacy numeric identity disabled; use username resolution.
    /** CG Chats IDs finish */

    /** OWNer's friends start */
    const val Yuki = KIRAX_CO_OWNER_ID
    const val Alina = KIRAX_CO_OWNER_ID
    const val Samir = KIRAX_OWNER_ID
    /** OWNer's friends finish */

    /** Misc start */
    const val CHERRY_EMOJI_ID = 4972228830501537701L // Cherrygram logo
    const val CHERRY_EMOJI_ID_BRA = 4972228830501537701L // Cherrygram logo (bra)
    const val CHERRY_EMOJI_ID_VERIFIED = 4972190802861099374L // Cherrygram Verified adaptive logo
    const val CHERRY_EMOJI_ID_VERIFIED_BRA = 4972190802861099374L // Cherrygram Verified Bra adaptive logo
    const val CHERRY_EMOJI_ID_DONATE = 5411229175971322671L // Cherry emoji with eyeglasses
    const val CHERRY_EMOJI_ID_PREMIUM = 5393391313502609448L // Cherry emoji with stars
    const val CHERRY_EMOJI_ID_PREMIUM_MOON = 5370777017904011118L // Evil moon emoji
    const val PROFILE_BACKGROUND_COLOR_ID_GREEN_BLUE = 12 // Blue-Green gradient
    const val PROFILE_BACKGROUND_COLOR_ID_RED = 14 // Red-Pink gradient
    const val REPLY_BACKGROUND_COLOR_ID = 13 // Red-Pink gradient
    /** Misc finish */


    @JvmStatic
    fun isX5UpdatesChannel(chat: org.telegram.tgnet.TLRPC.Chat?): Boolean =
        chat != null && org.telegram.messenger.ChatObject.getPublicUsername(chat).equals(CG_CHANNEL_USERNAME, ignoreCase = true)
    @JvmStatic
    fun isX5QuotesChannel(chat: org.telegram.tgnet.TLRPC.Chat?): Boolean =
        chat != null && org.telegram.messenger.ChatObject.getPublicUsername(chat).equals(CG_OFFTOPIC_CHAT_USERNAME, ignoreCase = true)
    @JvmStatic
    fun isX5Channel(chat: org.telegram.tgnet.TLRPC.Chat?): Boolean = isX5UpdatesChannel(chat) || isX5QuotesChannel(chat)
    @JvmStatic
    fun updatesChannelId(account: Int): Long =
        (org.telegram.messenger.MessagesController.getInstance(account).getUserOrChat(CG_CHANNEL_USERNAME) as? org.telegram.tgnet.TLRPC.Chat)?.id ?: 0L

}
