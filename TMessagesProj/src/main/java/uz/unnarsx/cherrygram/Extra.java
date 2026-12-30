/* Cherrygram 2022-2026 — github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from APK lk0. GPL-3.0-or-later.
 * See ADDITIONAL_TERMS.md and docs/recovery/extra.md. Original developer API
 * credentials/signing identity are deliberately NOT carried into this project.
 */
package uz.unnarsx.cherrygram;

import android.app.Activity;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.CountrySelectActivity;
import uz.unnarsx.cherrygram.core.helpers.CGResourcesHelper;
import uz.unnarsx.cherrygram.helpers.ExtraCountryResolver;
import uz.unnarsx.cherrygram.helpers.UserHelper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Recovered user-facing functions plus explicit, project-owned deployment configuration.
 * Missing identity-policy configuration fails closed, never disables a detector.
 */
public final class Extra {
    public static final Extra INSTANCE = new Extra();
    private Extra() {}

    public static final String SMS_HASH = BuildConfig.KIRAX_SMS_HASH;
    public static final String[] APP_ARRAY = {"KiraXgram"};
    public static final String[] HASH_ARRAY = {BuildConfig.KIRAX_SIGNING_SHA256.replace(":", "").toUpperCase(java.util.Locale.ROOT)};
    public static final String[] SMS_ARRAY = {SMS_HASH};

    // Existing integrity consumers compare joined strings. These are operator-owned
    // literal detector values, not copied private deployment policy or empty sentinels.
    private static final JSONObject POLICY = readPolicy();
    public static final String[] Name_Arr = policy("Name_Arr");
    public static final String[] Name_Arr2 = policy("Name_Arr2");
    public static final String[] Name_Arr3 = policy("Name_Arr3");
    public static final String[] Name_ArrTwo = policy("Name_ArrTwo");
    public static final String[] Name_ArrTwo1 = policy("Name_ArrTwo1");
    public static final String[] Name_ArrTwo2 = policy("Name_ArrTwo2");
    public static final String[] Name_ArrTwo3 = policy("Name_ArrTwo3");
    public static final String[] Name_ArrTwo4 = policy("Name_ArrTwo4");
    public static final String[] Name_ArrTwo5 = policy("Name_ArrTwo5");
    public static final String[] Name_ArrTwo6 = policy("Name_ArrTwo6");
    public static final String[] XName_Arr = policy("XName_Arr");
    public static final String[] XName_ArrTwo = policy("XName_ArrTwo");

    // Independent operator-owned supporter sources; no account IDs are embedded.
    public static final String[] FILE_NAME_HASH = {"ZG9uYXRlZF91c2Vy", "c19saXN0LnR4dA=="};
    public static final String[] GITLAB_RAW_URL_HASH = {"aHR0cHM6Ly9yYXcu", "Z2l0aHVidXNlcmNv", "bnRlbnQuY29tLzdy", "cm0vS2lyYVhncmFt", "LUlEcy9tYWluL2Rv", "bmF0ZXMudHh0"};
    public static final String[] FILE_NAME_MARKETPLACE_HASH = {"ZG9uYXRlZF91c2Vy", "c19saXN0X21hcmtl", "dGxwYWNlLnR4dA=="};
    public static final String[] GITLAB_RAW_URL_MARKETPLACE_HASH = {"aHR0cHM6Ly9yYXcu", "Z2l0aHVidXNlcmNv", "bnRlbnQuY29tLzdy", "cm0vS2lyYVhncmFt", "LUlEcy9tYWluL2Rv", "bmF0ZXNfbWFya2V0", "cGxhY2UudHh0"};
    public static final String[] FILE_NAME_BLOCKED_HASH = {"YmxvY2tlZF91c2Vy", "c19saXN0LnR4dA=="};
    public static final String[] GITLAB_RAW_URL_BLOCKED_HASH = {"aHR0cHM6Ly9yYXcu", "Z2l0aHVidXNlcmNv", "bnRlbnQuY29tLzdy", "cm0vS2lyYVhncmFt", "LUlEcy9tYWluL2Js", "b2NrZWRfdXNlcnMu", "dHh0"};
    public static final String[] FILE_NAME_BADGE_COLORS_HASH = {"YmFkZ2VfY29sb3Jz", "LnR4dA=="};
    public static final String[] GITLAB_RAW_URL_BADGE_COLORS_HASH = {"aHR0cHM6Ly9yYXcu", "Z2l0aHVidXNlcmNv", "bnRlbnQuY29tLzdy", "cm0vS2lyYVhncmFt", "LUlEcy9tYWluL2Jh", "ZGdlX2NvbG9ycy50", "eHQ="};
    public static final String[] TG_BLOCKED_URL = {"aHR0cHM6Ly90Lm1l", "L1hGaXZlYmxvY2sv", "Mw=="};
    public static final String[] VERIF_LOG = {"RG9uYXRlQ2FsbGVk", "U3VjY2Vzcw=="};
    public static final String[] GIFT_LIST_URL_HASH = {"aHR0cHM6Ly9yYXcu", "Z2l0aHVidXNlcmNv", "bnRlbnQuY29tLzdy", "cm0vS2lyYVhncmFt", "LUlEcy9tYWluL2dp", "ZnRfbGlzdC5qc29u"};
    public static final String[] REMOTE_CONFIG_URL_HASH = {"aHR0cHM6Ly9yYXcu", "Z2l0aHVidXNlcmNv", "bnRlbnQuY29tLzdy", "cm0vS2lyYVhncmFt", "LUlEcy9tYWluL3Jl", "bW90ZV9jb25maWcu", "anNvbg=="};
    public static final String[] REMOTE_CONFIG_CDN_URL_HASH = {"aHR0cHM6Ly9jZG4u", "anNkZWxpdnIubmV0", "L2doLzdycm0vS2ly", "YVhncmFtLUlEc0Bt", "YWluL3JlbW90ZV9j", "b25maWcuanNvbg=="};

    private static JSONObject readPolicy() {
        try { return new JSONObject(BuildConfig.KIRAX_INTEGRITY_POLICY); }
        catch (Exception error) { throw new IllegalStateException("Invalid KiraXgram integrity policy configuration", error); }
    }
    private static String[] policy(String key) {
        String value = POLICY.optString(key, "");
        if (value.trim().isEmpty()) throw new IllegalStateException("Missing KiraXgram integrity policy field: " + key);
        return new String[]{value};
    }
    public int getAppID() {
        if (BuildConfig.KIRAX_TELEGRAM_API_ID <= 0) throw new IllegalStateException("Configure your own KIRAX_TELEGRAM_API_ID");
        return BuildConfig.KIRAX_TELEGRAM_API_ID;
    }
    public String getAppHash() {
        if (!BuildConfig.KIRAX_TELEGRAM_API_HASH.matches("[a-fA-F0-9]{32}")) throw new IllegalStateException("Configure your own KIRAX_TELEGRAM_API_HASH");
        return BuildConfig.KIRAX_TELEGRAM_API_HASH;
    }

    private volatile List<String[]> countryRows;
    private List<String[]> countries() {
        List<String[]> cached = countryRows;
        if (cached != null) return cached;
        synchronized (this) {
            if (countryRows != null) return countryRows;
            ArrayList<String[]> loaded = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    ApplicationLoader.applicationContext.getAssets().open("countries.txt"), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] row = line.split(";", -1);
                    if (row.length >= 3) loaded.add(row);
                }
            } catch (Exception error) { FileLog.e(error); }
            countryRows = Collections.unmodifiableList(loaded);
            return countryRows;
        }
    }
    public CountrySelectActivity.Country getCountry(String phone) {
        String[] row = ExtraCountryResolver.resolve(phone, countries());
        if (row == null) return null;
        CountrySelectActivity.Country country = new CountrySelectActivity.Country();
        country.code = row[0]; country.shortname = row[1]; country.defaultName = row[2];
        String localized = LocaleController.getCountryName(row[1]);
        country.name = localized == null || localized.isEmpty() ? row[2] : localized;
        return country;
    }
    public StringBuilder getCountryByPhone(BaseFragment fragment, TLRPC.User user) {
        return getCountryByPhone(fragment, user, false);
    }
    public StringBuilder getCountryByPhone(BaseFragment fragment, TLRPC.User user, boolean hideCountry) {
        StringBuilder result = new StringBuilder();
        if (hideCountry || user == null || fragment == null) return result;
        TLRPC.PeerSettings settings = fragment.getMessagesController().getPeerSettings(user.id);
        String iso = settings == null ? null : settings.phone_country;
        if (iso == null || iso.isEmpty()) {
            CountrySelectActivity.Country country = getCountry(user.phone);
            if (country != null) iso = country.shortname;
        }
        if (iso != null && !iso.isEmpty()) result.append(" • ").append(LocaleController.getCountryWithFlag(iso, 12));
        return result;
    }
    public StringBuilder getProfileDC(BaseFragment fragment, TLRPC.User user, TLRPC.Chat chat) {
        int dc = chat != null && chat.photo != null ? chat.photo.dc_id : 0;
        if (dc <= 0 && user != null) {
            dc = user.photo == null ? 0 : user.photo.dc_id;
            if (dc <= 0) {
                TLRPC.UserFull full = MessagesController.getInstance(UserConfig.selectedAccount).getUserFull(user.id);
                if (full != null) {
                    if (full.profile_photo != null) dc = full.profile_photo.dc_id;
                    if (dc <= 0 && full.personal_photo != null) dc = full.personal_photo.dc_id;
                    if (dc <= 0 && full.fallback_photo != null) dc = full.fallback_photo.dc_id;
                }
            }
        }
        StringBuilder result = new StringBuilder("DC: ");
        if (dc > 0) result.append(dc).append(", ").append(CGResourcesHelper.INSTANCE.getDCName(dc))
                .append(", ").append(CGResourcesHelper.INSTANCE.getDCGeo(dc));
        else result.append(LocaleController.getString(R.string.NumberUnknown));
        if (user != null && user.phone == null) result.append(getCountryByPhone(fragment, user));
        return result;
    }
    public CharSequence getRegistrationDate(BaseFragment fragment, long userId, long chatId) {
        if (fragment == null) return "";
        if (chatId != 0) {
            TLRPC.Chat chat = fragment.getMessagesController().getChat(chatId);
            if (chat != null) return AndroidUtilities.replaceTags(LocaleController.formatString(
                    ChatObject.isInChat(chat) ? R.string.CG_JoinedDate : R.string.CG_CreatedDate,
                    chat.title, LocaleController.formatDateChat(chat.date, true)));
        }
        TLRPC.PeerSettings settings = fragment.getMessagesController().getPeerSettings(userId);
        return UserHelper.getUserTime(userId, settings == null ? null : settings.registration_month);
    }
    public void addBirthdayToCalendar(Activity activity, long userId) {
        UserHelper.addBirthdayEvent(activity, userId);
    }
}
