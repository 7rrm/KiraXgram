package uz.unnarsx.cherrygram.chats.ui;

import java.util.ArrayList;

public final class MessageMenuTodoPolicyTest {
    private static int assertions;
    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        for (boolean forwarded : new boolean[]{false, true}) {
            for (boolean allowed : new boolean[]{false, true}) {
                for (boolean premium : new boolean[]{false, true}) {
                    MessageMenuTodoPolicy.Decision expected = forwarded ? MessageMenuTodoPolicy.Decision.FORWARDED
                            : !allowed ? MessageMenuTodoPolicy.Decision.NOT_ALLOWED
                            : !premium ? MessageMenuTodoPolicy.Decision.PREMIUM_REQUIRED
                            : MessageMenuTodoPolicy.Decision.ALLOWED;
                    check(MessageMenuTodoPolicy.evaluate(forwarded, () -> allowed, () -> premium) == expected,
                            "forwarded/permission/Premium ordering");
                }
            }
        }
        ArrayList<String> calls = new ArrayList<>();
        MessageMenuTodoPolicy.evaluate(true, () -> { calls.add("permission"); return true; },
                () -> { calls.add("premium"); return true; });
        check(calls.isEmpty(), "forwarded message must not reach later checks");
        MessageMenuTodoPolicy.evaluate(false, () -> { calls.add("permission"); return false; },
                () -> { calls.add("premium"); return true; });
        check(calls.size() == 1 && calls.get(0).equals("permission"), "forbidden completion must not query Premium");
        calls.clear();
        MessageMenuTodoPolicy.evaluate(false, () -> { calls.add("permission"); return true; },
                () -> { calls.add("premium"); return false; });
        check(calls.size() == 2 && calls.get(0).equals("permission") && calls.get(1).equals("premium"),
                "permission check precedes Premium check");
        RuntimeException failure = new RuntimeException("permission service error");
        try {
            MessageMenuTodoPolicy.evaluate(false, () -> { throw failure; }, () -> true);
            throw new AssertionError("must not turn permission failures into allow");
        } catch (RuntimeException actual) {
            check(actual == failure, "does not silently allow on exception");
        }
        System.out.println("PASS " + assertions + " todo permission-policy assertions");
    }
}
