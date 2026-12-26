package com.tele.auravpn;

import java.util.Objects;

/** Why the tunnel stopped, mapped to a user-readable string by Texts. */
public interface Failure {

    final class Target implements Failure {
        private final TargetStatus status;

        public Target(TargetStatus status) {
            this.status = status;
        }

        public TargetStatus getStatus() {
            return this.status;
        }

        public Target copy(TargetStatus status) {
            return new Target(status);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Target && this.status == ((Target) other).status;
        }

        @Override
        public int hashCode() {
            return this.status.hashCode();
        }

        @Override
        public String toString() {
            return "Target(status=" + this.status + ")";
        }
    }

    final class Permission implements Failure {
        public static final Permission INSTANCE = new Permission();

        private Permission() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Permission;
        }

        @Override
        public int hashCode() {
            return -1835546201;
        }

        @Override
        public String toString() {
            return "Permission";
        }
    }

    final class Registration implements Failure {
        public static final Registration INSTANCE = new Registration();

        private Registration() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Registration;
        }

        @Override
        public int hashCode() {
            return 1518230464;
        }

        @Override
        public String toString() {
            return "Registration";
        }
    }

    final class NoNetwork implements Failure {
        public static final NoNetwork INSTANCE = new NoNetwork();

        private NoNetwork() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof NoNetwork;
        }

        @Override
        public int hashCode() {
            return -2090433903;
        }

        @Override
        public String toString() {
            return "NoNetwork";
        }
    }

    final class NoTransport implements Failure {
        public static final NoTransport INSTANCE = new NoTransport();

        private NoTransport() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof NoTransport;
        }

        @Override
        public int hashCode() {
            return -1716092842;
        }

        @Override
        public String toString() {
            return "NoTransport";
        }
    }

    final class Revoked implements Failure {
        public static final Revoked INSTANCE = new Revoked();

        private Revoked() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Revoked;
        }

        @Override
        public int hashCode() {
            return 1056258803;
        }

        @Override
        public String toString() {
            return "Revoked";
        }
    }

    final class Other implements Failure {
        private final String message;

        public Other(String message) {
            this.message = message;
        }

        public String getMessage() {
            return this.message;
        }

        public Other copy(String message) {
            return new Other(message);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Other && Objects.equals(this.message, ((Other) other).message);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(this.message);
        }

        @Override
        public String toString() {
            return "Other(message=" + this.message + ")";
        }
    }
}
