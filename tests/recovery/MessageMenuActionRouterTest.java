package uz.unnarsx.cherrygram.chats.ui;

import java.util.ArrayList;
import java.util.HashMap;

public final class MessageMenuActionRouterTest {
    static int assertions;
    static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }
    static final class Cell { Object delegate; Cell(Object delegate) { this.delegate = delegate; } }
    static final class Host implements MessageMenuActionRouter.Host<Cell, Object> {
        boolean showing, synchronousClose;
        int closes;
        final HashMap<Integer, Cell> cells = new HashMap<>();
        final ArrayList<Runnable> pending = new ArrayList<>();
        final ArrayList<String> events = new ArrayList<>();
        public boolean isMenuShowing() { return showing; }
        public void runAfterMenuClosed(Runnable action) { events.add("queue"); pending.add(action); }
        public void closeMenu() {
            events.add("close"); closes++;
            if (synchronousClose) finish();
        }
        public Cell findCell(int id) { events.add("find:" + id); return cells.get(id); }
        public Object getDelegate(Cell cell) { return cell.delegate; }
        void finish() {
            showing = false;
            ArrayList<Runnable> work = new ArrayList<>(pending); pending.clear();
            for (Runnable action : work) action.run();
        }
    }
    public static void main(String[] args) {
        Host host = new Host(); Object bridge = new Object(), original = new Object(), replacement = new Object();
        Cell first = new Cell(original); host.cells.put(7, first);
        MessageMenuActionRouter<Cell, Object> router = new MessageMenuActionRouter<>(host, bridge);
        ArrayList<Object> calls = new ArrayList<>();
        router.dispatch(7, (cell, delegate) -> { calls.add(cell); calls.add(delegate); });
        check(calls.size() == 2, "no-popup action runs immediately");
        check(calls.get(0) == first, "uses resolved cell");
        check(calls.get(1) == original, "uses current delegate");
        check(host.closes == 0 && host.pending.isEmpty(), "no dismissal without popup");

        host.showing = true; host.events.clear(); calls.clear();
        router.dispatch(7, (cell, delegate) -> { calls.add(cell); calls.add(delegate); });
        check(calls.isEmpty(), "does not invoke while menu is visible");
        check(host.events.size() == 2, "does not resolve stale cell before close");
        check(host.events.get(0).equals("queue") && host.events.get(1).equals("close"), "queues before closing");
        check(host.closes == 1, "requests dismissal once");
        Cell moved = new Cell(replacement); host.cells.put(7, moved); host.finish();
        check(calls.get(0) == moved, "re-resolves moved/recycled cell after dismissal");
        check(calls.get(1) == replacement, "re-resolves replacement delegate");
        check(host.pending.isEmpty(), "host drained action");

        calls.clear(); host.cells.clear();
        router.dispatch(7, (cell, delegate) -> calls.add(cell));
        check(calls.isEmpty(), "removed message is ignored");
        host.cells.put(7, new Cell(null));
        router.dispatch(7, (cell, delegate) -> calls.add(cell));
        check(calls.isEmpty(), "null delegate is ignored");
        host.cells.put(7, new Cell(bridge));
        router.dispatch(7, (cell, delegate) -> calls.add(cell));
        check(calls.isEmpty(), "prevents recursive bridge invocation");

        host.cells.put(7, first); host.showing = true; host.synchronousClose = true; host.events.clear();
        router.dispatch(7, (cell, delegate) -> calls.add(delegate));
        check(calls.size() == 1 && calls.get(0) == original, "synchronous dismissal cannot lose queued action");
        check(host.events.get(0).equals("queue"), "synchronous ordering remains safe");

        calls.clear(); host.synchronousClose = false; host.showing = true;
        router.dispatch(7, (cell, delegate) -> calls.add("one"));
        router.dispatch(7, (cell, delegate) -> calls.add("two"));
        check(calls.isEmpty(), "multiple callbacks stay deferred");
        host.finish();
        check(calls.size() == 2 && calls.get(0).equals("one") && calls.get(1).equals("two"), "preserves owner's FIFO order");
        RuntimeException failure = new RuntimeException("test");
        try {
            router.dispatch(7, (cell, delegate) -> { throw failure; });
            throw new AssertionError("must not swallow delegate exceptions");
        } catch (RuntimeException actual) {
            check(actual == failure, "preserves delegate exception");
        }
        System.out.println("PASS " + assertions + " menu action-routing assertions");
    }
}
