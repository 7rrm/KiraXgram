package com.tele.auravpn;

import java.util.Objects;

/** A stage of bringing the tunnel up, shown to the user while connecting. */
public interface Step {

    final class Registering implements Step {
        public static final Registering INSTANCE = new Registering();

        private Registering() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Registering;
        }

        @Override
        public int hashCode() {
            return 2124230641;
        }

        @Override
        public String toString() {
            return "Registering";
        }
    }

    final class Trying implements Step {
        private final Family family;

        public Trying(Family family) {
            this.family = family;
        }

        public Family getFamily() {
            return this.family;
        }

        public Trying copy(Family family) {
            return new Trying(family);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Trying && this.family == ((Trying) other).family;
        }

        @Override
        public int hashCode() {
            return this.family.hashCode();
        }

        @Override
        public String toString() {
            return "Trying(family=" + this.family + ")";
        }
    }

    final class Opening implements Step {
        public static final Opening INSTANCE = new Opening();

        private Opening() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Opening;
        }

        @Override
        public int hashCode() {
            return -1349822681;
        }

        @Override
        public String toString() {
            return "Opening";
        }
    }

    final class Checking implements Step {
        public static final Checking INSTANCE = new Checking();

        private Checking() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Checking;
        }

        @Override
        public int hashCode() {
            return 1715248196;
        }

        @Override
        public String toString() {
            return "Checking";
        }
    }

    final class WaitingForNetwork implements Step {
        public static final WaitingForNetwork INSTANCE = new WaitingForNetwork();

        private WaitingForNetwork() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof WaitingForNetwork;
        }

        @Override
        public int hashCode() {
            return -507984638;
        }

        @Override
        public String toString() {
            return "WaitingForNetwork";
        }
    }
}
