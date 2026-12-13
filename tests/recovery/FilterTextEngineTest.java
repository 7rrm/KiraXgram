package uz.unnarsx.cherrygram.chats.filters;
import java.util.*;
public final class FilterTextEngineTest {
    static int assertions;
    static void equal(Object expected, Object actual) {
        assertions++;
        if (!Objects.equals(expected, actual)) throw new AssertionError("expected=" + expected + " actual=" + actual);
    }
    static String ranges(List<int[]> input) {
        StringBuilder result = new StringBuilder();
        for (int[] pair : input) result.append(Arrays.toString(pair));
        return result.toString();
    }
    public static void main(String[] args) {
        equal(Arrays.asList("foo", "bar", "two words"), FilterTextEngine.tokens("foo;BAR,foo (two words)", false));
        equal(Arrays.asList("()"), FilterTextEngine.tokens(" ,;  ()", false));
        equal(Collections.emptyList(), FilterTextEngine.tokens(" ,;  ", false));
        equal(Arrays.asList("مرحبا بالعالم"), FilterTextEngine.tokens("(مرحبا بالعالم)", false));
        equal("[0, 6][7, 10]", ranges(FilterTextEngine.ranges("foobar foo", Arrays.asList("foo"), false, false)));
        equal("[7, 10]", ranges(FilterTextEngine.ranges("foobar foo", Arrays.asList("foo"), false, true)));
        equal("[1, 4]", ranges(FilterTextEngine.ranges("(foo)", Arrays.asList("foo"), false, true)));
        equal("", ranges(FilterTextEngine.ranges("foo1", Arrays.asList("foo"), false, true)));
        equal("[0, 4]", ranges(FilterTextEngine.ranges("aaaa", Arrays.asList("aa"), false, false).subList(0,1)));
        equal("[0, 5][8, 10]", ranges(FilterTextEngine.merge(Arrays.asList(new int[]{3,5},new int[]{0,3},new int[]{8,10},new int[]{1,2}))));
        equal("[3, 6]", ranges(FilterTextEngine.ranges("😀 foo", Arrays.asList("foo"), false, true)));
        equal("[0, 5]", ranges(FilterTextEngine.ranges("مرحبا!", Arrays.asList("مرحبا"), false, true)));
        equal("[0, 4]", ranges(FilterTextEngine.ranges("TEST", Arrays.asList("тест"), true, true)));
        System.out.println("PASS " + assertions + " text-engine assertions");
    }
}
