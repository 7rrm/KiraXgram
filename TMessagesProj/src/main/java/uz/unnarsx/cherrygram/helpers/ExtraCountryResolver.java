/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction from lk0. GPL-3.0-or-later; see ADDITIONAL_TERMS.md.
 */
package uz.unnarsx.cherrygram.helpers;

import java.util.List;

/** Pure country-row selection recovered from APK lk0.љ(String).
 * Rows are countries.txt columns: calling code, ISO code, default name.
 */
public final class ExtraCountryResolver {
    private ExtraCountryResolver() {}

    public static String[] resolve(String phone, List<String[]> rows) {
        if (phone == null || rows == null) return null;
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < phone.length(); i++) {
            char c = phone.charAt(i);
            if (Character.isDigit(c)) digits.append(c);
        }
        if (digits.length() == 0) return null;
        String number = digits.toString();
        String prefix = null;
        for (String[] row : rows) {
            if (row == null || row.length < 3 || row[0].isEmpty()) continue;
            if (number.startsWith(row[0]) && (prefix == null || row[0].length() > prefix.length())) prefix = row[0];
        }
        if (prefix == null) return null;
        String rest = number.substring(prefix.length());
        String preferred = null;
        switch (prefix) {
            case "1": preferred = "US"; break;
            case "7": preferred = !rest.isEmpty() && (rest.charAt(0) == '6' || rest.charAt(0) == '7') ? "KZ" : "RU"; break;
            case "599": preferred = rest.startsWith("9") ? "CW" : "BQ"; break;
        }
        String[] first = null;
        for (String[] row : rows) {
            if (row == null || row.length < 3 || !prefix.equals(row[0])) continue;
            if (first == null) first = row;
            if (row[1].equals(preferred)) return row;
        }
        return first;
    }
}
