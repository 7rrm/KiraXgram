/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

// The upstream additional terms are preserved in third_party/exteragram/ADDITIONAL_TERMS.md.

package uz.unnarsx.cherrygram.pillstack;

import androidx.annotation.NonNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.telegram.PhoneFormat.CallingCodeInfo;
import org.telegram.PhoneFormat.PhoneFormat;
import org.telegram.messenger.UserConfig;
import java.util.Currency;

import org.telegram.messenger.CacheFetcher;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class ExchangeRates {
    private static final okhttp3.OkHttpClient HTTP = new okhttp3.OkHttpClient();

    public static final String USD = "USD";
    public static final String EUR = "EUR";
    public static final String RUB = "RUB";
    public static final String GBP = "GBP";
    public static final String KZT = "KZT";
    public static final String TRY = "TRY";
    public static final String UAH = "UAH";
    public static final String PLN = "PLN";
    public static final String AED = "AED";
    public static final String CNY = "CNY";
    public static final String JPY = "JPY";
    public static final String BYN = "BYN";
    public static final String ILS = "ILS";
    public static final String CZK = "CZK";
    public static final String INR = "INR";
    public static final String GRAM = "TON";
    public static final String BTC = "BTC";
    public static final String ETH = "ETH";
    public static final String SOL = "SOL";
    public static final String USDT = "USDT";

    public static final List<String> FIAT_CURRENCIES = Collections.unmodifiableList(Arrays.asList(
            AED, "AFN", "ALL", "AMD", "AOA", "ARS", "AUD", "AWG", "AZN", "BAM", "BBD", "BDT", "BHD", "BIF",
            "BMD", "BND", "BOB", "BRL", "BSD", "BTN", "BWP", BYN, "BZD", "CAD", "CDF", "CHF", "CLP", CNY,
            "COP", "CRC", "CUP", "CVE", CZK, "DJF", "DKK", "DOP", "DZD", "EGP", "ETB", EUR, "FJD", "FKP", GBP,
            "GEL", "GHS", "GIP", "GMD", "GNF", "GTQ", "GYD", "HKD", "HNL", "HTG", "HUF", "IDR", ILS, INR,
            "IQD", "IRR", "ISK", "JMD", "JOD", JPY, "KES", "KGS", "KHR", "KMF", "KRW", "KWD", "KYD", KZT,
            "LAK", "LBP", "LKR", "LRD", "LSL", "LYD", "MAD", "MDL", "MGA", "MKD", "MMK", "MNT", "MOP", "MRU",
            "MUR", "MVR", "MWK", "MXN", "MYR", "MZN", "NAD", "NGN", "NIO", "NOK", "NPR", "NZD", "OMR", "PAB",
            "PEN", "PGK", "PHP", "PKR", PLN, "PYG", "QAR", "RON", "RSD", RUB, "RWF", "SAR", "SBD", "SCR",
            "SDG", "SEK", "SGD", "SHP", "SOS", "SRD", "SSP", "SYP", "SZL", "THB", "TJS", "TMT", "TND", "TOP",
            TRY, "TTD", "TWD", "TZS", UAH, "UGX", USD, "UYU", "UZS", "VES", "VND", "VUV", "WST", "XAF", "XCD",
            "XOF", "XPF", "YER", "ZAR", "ZMW"
    ));

    private static final Set<String> CURRENCIES = new HashSet<>(FIAT_CURRENCIES);

    static {
        CURRENCIES.addAll(Arrays.asList(GRAM, BTC, ETH, SOL, USDT));
    }

    private static final int CACHE_TTL = 5 * 60 * 1000;
    private static final String CACHE_KEY = "exchangeRatesCache";
    private static final String TIMESTAMP_KEY = "exchangeRatesTimestamp";

    private static volatile State cacheValue;

    private static final ArrayList<Utilities.Callback4<Boolean, State, Long, Boolean>> pendingRemote = new ArrayList<>();
    private static boolean remoteInFlight;

    public record State(Map<String, BigDecimal> usdRates, long time) {
        // Gson on older minified builds could populate this erased map with Double.
        // Rebuild it using only explicit BigDecimal values, including raw-map callers.
        public State {
            usdRates = ExchangeRateValues.normalize(usdRates);
        }
        public static final DecimalFormat formatter = new DecimalFormat("#.##");

        static {
            formatter.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.ENGLISH));
        }

        public BigDecimal getUsdRate(String currency) {
            if (currency == null) return null;
            return usdRates == null ? null : usdRates.get(normalize(currency));
        }

        public BigDecimal getRate(String from, String to) {
            BigDecimal fromUsd = getUsdRate(from);
            BigDecimal toUsd = getUsdRate(to);
            if (fromUsd == null || toUsd == null || toUsd.signum() == 0) {
                return null;
            }
            return fromUsd.divide(toUsd, 12, RoundingMode.HALF_UP);
        }


    }

    private static final CacheFetcher<Integer, State> fetcher = new CacheFetcher<>(CACHE_TTL) {
        @Override
        protected void getLocal(int currentAccount, Integer arguments, Utilities.Callback2<Long, State> onResult) {
            onResult.run(0L, getCached());
        }

        @Override
        protected void setLocal(int currentAccount, Integer arguments, State data, long hash) {
            if (data == null) {
                return;
            }
            cacheValue = data;
            try {
                X5PillStore.prefs().edit().putString(CACHE_KEY, encodeCachedState(data)).apply();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        @Override
        protected void getRemote(int currentAccount, Integer arguments, long hash, Utilities.Callback4<Boolean, State, Long, Boolean> onResult) {
            synchronized (pendingRemote) {
                pendingRemote.add(onResult);
                if (remoteInFlight) {
                    return;
                }
                remoteInFlight = true;
            }

            Request request = new Request.Builder()
                    .url("https://api.coinbase.com/v2/exchange-rates?currency=" + USD)
                    .build();

            HTTP.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    FileLog.e(e);
                    AndroidUtilities.runOnUIThread(() -> completeRemote(null));
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) {
                    if (!response.isSuccessful()) {
                        response.close();
                        onFailure(call, new IOException("Unexpected code " + response));
                        return;
                    }
                    try (ResponseBody body = response.body()) {
                        State state = parseCoinbaseResponse(body.charStream());
                        AndroidUtilities.runOnUIThread(() -> completeRemote(state));
                    } catch (Exception e) {
                        FileLog.e(e);
                        AndroidUtilities.runOnUIThread(() -> completeRemote(null));
                    }
                }
            });
        }

        @Override
        protected boolean saveLastTimeRequested() {
            return true;
        }

        @Override
        protected long getSavedLastTimeRequested(int hashCode) {
            return X5PillStore.prefs().getLong(TIMESTAMP_KEY, 0);
        }

        @Override
        protected void setSavedLastTimeRequested(int hashCode, long time) {
            X5PillStore.prefs().edit().putLong(TIMESTAMP_KEY, time).apply();
        }
    };

    private static void completeRemote(State state) {
        ArrayList<Utilities.Callback4<Boolean, State, Long, Boolean>> callbacks;
        synchronized (pendingRemote) {
            remoteInFlight = false;
            callbacks = new ArrayList<>(pendingRemote);
            pendingRemote.clear();
        }
        for (Utilities.Callback4<Boolean, State, Long, Boolean> callback : callbacks) {
            if (state == null) {
                callback.run(true, null, 0L, false);
            } else {
                callback.run(false, state, 0L, true);
            }
        }
    }

    public static State getCached() {
        if (cacheValue == null) {
            try {
                String json = X5PillStore.prefs().getString(CACHE_KEY, null);
                if (json != null) {
                    cacheValue = decodeCachedState(json);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return cacheValue;
    }

    public static State peekCached() {
        return cacheValue;
    }

    public static void clearCache() {
        X5PillStore.prefs().edit().putLong(TIMESTAMP_KEY, 0).apply();
        fetcher.forceRequest(0, 0);
    }

    public static List<String> getSupportedCurrencies() {
        return new ArrayList<>(CURRENCIES);
    }

    public static boolean isSupportedCurrency(String currency) {
        return CURRENCIES.contains(normalize(currency));
    }

    public static String getLocalCurrency(int account) {
        String phone = UserConfig.getInstance(account).getClientPhone();
        if (phone == null || phone.isEmpty()) return null;
        String digits = PhoneFormat.stripExceptNumbers(phone);
        CallingCodeInfo info = PhoneFormat.getInstance().findCallingCodeInfo(digits);
        if (info == null || info.countries == null || info.countries.isEmpty()) return null;
        String country = info.countries.get(0);
        String localCountry = Locale.getDefault().getCountry();
        for (String candidate : info.countries) {
            if (localCountry.equalsIgnoreCase(candidate)) { country = candidate; break; }
        }
        if (country == null || country.isEmpty() || country.charAt(0) == '_') return null;
        try {
            String currency = normalize(Currency.getInstance(new Locale("", country.toUpperCase(Locale.ROOT))).getCurrencyCode());
            return CURRENCIES.contains(currency) ? currency : null;
        } catch (Exception e) { return null; }
    }

    public static void fetch(Utilities.Callback<State> callback) {
        if (callback == null) {
            return;
        }
        fetcher.fetch(0, 0, callback);
    }

    /** Reads wire values explicitly: no Gson reflection over a generic Map or record. */
    static State parseCoinbaseResponse(Reader reader) {
        JsonElement root = JsonParser.parseReader(reader);
        if (!root.isJsonObject()) return null;
        JsonElement data = root.getAsJsonObject().get("data");
        if (data == null || !data.isJsonObject()) return null;
        JsonElement rates = data.getAsJsonObject().get("rates");
        if (rates == null || !rates.isJsonObject()) return null;

        Map<String, BigDecimal> usdRates = new HashMap<>();
        usdRates.put(USD, BigDecimal.ONE);
        JsonObject quotes = rates.getAsJsonObject();
        for (String code : CURRENCIES) {
            if (USD.equals(code)) continue;
            BigDecimal quote = decimalFromJson(quotes.get(code));
            if (quote != null && quote.signum() > 0) {
                try {
                    usdRates.put(code, BigDecimal.ONE.divide(quote, 16, RoundingMode.HALF_UP));
                } catch (ArithmeticException invalidQuote) {
                    FileLog.e(invalidQuote);
                }
            }
        }
        return new State(usdRates, System.currentTimeMillis());
    }

    private static BigDecimal decimalFromJson(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) return null;
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isNumber() && !primitive.isString()) return null;
        // getAsString preserves the JSON numeric lexeme rather than first rounding via Double.
        return ExchangeRateValues.decimal(primitive.getAsString());
    }

    /** Stable schema avoids field-name obfuscation and generic type erasure on Android. */
    static String encodeCachedState(State state) {
        JsonObject root = new JsonObject();
        JsonObject rates = new JsonObject();
        for (Map.Entry<String, BigDecimal> entry : state.usdRates().entrySet()) {
            rates.addProperty(entry.getKey(), entry.getValue());
        }
        root.add("usdRates", rates);
        root.addProperty("time", state.time());
        return root.toString();
    }

    /**
     * Old release builds obfuscated the record fields differently per build. Recognize
     * their map by its shape and USD=1 anchor, not by an obfuscated field name. Nothing
     * is removed or rewritten in preferences when a cache is read or cannot be parsed.
     */
    static State decodeCachedState(String json) {
        JsonElement parsed = JsonParser.parseString(json);
        if (!parsed.isJsonObject()) return null;
        JsonObject root = parsed.getAsJsonObject();
        JsonObject rates = null;
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            JsonElement element = entry.getValue();
            if (element == null || !element.isJsonObject()) continue;
            JsonObject candidate = element.getAsJsonObject();
            BigDecimal usd = decimalFromJson(candidate.get(USD));
            if (usd == null || usd.compareTo(BigDecimal.ONE) != 0) continue;
            if (rates != null) return null; // Ambiguous; leave the original cache untouched.
            rates = candidate;
        }
        if (rates == null) return null;
        Map<String, Object> rawRates = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : rates.entrySet()) {
            BigDecimal value = decimalFromJson(entry.getValue());
            if (value != null) rawRates.put(entry.getKey(), value);
        }
        long time = 0;
        JsonElement namedTime = root.get("time");
        if (namedTime != null) {
            time = timestampFromJson(namedTime);
        } else {
            // Legacy State had exactly one non-map field: its update timestamp.
            int timestamps = 0;
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                JsonElement value = entry.getValue();
                if (value != null && value.isJsonPrimitive() && decimalFromJson(value) != null) {
                    timestamps++;
                    time = timestampFromJson(value);
                }
            }
            if (timestamps != 1) time = 0;
        }
        return new State(ExchangeRateValues.normalize(rawRates), time);
    }

    private static long timestampFromJson(JsonElement element) {
        BigDecimal value = decimalFromJson(element);
        if (value == null || value.signum() < 0) return 0;
        try {
            return value.longValueExact();
        } catch (ArithmeticException invalidTimestamp) {
            return 0;
        }
    }

    private static String normalize(String currency) {
        if (currency == null) return "";
        return currency.trim().toUpperCase(Locale.ROOT);
    }
}
