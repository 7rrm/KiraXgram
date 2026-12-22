package uz.unnarsx.cherrygram.selfdestruct;

/**
 * Per-operation ordering only. Callers must independently verify entitlement,
 * destination persistence and the outcome of the burn request. No network or
 * file operations, retries, or message changes are performed here.
 */
public final class X5SaveBurnState {
    public enum State {
        NEW, SAVING, SAVE_FAILED, SAVE_UNCONFIRMED, SAVED,
        BURN_REQUESTING, BURN_FAILED, BURN_REQUESTED
    }

    private State state = State.NEW;

    public synchronized State state() { return state; }

    public synchronized boolean beginSave() {
        if (state != State.NEW) return false;
        state = State.SAVING;
        return true;
    }

    public synchronized boolean saveConfirmed() {
        if (state != State.SAVING) return false;
        state = State.SAVED;
        return true;
    }

    public synchronized boolean saveFailed() {
        if (state != State.SAVING) return false;
        state = State.SAVE_FAILED;
        return true;
    }

    /** An unknown outcome is not a failure and must not trigger an automatic retry. */
    public synchronized boolean saveUnconfirmed() {
        if (state != State.SAVING) return false;
        state = State.SAVE_UNCONFIRMED;
        return true;
    }

    public synchronized boolean beginBurn() {
        if (state != State.SAVED) return false;
        state = State.BURN_REQUESTING;
        return true;
    }

    public synchronized boolean burnRequestFailed() {
        if (state != State.BURN_REQUESTING) return false;
        state = State.BURN_FAILED;
        return true;
    }

    /** Means only that the request was issued, never that final deletion was verified. */
    public synchronized boolean burnRequested() {
        if (state != State.BURN_REQUESTING) return false;
        state = State.BURN_REQUESTED;
        return true;
    }
}
