package com.tele.auravpn;

/** The native core reported an error (see the "error" field of its reply). */
public final class CoreException extends Exception {
    public CoreException(String message) {
        super(message);
    }
}
