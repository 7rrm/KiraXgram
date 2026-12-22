package uz.unnarsx.cherrygram.selfdestruct;

public final class X5SaveBurnStateTest {
    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }
    public static void main(String[] args) {
        X5SaveBurnState failed = new X5SaveBurnState();
        check(!failed.beginBurn(), "must not burn before saving");
        check(failed.beginSave(), "begin saving");
        check(!failed.beginSave(), "duplicate start");
        check(failed.saveFailed(), "save failed");
        check(!failed.saveConfirmed() && !failed.beginBurn() && !failed.beginSave(), "failure terminal");

        X5SaveBurnState unknown = new X5SaveBurnState();
        check(unknown.beginSave() && unknown.saveUnconfirmed(), "unknown save");
        check(!unknown.beginBurn() && !unknown.beginSave(), "unknown must not burn or retry");

        X5SaveBurnState success = new X5SaveBurnState();
        check(success.beginSave() && success.saveConfirmed(), "confirmed save");
        check(success.beginBurn(), "request burn after confirmed save");
        check(!success.beginBurn() && !success.beginSave(), "no duplicate actions");
        check(success.burnRequested(), "request issued");
        check(success.state() == X5SaveBurnState.State.BURN_REQUESTED, "not final deletion");
        check(!success.burnRequestFailed() && !success.burnRequested(), "terminal result");

        X5SaveBurnState burnFailure = new X5SaveBurnState();
        check(burnFailure.beginSave() && burnFailure.saveConfirmed() && burnFailure.beginBurn()
                && burnFailure.burnRequestFailed(), "separate burn failure");
        check(!burnFailure.beginBurn() && !burnFailure.beginSave(), "no implicit retry");

        X5SaveBurnState concurrent = new X5SaveBurnState();
        java.util.concurrent.atomic.AtomicInteger accepted = new java.util.concurrent.atomic.AtomicInteger();
        java.util.List<Thread> workers = new java.util.ArrayList<>();
        for (int i = 0; i < 32; i++) {
            Thread worker = new Thread(() -> { if (concurrent.beginSave()) accepted.incrementAndGet(); });
            workers.add(worker);
            worker.start();
        }
        for (Thread worker : workers) {
            try { worker.join(); } catch (InterruptedException error) { throw new AssertionError(error); }
        }
        check(accepted.get() == 1, "only one concurrent save can start");
        System.out.println("X5SaveBurnStateTest passed");
    }
}
