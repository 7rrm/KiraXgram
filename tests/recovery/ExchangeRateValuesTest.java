package uz.unnarsx.cherrygram.pillstack;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class ExchangeRateValuesTest {
    public static void main(String[] args) {
        Map<String, Object> raw = new HashMap<>();
        raw.put("USD", Double.valueOf(1.0));
        raw.put("ton", Double.valueOf(2.5));
        raw.put("IQD", "0.000764123456789123456789");
        raw.put("BAD", Boolean.TRUE);
        raw.put("ZERO", 0);
        Map<String, BigDecimal> typed = ExchangeRateValues.normalize(raw);
        if (!(raw.get("USD") instanceof Double)) throw new AssertionError("fixture is not Double");
        if (!(typed.get("USD") instanceof BigDecimal)) throw new AssertionError("Double not normalized");
        if (typed.get("TON").compareTo(new BigDecimal("2.5")) != 0) throw new AssertionError("TON");
        if (typed.get("IQD").compareTo(new BigDecimal("0.000764123456789123456789")) != 0) throw new AssertionError("precision");
        if (typed.containsKey("BAD") || typed.containsKey("ZERO")) throw new AssertionError("invalid values");
        if (!(raw.get("USD") instanceof Double)) throw new AssertionError("input modified");
        System.out.println("PASS 6 exchange-rate type and precision assertions");
    }
}
