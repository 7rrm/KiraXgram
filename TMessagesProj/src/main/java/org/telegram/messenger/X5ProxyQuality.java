/*
 * Transplanted VERBATIM from the Aura APK the user asked to be matched
 * (/home/user/inspect/aura), decompiled with jadx; class names carry an X5 prefix and nothing else
 * is rewritten but the four lines marked below. Package stays org.telegram.messenger — the class
 * has always lived there in Aura, and every unqualified reference in it (AndroidUtilities,
 * SharedConfig, Utilities, NotificationCenter, VoIPService, StarsController) resolves here too.
 *
 * Source classes: org.telegram.messenger.ProxyQuality (aura sel/sources, 427 lines)
 * Adaptations, each with its proof:
 *   UpdateReminder.TWO_HOURS -> TWO_HOURS_MS = 7_200_000 (dx/ProxyQuality.java:389 keeps the number)
 * Behaviour changed on purpose, because the user asked for it switched off by default:
 *   isEnabled() reads its preference with a default of FALSE (Aura ships it TRUE).
 *   The preference files are "x5_auto_proxy" / "x5_auto_proxy_lists", so no state of any other app
 *   can be picked up, and a manual proxy is still never touched: updateRouteFlag() clears the
 *   route as soon as SharedConfig.isProxyEnabled() (line 373 in Aura's controller).
 *
 * License: Aura's AutoProxy descends from Telegram (GPL-2.0) and the MTProto proxy code it calls;
 * recorded in THIRD_PARTY_LICENSES.md along with hiddify-core (GPL-3.0) and sing-box.
 */
package org.telegram.messenger;


/* loaded from: /home/user/inspect/aura/seldex/classes10.dex */
public final class X5ProxyQuality {

    /**
     * Nekogram's {@code UpdateReminder.TWO_HOURS}, inlined by R8. The second decompilation of
     * the same class (dx/ProxyQuality.java:389) keeps the number: 7200000 ms. Named here because
     * this fork has no tw.nekomimi package.
     */
    private static final long TWO_HOURS_MS = 7_200_000L;
    static final int BETTER_ROW = 3;
    static final int BETTER_WHEN_DEGRADED = 8;
    static final int CLEARLY_BETTER = 15;
    private static final int DEGRADED_DROP = 20;
    private static final int DEGRADED_FLOOR = 40;
    public static final long MIN_HOLD_MS = 600000;

    public enum Move {
        STAY,
        RECHECK,
        MOVE,
        SEARCH
    }

    static double clamp(double v) {
        if (v < 0.0d) {
            return 0.0d;
        }
        if (v > 1.0d) {
            return 1.0d;
        }
        return v;
    }

    private X5ProxyQuality() {
    }

    public static final class Weights {
        final double jitter;
        final double latency;
        final double reconnect;
        final double stability;
        final double success;
        final double throughput;
        public static final Weights BALANCED = new Weights(30.0d, 20.0d, 20.0d, 15.0d, 10.0d, 5.0d);
        public static final Weights STABLE = new Weights(45.0d, 10.0d, 10.0d, 20.0d, 10.0d, 5.0d);
        public static final Weights FAST = new Weights(15.0d, 25.0d, 35.0d, 10.0d, 10.0d, 5.0d);

        public Weights(double stability, double latency, double throughput, double success, double jitter, double reconnect) {
            this.stability = stability;
            this.latency = latency;
            this.throughput = throughput;
            this.success = success;
            this.jitter = jitter;
            this.reconnect = reconnect;
        }
    }

    public static final class Score {
        public final int coverage;
        public final int value;

        Score(int value, int coverage) {
            this.value = value;
            this.coverage = coverage;
        }

        public double rank() {
            int i = this.value;
            if (i < 0) {
                return -1000.0d;
            }
            return i - ((100 - this.coverage) * 0.2d);
        }
    }

    public static final class Stats {
        static final int HISTORY = 32;
        double answered;
        double asked;
        int downN;
        double drops;
        int failRow;
        int history;
        int historySize;
        int jitterN;
        long lastCheck;
        long lastOk;
        double onlineMs;
        double reconnects;
        double reconnectsOk;
        int rttN;
        int upN;
        String lastReason = "";
        double rtt = -1.0d;
        double jitter = -1.0d;
        double setup = -1.0d;
        double down = -1.0d;
        double up = -1.0d;
        double usual = -1.0d;

        public double successRate() {
            if (this.historySize == 0) {
                return -1.0d;
            }
            return Integer.bitCount(this.history & mask()) / this.historySize;
        }

        private int mask() {
            int i = this.historySize;
            if (i >= 32) {
                return -1;
            }
            return (1 << i) - 1;
        }

        public boolean[] results() {
            boolean[] zArr = new boolean[this.historySize];
            int i = 0;
            while (true) {
                int i2 = this.historySize;
                if (i >= i2) {
                    return zArr;
                }
                int i3 = (i2 - 1) - i;
                boolean z = true;
                if (((this.history >> i) & 1) == 0) {
                    z = false;
                }
                zArr[i3] = z;
                i++;
            }
        }

        private void push(boolean z) {
            this.history = (z ? 1 : 0) | (this.history << 1);
            this.historySize = Math.min(32, this.historySize + 1);
        }

        public void onCheck(X5MtProxyProbe.Result r, long now) {
            this.lastCheck = now;
            push(r.ok());
            if (!r.ok()) {
                this.failRow++;
                this.lastReason = r.reason.name();
                return;
            }
            this.failRow = 0;
            this.lastOk = now;
            this.asked = (this.asked * 0.9d) + r.asked;
            this.answered = (this.answered * 0.9d) + r.answered;
            if (r.rttMs >= 0) {
                double d = this.rtt;
                double d2 = r.rttMs;
                int i = this.rttN;
                this.rttN = i + 1;
                this.rtt = mix(d, d2, i);
            } else if (this.rttN == 0 && r.firstAnswerMs >= 0) {
                this.rtt = r.firstAnswerMs;
            }
            if (r.jitterMs >= 0) {
                double d3 = this.jitter;
                double d4 = r.jitterMs;
                int i2 = this.jitterN;
                this.jitterN = i2 + 1;
                this.jitter = mix(d3, d4, i2);
            }
            if (r.setupMs() >= 0) {
                this.setup = mix(this.setup, r.setupMs(), this.historySize - 1);
            }
        }

        public void onRealFailure(String reason, long now) {
            this.lastCheck = now;
            push(false);
            this.failRow++;
            this.lastReason = reason;
        }

        public void onRealSuccess(long now) {
            push(true);
            this.failRow = 0;
            this.lastOk = now;
        }

        public void onDownload(double kbps) {
            double d = this.down;
            int i = this.downN;
            this.downN = i + 1;
            this.down = mix(d, kbps, i);
        }

        public void onUpload(double kbps) {
            double d = this.up;
            int i = this.upN;
            this.upN = i + 1;
            this.up = mix(d, kbps, i);
        }

        public void onOnline(long ms) {
            double d = this.onlineMs + ms;
            this.onlineMs = d;
            if (d > 4.32E7d) {
                this.onlineMs = d / 2.0d;
                this.drops /= 2.0d;
            }
        }

        public void onDrop() {
            this.drops += 1.0d;
        }

        public void onReconnect(boolean z) {
            this.reconnects = (this.reconnects * 0.9d) + 1.0d;
            this.reconnectsOk = (this.reconnectsOk * 0.9d) + (z ? 1.0d : 0.0d);
        }

        private static double mix(double old, double value, int n) {
            return (old < 0.0d || n <= 0) ? value : old + ((value - old) * Math.max(0.3d, 1.0d / (n + 1)));
        }

        void settle(Weights w) {
            int i = score(w).value;
            if (i >= 0) {
                double d = this.usual;
                this.usual = d < 0.0d ? i : d + ((i - d) * 0.08d);
            }
        }

        public Score score(Weights w) {
            double d;
            double d2;
            double d3;
            double d4;
            double d5;
            double scale;
            double d6;
            double d7;
            double d8;
            double d9 = this.onlineMs / 3600000.0d;
            int i = 1;
            double d10 = 0.0d;
            while (true) {
                double d11 = 1.0d;
                if (i >= this.historySize) {
                    break;
                }
                int i2 = this.history;
                if (((i2 >> i) & 1) == ((i2 >> (i - 1)) & 1)) {
                    d11 = 0.0d;
                }
                d10 += d11;
                i++;
            }
            double clamp = X5ProxyQuality.clamp(1.0d - ((this.drops / Math.max(d9, 0.25d)) / 6.0d));
            double min = Math.min(1.0d, d9);
            double clamp2 = this.historySize < 2 ? 0.0d : X5ProxyQuality.clamp(1.0d - ((d10 * 2.0d) / (this.historySize - 1))) * successRate();
            int i3 = this.historySize;
            double min2 = i3 < 3 ? 0.0d : Math.min(1.0d, i3 / 8.0d) * 0.6d;
            double d12 = w.stability + 0.0d;
            double d13 = min + min2;
            if (d13 > 0.0d) {
                double min3 = Math.min(1.0d, d13);
                d2 = (w.stability * min3) + 0.0d;
                d = (((w.stability * min3) * ((clamp * min) + (clamp2 * min2))) / d13) + 0.0d;
            } else {
                d = 0.0d;
                d2 = 0.0d;
            }
            double d14 = d12 + w.latency;
            if (this.rtt >= 0.0d) {
                d4 = 0.2d;
                d5 = 0.8d;
                double min4 = Math.min(1.0d, Math.max(0.5d, this.rttN) / 3.0d);
                double scale2 = X5ProxyQuality.scale(this.rtt, 1500.0d, 60.0d);
                d3 = 3.0d;
                double d15 = this.setup;
                if (d15 >= 0.0d) {
                    scale2 = (scale2 * 0.8d) + (X5ProxyQuality.scale(d15, 5000.0d, 200.0d) * 0.2d);
                }
                d2 += w.latency * min4;
                d += w.latency * min4 * scale2;
            } else {
                d3 = 3.0d;
                d4 = 0.2d;
                d5 = 0.8d;
            }
            double d16 = d14 + w.throughput;
            if (this.down >= 0.0d || this.up >= 0.0d) {
                double min5 = Math.min(1.0d, (this.downN + this.upN) / d3);
                double d17 = this.down;
                double d18 = this.up;
                // Reassembled from the dump (inspect/aura/dx/ProxyQuality.java:285-305), which carried
                // jadx's three-into-one register merge: it declared d6/d7/d8 in two branches and then
                // fell through to `scale(d8, d6, d7)` from the third branch too - where those variables
                // were never written, and where the last two statements had already been executed. That
                // fall-through is an artifact (it counts throughput twice); the original is one scale
                // per case. Same constants, same weights, one application.
                double bwScale;
                if (d17 < 0.0d) {
                    bwScale = X5ProxyQuality.scale(d18, 20.0d, 1500.0d);
                } else if (d18 < 0.0d) {
                    bwScale = X5ProxyQuality.scale(d17, 40.0d, 3000.0d);
                } else {
                    bwScale = (X5ProxyQuality.scale(d17, 40.0d, 3000.0d) * d5)
                            + (X5ProxyQuality.scale(this.up, 20.0d, 1500.0d) * d4);
                }
                d2 += w.throughput * min5;
                d += w.throughput * min5 * bwScale;
            }
            double d19 = d16 + w.success;
            int i4 = this.historySize;
            if (i4 > 0) {
                double min6 = Math.min(1.0d, i4 / 5.0d);
                d2 += w.success * min6;
                d += w.success * min6 * successRate();
            }
            double d20 = d19 + w.jitter;
            if (this.jitter >= 0.0d) {
                double min7 = Math.min(1.0d, this.jitterN / d3);
                double d21 = this.asked;
                double d22 = d21 > 0.0d ? 1.0d - (this.answered / d21) : 0.0d;
                d2 += w.jitter * min7;
                d += w.jitter * min7 * ((X5ProxyQuality.clamp(1.0d - (this.jitter / 250.0d)) * 0.5d) + (X5ProxyQuality.clamp(1.0d - (d22 * 4.0d)) * 0.5d));
            }
            double d23 = d20 + w.reconnect;
            double d24 = this.reconnects;
            if (d24 > 0.0d) {
                double min8 = Math.min(1.0d, d24 / 2.0d);
                d2 += w.reconnect * min8;
                d += ((w.reconnect * min8) * this.reconnectsOk) / this.reconnects;
            }
            if (d2 <= 0.0d || d23 <= 0.0d) {
                return new Score(-1, 0);
            }
            return new Score((int) Math.round((d * 100.0d) / d2), (int) Math.round((d2 * 100.0d) / d23));
        }

        String pack() {
            return this.history + "," + this.historySize + "," + this.failRow + "," + this.lastCheck + "," + this.lastOk + "," + this.lastReason + "," + r(this.rtt) + "," + r(this.jitter) + "," + r(this.setup) + "," + this.rttN + "," + this.jitterN + "," + r(this.asked) + "," + r(this.answered) + "," + r(this.down) + "," + r(this.up) + "," + this.downN + "," + this.upN + "," + r(this.reconnects) + "," + r(this.reconnectsOk) + "," + r(this.onlineMs) + "," + r(this.drops) + "," + r(this.usual);
        }

        static Stats unpack(String line) {
            String[] split = line.split(",", -1);
            if (split.length != 22) {
                return new Stats();
            }
            try {
                Stats stats = new Stats();
                stats.history = Integer.parseInt(split[0]);
                stats.historySize = Math.max(0, Math.min(32, Integer.parseInt(split[1])));
                stats.failRow = Integer.parseInt(split[2]);
                stats.lastCheck = Long.parseLong(split[3]);
                stats.lastOk = Long.parseLong(split[4]);
                stats.lastReason = split[5];
                stats.rtt = Double.parseDouble(split[6]);
                stats.jitter = Double.parseDouble(split[7]);
                stats.setup = Double.parseDouble(split[8]);
                stats.rttN = Integer.parseInt(split[9]);
                stats.jitterN = Integer.parseInt(split[10]);
                stats.asked = Double.parseDouble(split[11]);
                stats.answered = Double.parseDouble(split[12]);
                stats.down = Double.parseDouble(split[13]);
                stats.up = Double.parseDouble(split[14]);
                stats.downN = Integer.parseInt(split[15]);
                stats.upN = Integer.parseInt(split[16]);
                stats.reconnects = Double.parseDouble(split[17]);
                stats.reconnectsOk = Double.parseDouble(split[18]);
                stats.onlineMs = Double.parseDouble(split[19]);
                stats.drops = Double.parseDouble(split[20]);
                stats.usual = Double.parseDouble(split[21]);
                return stats;
            } catch (NumberFormatException unused) {
                return new Stats();
            }
        }

        private static double r(double v) {
            return Math.round(v * 100.0d) / 100.0d;
        }
    }

    public static boolean isDegraded(Score now, double usual) {
        if (now.value < 0) {
            return false;
        }
        if (now.value >= 40) {
            return usual >= 0.0d && ((double) now.value) < usual - 20.0d;
        }
        return true;
    }

    public static long cooldown(int movesLastHour) {
        return Math.min(TWO_HOURS_MS, MIN_HOLD_MS << Math.min(4, Math.max(0, movesLastHour - 1)));
    }

    public static Move decide(Score active, int failRow, int degradedRow, int betterRow, Score best, long held, long cooldown, boolean busy) {
        if (failRow == 1) {
            return Move.RECHECK;
        }
        if (failRow >= 2) {
            if (best != null) {
                return Move.MOVE;
            }
            return failRow >= 3 ? Move.SEARCH : Move.RECHECK;
        }
        if (busy) {
            return Move.STAY;
        }
        if (degradedRow >= 3 && held >= MIN_HOLD_MS) {
            if (best == null) {
                return Move.SEARCH;
            }
            if (best.rank() >= active.rank() + 8.0d) {
                return Move.MOVE;
            }
        }
        if (best != null && betterRow >= 3 && held >= cooldown && clearlyBetter(active, best)) {
            return Move.MOVE;
        }
        return Move.STAY;
    }

    public static boolean clearlyBetter(Score active, Score best) {
        return best.coverage >= 50 && best.rank() >= active.rank() + 15.0d;
    }

    static double scale(double value, double bad, double good) {
        return clamp((Math.log(Math.max(value, 1.0d)) - Math.log(bad)) / (Math.log(good) - Math.log(bad)));
    }
}
