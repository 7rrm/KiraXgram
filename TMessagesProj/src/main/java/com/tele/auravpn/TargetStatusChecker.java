package com.tele.auravpn;

/** Supplies the target app's current status to {@link TunnelGate}. */
public interface TargetStatusChecker {
    TargetStatus check();
}
