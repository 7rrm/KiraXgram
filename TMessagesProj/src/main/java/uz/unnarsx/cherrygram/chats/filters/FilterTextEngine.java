/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.filters;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure UTF-16 text operations recovered from APK pp6 (Cherrygram 11.7.0). */
final class FilterTextEngine {
    private static final Pattern PHRASE = Pattern.compile("\\(([^)]+)\\)");
    private static final Pattern SPLIT = Pattern.compile("[,;\\s]+");
    private static final String FROM = "a@bcçdeёéfghi1!jklmno0pqrs$t7uvwxyz3";
    private static final String TO = "аабссдееефгхииижклмнооркрссттуввхузз";

    static String normalize(String text, boolean transliterate) {
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = Character.toLowerCase(text.charAt(i));
            int index = transliterate ? FROM.indexOf(c) : -1;
            result.append(index < 0 ? c : TO.charAt(index));
        }
        return result.toString();
    }

    private static String trim(String value) {
        int start = 0, end = value.length();
        while (start < end && space(value.charAt(start))) start++;
        while (end > start && space(value.charAt(end - 1))) end--;
        return value.substring(start, end);
    }

    private static boolean space(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    static List<String> tokens(String input, boolean transliterate) {
        List<String> phrases = new ArrayList<>();
        Matcher matcher = PHRASE.matcher(input);
        while (matcher.find()) phrases.add(trim(matcher.group(1)));
        List<String> all = new ArrayList<>();
        for (String token : SPLIT.split(matcher.replaceAll(""), -1)) all.add(trim(token));
        all.addAll(phrases);
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String value : all) if (!value.isEmpty()) unique.add(normalize(value, false));
        if (!transliterate) return new ArrayList<>(unique);
        LinkedHashSet<String> converted = new LinkedHashSet<>();
        for (String value : unique) converted.add(normalize(value, true));
        return new ArrayList<>(converted);
    }

    static List<int[]> ranges(String text, List<String> tokens, boolean transliterate, boolean exact) {
        String normalized = normalize(text, transliterate);
        List<int[]> result = new ArrayList<>();
        for (String token : tokens) {
            for (int at = normalized.indexOf(token); at >= 0; at = normalized.indexOf(token, at + 1)) {
                int start = at, end = at + token.length();
                if (exact) {
                    if ((start > 0 && Character.isLetterOrDigit(normalized.charAt(start - 1))) ||
                        (end < normalized.length() && Character.isLetterOrDigit(normalized.charAt(end)))) continue;
                } else {
                    while (start > 0 && Character.isLetterOrDigit(normalized.charAt(start - 1))) start--;
                    while (end < normalized.length() && Character.isLetterOrDigit(normalized.charAt(end))) end++;
                }
                result.add(new int[]{start, end});
            }
        }
        return result;
    }

    static List<int[]> merge(List<int[]> input) {
        List<int[]> sorted = new ArrayList<>(input);
        sorted.sort(Comparator.comparingInt(pair -> pair[0]));
        List<int[]> result = new ArrayList<>();
        for (int[] range : sorted) {
            if (result.isEmpty() || range[0] > result.get(result.size() - 1)[1]) result.add(range.clone());
            else {
                int[] previous = result.get(result.size() - 1);
                previous[1] = Math.max(previous[1], range[1]);
            }
        }
        return result;
    }
}
