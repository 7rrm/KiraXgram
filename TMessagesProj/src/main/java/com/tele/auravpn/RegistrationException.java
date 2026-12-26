package com.tele.auravpn;

/** Registering a Cloudflare WARP/MASQUE account failed. */
public final class RegistrationException extends Exception {
    public RegistrationException(String message) {
        super(message);
    }

    public RegistrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
