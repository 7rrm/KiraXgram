package com.tele.auravpn;

/**
 * Watches the tunnel's traffic counters and decides when a fresh end-to-end
 * check is due: after a silence while downloads were expected, or when the
 * device has been idle for a long while (e.g. overnight).
 */
public final class HealthMonitor {
    /** How often traffic is sampled, in ms. */
    public static final long SAMPLE_MS = 3000L;
    /** Silence tolerated before asking again, in ms. */
    public static final long UNANSWERED_MS = 5000L;
    /** Minimum gap between two triggered checks, in ms. */
    public static final long ASK_AGAIN_MS = 15000L;
    /** Interactive idle tolerated before asking again, in ms. */
    public static final long IDLE_INTERACTIVE_MS = 60000L;
    /** Asleep idle tolerated before asking again, in ms. */
    public static final long IDLE_ASLEEP_MS = 900000L;

    private final LongClock clock;
    private long askedAt = Long.MIN_VALUE;
    private long lastActivity = Long.MIN_VALUE;
    private boolean proven;

    public HealthMonitor(LongClock clock) {
        this.clock = clock;
    }

    public interface LongClock {
        long now();
    }

    public void proven() {
        this.proven = true;
        long now = this.clock.now();
        this.lastActivity = now;
        this.askedAt = Long.MIN_VALUE;
    }

    public void markDownload() {
        this.lastActivity = this.clock.now();
    }

    /**
     * @return true when a (further) end-to-end check is due.
     */
    public boolean sample(long up, long down, boolean interactive) {
        long now = this.clock.now();
        if (down > 0) {
            this.proven = true;
            this.lastActivity = now;
            return false;
        }
        if (!this.proven) {
            return false;
        }
        if (now - this.askedAt < ASK_AGAIN_MS) {
            return false;
        }
        if (now - this.lastActivity >= UNANSWERED_MS) {
            this.askedAt = now;
            return true;
        }
        long idleLimit = interactive ? IDLE_INTERACTIVE_MS : IDLE_ASLEEP_MS;
        if (now - this.lastActivity >= idleLimit) {
            this.askedAt = now;
            return true;
        }
        return false;
    }
}
