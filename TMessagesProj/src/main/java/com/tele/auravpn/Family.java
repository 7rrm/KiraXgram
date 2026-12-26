package com.tele.auravpn;

/** Transport families tried by {@link Connector}, in default order. */
public enum Family {
    WARP("WARP", 7000, 250),
    MASQUE_H3("MASQUE H3", 8000, 250),
    MASQUE_H2("MASQUE H2", 10000, 400);

    private final String label;
    private final int timeoutMs;
    private final int staggerMs;

    Family(String label, int timeoutMs, int staggerMs) {
        this.label = label;
        this.timeoutMs = timeoutMs;
        this.staggerMs = staggerMs;
    }

    public String getLabel() {
        return this.label;
    }

    public int getTimeoutMs() {
        return this.timeoutMs;
    }

    public int getStaggerMs() {
        return this.staggerMs;
    }
}
