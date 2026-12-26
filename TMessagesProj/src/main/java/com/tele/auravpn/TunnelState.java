package com.tele.auravpn;

import java.util.Objects;

/** The tunnel's externally visible state, kept in {@link Tunnel}. */
public interface TunnelState {

    final class Off implements TunnelState {
        private final Failure failure;

        public Off() {
            this(null);
        }

        public Off(Failure failure) {
            this.failure = failure;
        }

        public Failure getFailure() {
            return this.failure;
        }

        public Off copy(Failure failure) {
            return new Off(failure);
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Off)) {
                return false;
            }
            return Objects.equals(this.failure, ((Off) other).failure);
        }

        @Override
        public int hashCode() {
            Failure failure = this.failure;
            if (failure == null) {
                return 0;
            }
            return failure.hashCode();
        }

        @Override
        public String toString() {
            return "Off(failure=" + this.failure + ")";
        }
    }

    final class Connecting implements TunnelState {
        private final boolean open;
        private final Step step;

        public Connecting(Step step, boolean open) {
            this.step = step;
            this.open = open;
        }

        public Step getStep() {
            return this.step;
        }

        public boolean getOpen() {
            return this.open;
        }

        public Connecting copy(Step step, boolean open) {
            return new Connecting(step, open);
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Connecting)) {
                return false;
            }
            Connecting o = (Connecting) other;
            return this.open == o.open && Objects.equals(this.step, o.step);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.step, this.open);
        }

        @Override
        public String toString() {
            return "Connecting(step=" + this.step + ", open=" + this.open + ")";
        }
    }

    final class Ready implements TunnelState {
        private final long latencyMs;
        private final String transport;

        public Ready(String transport, long latencyMs) {
            this.transport = transport;
            this.latencyMs = latencyMs;
        }

        public String getTransport() {
            return this.transport;
        }

        public long getLatencyMs() {
            return this.latencyMs;
        }

        public Ready copy(String transport, long latencyMs) {
            return new Ready(transport, latencyMs);
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Ready)) {
                return false;
            }
            Ready o = (Ready) other;
            return this.latencyMs == o.latencyMs && Objects.equals(this.transport, o.transport);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.transport, this.latencyMs);
        }

        @Override
        public String toString() {
            return "Ready(transport=" + this.transport + ", latencyMs=" + this.latencyMs + ")";
        }
    }

    final class Stopping implements TunnelState {
        public static final Stopping INSTANCE = new Stopping();

        private Stopping() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Stopping;
        }

        @Override
        public int hashCode() {
            return 1169562124;
        }

        @Override
        public String toString() {
            return "Stopping";
        }
    }
}
