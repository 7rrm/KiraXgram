package org.telegram.messenger;

/**
 * Scoring model for MTProto proxy candidates used by {@link AutoProxyController}.
 * Ported from AuraGramX (Nagram-based) sources.
 */
public final class ProxyQuality {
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

    private ProxyQuality() {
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

        public void onCheck(MtProxyProbe.Result r, long now) {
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
            double earned = 0.0d;
            double possible = 0.0d;
            double d8 = this.onlineMs / 3600000.0d;
            int i = 1;
            double transitions = 0.0d;
            while (true) {
                double d10 = 1.0d;
                if (i >= this.historySize) {
                    break;
                }
                int i2 = this.history;
                if (((i2 >> i) & 1) == ((i2 >> (i - 1)) & 1)) {
                    d10 = 0.0d;
                }
                transitions += d10;
                i++;
            }
            double dropScore = ProxyQuality.clamp(1.0d - ((this.drops / Math.max(d8, 0.25d)) / 6.0d));
            double onlineCover = Math.min(1.0d, d8);
            double stabilityScore = this.historySize < 2 ? 0.0d : ProxyQuality.clamp(1.0d - ((transitions * 2.0d) / (this.historySize - 1))) * successRate();
            int i3 = this.historySize;
            double historyCover = i3 < 3 ? 0.0d : Math.min(1.0d, i3 / 8.0d) * 0.6d;
            double d11 = w.stability + 0.0d;
            double d12 = onlineCover + historyCover;
            if (d12 > 0.0d) {
                double dMin3 = Math.min(1.0d, d12);
                possible += w.stability * dMin3;
                earned += (((w.stability * dMin3) * ((dropScore * onlineCover) + (stabilityScore * historyCover))) / d12) + 0.0d;
            }
            double d13 = d11 + w.latency;
            if (this.rtt >= 0.0d) {
                double dMin4 = Math.min(1.0d, Math.max(0.5d, this.rttN) / 3.0d);
                double dScale2 = ProxyQuality.scale(this.rtt, 1500.0d, 60.0d);
                double d14 = this.setup;
                if (d14 >= 0.0d) {
                    dScale2 = (dScale2 * 0.8d) + (ProxyQuality.scale(d14, 5000.0d, 200.0d) * 0.2d);
                }
                possible += w.latency * dMin4;
                earned += w.latency * dMin4 * dScale2;
            }
            double d15 = d13 + w.throughput;
            if (this.down >= 0.0d || this.up >= 0.0d) {
                double dMin5 = Math.min(1.0d, (this.downN + this.upN) / 3.0d);
                double throughputScore;
                if (this.down < 0.0d) {
                    throughputScore = ProxyQuality.scale(this.up, 20.0d, 1500.0d);
                } else if (this.up < 0.0d) {
                    throughputScore = ProxyQuality.scale(this.down, 40.0d, 3000.0d);
                } else {
                    throughputScore = (ProxyQuality.scale(this.down, 40.0d, 3000.0d) * 0.8d) + (ProxyQuality.scale(this.up, 20.0d, 1500.0d) * 0.2d);
                }
                possible += w.throughput * dMin5;
                earned += w.throughput * dMin5 * throughputScore;
            }
            double d18 = d15 + w.success;
            int i4 = this.historySize;
            if (i4 > 0) {
                double dMin6 = Math.min(1.0d, i4 / 5.0d);
                possible += w.success * dMin6;
                earned += w.success * dMin6 * successRate();
            }
            double d19 = d18 + w.jitter;
            if (this.jitter >= 0.0d) {
                double dMin7 = Math.min(1.0d, this.jitterN / 3.0d);
                double d20 = this.asked;
                double d21 = d20 > 0.0d ? 1.0d - (this.answered / d20) : 0.0d;
                possible += w.jitter * dMin7;
                earned += w.jitter * dMin7 * ((ProxyQuality.clamp(1.0d - (this.jitter / 250.0d)) * 0.5d) + (ProxyQuality.clamp(1.0d - (d21 * 4.0d)) * 0.5d));
            }
            double d22 = d19 + w.reconnect;
            double d23 = this.reconnects;
            if (d23 > 0.0d) {
                double dMin8 = Math.min(1.0d, d23 / 2.0d);
                possible += w.reconnect * dMin8;
                earned += ((w.reconnect * dMin8) * this.reconnectsOk) / this.reconnects;
            }
            if (possible <= 0.0d || d22 <= 0.0d) {
                return new Score(-1, 0);
            }
            return new Score((int) Math.round((earned * 100.0d) / possible), (int) Math.round((possible * 100.0d) / d22));
        }

        String pack() {
            return this.history + "," + this.historySize + "," + this.failRow + "," + this.lastCheck + "," + this.lastOk + "," + this.lastReason + "," + r(this.rtt) + "," + r(this.jitter) + "," + r(this.setup) + "," + this.rttN + "," + this.jitterN + "," + r(this.asked) + "," + r(this.answered) + "," + r(this.down) + "," + r(this.up) + "," + this.downN + "," + this.upN + "," + r(this.reconnects) + "," + r(this.reconnectsOk) + "," + r(this.onlineMs) + "," + r(this.drops) + "," + r(this.usual);
        }

        static Stats unpack(String line) {
            String[] strArrSplit = line.split(",", -1);
            if (strArrSplit.length != 22) {
                return new Stats();
            }
            try {
                Stats stats = new Stats();
                stats.history = Integer.parseInt(strArrSplit[0]);
                stats.historySize = Math.max(0, Math.min(32, Integer.parseInt(strArrSplit[1])));
                stats.failRow = Integer.parseInt(strArrSplit[2]);
                stats.lastCheck = Long.parseLong(strArrSplit[3]);
                stats.lastOk = Long.parseLong(strArrSplit[4]);
                stats.lastReason = strArrSplit[5];
                stats.rtt = Double.parseDouble(strArrSplit[6]);
                stats.jitter = Double.parseDouble(strArrSplit[7]);
                stats.setup = Double.parseDouble(strArrSplit[8]);
                stats.rttN = Integer.parseInt(strArrSplit[9]);
                stats.jitterN = Integer.parseInt(strArrSplit[10]);
                stats.asked = Double.parseDouble(strArrSplit[11]);
                stats.answered = Double.parseDouble(strArrSplit[12]);
                stats.down = Double.parseDouble(strArrSplit[13]);
                stats.up = Double.parseDouble(strArrSplit[14]);
                stats.downN = Integer.parseInt(strArrSplit[15]);
                stats.upN = Integer.parseInt(strArrSplit[16]);
                stats.reconnects = Double.parseDouble(strArrSplit[17]);
                stats.reconnectsOk = Double.parseDouble(strArrSplit[18]);
                stats.onlineMs = Double.parseDouble(strArrSplit[19]);
                stats.drops = Double.parseDouble(strArrSplit[20]);
                stats.usual = Double.parseDouble(strArrSplit[21]);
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
        if (now.value >= DEGRADED_FLOOR) {
            return usual >= 0.0d && ((double) now.value) < usual - 20.0d;
        }
        return true;
    }

    public static long cooldown(int movesLastHour) {
        return Math.min(7200000L, MIN_HOLD_MS << Math.min(4, Math.max(0, movesLastHour - 1)));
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
