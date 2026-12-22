package uz.unnarsx.cherrygram.pillstack;

import static org.junit.Assert.*;

import com.google.gson.Gson;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class ExchangeRatesTest {
    private static void equalDecimal(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void rawGsonDoubleIsConvertedBeforeRateLookup() {
        Map raw = new Gson().fromJson("{\"USD\":1.0,\"TON\":2.5}", Map.class);
        assertTrue(raw.get("USD") instanceof Double); // Reproduces the Android crash's actual type.
        ExchangeRates.State state = new ExchangeRates.State(raw, 123L);
        assertTrue(state.usdRates().get("USD") instanceof BigDecimal);
        equalDecimal("1", state.getUsdRate("USD"));
        equalDecimal("2.5", state.getRate("TON", "USD"));
    }

    @Test
    public void restoreObfuscatedLegacyFieldsWithoutChangingPrecisionOrTimestamp() {
        String legacy = "{\"㪹\":{\"USD\":1.0,\"IQD\":0.000764123456789123,\"TON\":\"2.50\"},\"ᕐ\":1734600000123}";
        ExchangeRates.State state = ExchangeRates.decodeCachedState(legacy);
        assertNotNull(state);
        assertEquals(1734600000123L, state.time());
        equalDecimal("0.000764123456789123", state.getUsdRate("IQD"));
        equalDecimal("2.50", state.getUsdRate("TON"));
        assertEquals("{\"㪹\":{\"USD\":1.0,\"IQD\":0.000764123456789123,\"TON\":\"2.50\"},\"ᕐ\":1734600000123}", legacy);
    }

    @Test
    public void restoreDifferentObfuscationAndReadableLegacyKeys() {
        ExchangeRates.State randomNames = ExchangeRates.decodeCachedState("{\"renamedMap\":{\"USD\":1,\"TON\":2.5},\"renamedTime\":456}");
        ExchangeRates.State readable = ExchangeRates.decodeCachedState("{\"usdRates\":{\"USD\":1,\"TON\":\"2.5\"},\"time\":456}");
        assertNotNull(randomNames); assertNotNull(readable);
        assertEquals(456L, randomNames.time()); assertEquals(456L, readable.time());
        equalDecimal("2.5", randomNames.getUsdRate("TON"));
        equalDecimal("2.5", readable.getUsdRate("TON"));
    }

    @Test
    public void stableCacheRoundTripAndInvalidEntries() {
        Map<String, BigDecimal> rates = new HashMap<>();
        rates.put("USD", BigDecimal.ONE);
        rates.put("IQD", new BigDecimal("0.000764123456789123456789"));
        ExchangeRates.State original = new ExchangeRates.State(rates, 789L);
        ExchangeRates.State decoded = ExchangeRates.decodeCachedState(ExchangeRates.encodeCachedState(original));
        assertNotNull(decoded); assertEquals(789L, decoded.time());
        equalDecimal("0.000764123456789123456789", decoded.getUsdRate("IQD"));
        ExchangeRates.State mixed = ExchangeRates.decodeCachedState("{\"usdRates\":{\"USD\":1,\"TON\":2.5,\"BAD\":false,\"ZERO\":0},\"time\":5}");
        assertNotNull(mixed); assertNull(mixed.getUsdRate("BAD")); assertNull(mixed.getUsdRate("ZERO"));
    }

    @Test
    public void ambiguousLegacyShapeIsRejectedWithoutGuessing() {
        assertNull(ExchangeRates.decodeCachedState("{\"a\":{\"USD\":1},\"b\":{\"USD\":1},\"c\":100}"));
        assertNull(ExchangeRates.decodeCachedState("{\"a\":{\"TON\":3},\"b\":100}"));
    }

    @Test
    public void coinbaseStringsAndNumericQuotesBothProduceBigDecimalRates() {
        String json = "{\"data\":{\"currency\":\"USD\",\"rates\":{\"TON\":0.5,\"IQD\":\"1300\",\"EUR\":\"bad\",\"GBP\":0}}}";
        ExchangeRates.State state = ExchangeRates.parseCoinbaseResponse(new StringReader(json));
        assertNotNull(state);
        equalDecimal("2", state.getRate("TON", "USD"));
        assertTrue(state.getUsdRate("IQD") instanceof BigDecimal);
        assertTrue(state.getRate("USD", "IQD").subtract(new BigDecimal("1300")).abs().compareTo(new BigDecimal("0.001")) < 0);
        assertNull(state.getUsdRate("EUR")); assertNull(state.getUsdRate("GBP"));
    }
}
