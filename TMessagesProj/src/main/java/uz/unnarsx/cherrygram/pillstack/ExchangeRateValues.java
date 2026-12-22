package uz.unnarsx.cherrygram.pillstack;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Converts untyped legacy rate values before they reach a typed rate map. */
public final class ExchangeRateValues {
    private ExchangeRateValues() {}

    public static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal) return (BigDecimal) value;
        if (!(value instanceof Number) && !(value instanceof CharSequence)) return null;
        String text = value.toString().trim();
        if (text.isEmpty()) return null;
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException invalidNumber) {
            return null;
        }
    }

    public static Map<String, BigDecimal> normalize(Map<?, ?> input) {
        if (input == null || input.isEmpty()) return Collections.emptyMap();
        Map<String, BigDecimal> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : input.entrySet()) {
            if (!(entry.getKey() instanceof String)) continue;
            String key = ((String) entry.getKey()).trim().toUpperCase(Locale.ROOT);
            BigDecimal value = decimal(entry.getValue());
            if (!key.isEmpty() && value != null && value.signum() > 0) result.put(key, value);
        }
        return Collections.unmodifiableMap(result);
    }
}
