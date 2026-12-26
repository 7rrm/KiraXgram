package org.telegram.messenger.x5vpn;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Process;

/**
 * Aura's {@code belowOwnVpn} ({@code org/telegram/messenger/ApplicationLoader.java:748-761} in the
 * Aura APK), ported, and applied where this fork actually needs it.
 *
 * <p><b>The problem it solves.</b> When X5's WARP tunnel is up, it is the phone's active network, and
 * its {@code NetworkInfo.getType()} is {@code ConnectivityManager.TYPE_VPN} = 17. Two places in this
 * app ask "what network am I on":
 * <ul>
 *   <li>{@code ApplicationLoader.ensureCurrentNetworkGet} (:512) — the app-wide notion;</li>
 *   <li>{@code voip.VoIPService.getActiveNetworkInfo} (:5410) — which is <b>not</b> the app-wide
 *       value: it calls {@code ConnectivityManager.getActiveNetworkInfo()} itself, and its result
 *       feeds {@code VoIPService.getNetworkType()} (:5365-5367), whose {@code switch} knows
 *       TYPE_MOBILE and TYPE_WIFI and <b>nothing else</b>, so a VPN network yields
 *       {@code Instance.NET_TYPE_UNKNOWN}. That int goes into the native call engine as an argument
 *       of {@code Instance.makeInstance(..., networkType, ...)} (:98, and the call site at
 *       {@code VoIPService.java:3775}).</li>
 * </ul>
 * So with the VPN on, the call engine is told the device has no known network — which is the
 * difference between "the tunnel works (32 ms, verified on the phone) and messages work" and "a call
 * sits on «يتم الاتصال…» forever", which is exactly what she reported.
 *
 * <p><b>What Aura does.</b> It asks whether the active network belongs to its own tunnel
 * ({@code AuraVpn.owns}: {@code NetworkCapabilities.getOwnerUid() == Process.myUid()} on API 30+,
 * otherwise "is the service running"), and if it does, it substitutes the {@code NetworkInfo} of the
 * <i>underlying</i> network ({@code NetworkWatch.underlying}: the best non-VPN network with
 * {@code NET_CAPABILITY_INTERNET}). The traffic still goes through the tunnel — this changes only
 * what the app <i>believes</i> it is connected to, which is precisely what the call engine needs.
 *
 * <p>Nothing here routes a packet. It only reports.
 */
public final class X5UnderlyingNet {

    private X5UnderlyingNet() {}

    /**
     * Replace a description of our own tunnel with a description of the network underneath it.
     *
     * @param info what the caller just read from the system (usually {@code getActiveNetworkInfo()}).
     * @return {@code info} unchanged unless it says TYPE_VPN <i>and</i> that VPN is ours and something
     *         real is underneath it.
     */
    public static NetworkInfo belowOwnTunnel(Context context, NetworkInfo info) {
        try {
            if (info == null || info.getType() != ConnectivityManager.TYPE_VPN) {
                return info;
            }
            ConnectivityManager cm =
                    (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                return info;
            }
            Network active = cm.getActiveNetwork();
            if (active == null || !owns(cm, active)) {
                return info;                    // someone else's VPN: not ours to explain away
            }
            Network under = underlying(cm);
            if (under == null) {
                return info;
            }
            NetworkInfo real = cm.getNetworkInfo(under);
            return real != null ? real : info;
        } catch (Throwable t) {
            return info;                        // reporting must never break a connection
        }
    }

    /** AuraVpn.owns (AuraVpn.java:216-220): is this network the tunnel this uid opened. */
    private static boolean owns(ConnectivityManager cm, Network network) {
        NetworkCapabilities c = cm.getNetworkCapabilities(network);
        if (c == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                return c.getOwnerUid() == Process.myUid();
            } catch (Throwable ignored) {
            }
        }
        return c.hasTransport(NetworkCapabilities.TRANSPORT_VPN) && X5VpnService.tunnelIsLive();
    }

    /**
     * NetworkWatch.underlying + rank (NetworkWatch.java:224-277). The constants are Aura's raw
     * numbers translated to their named forms — {@code hasTransport(4)} = VPN returns -1 (a VPN is
     * never "underlying"), then {@code 3} = ETHERNET ranks 3, {@code 1} = WIFI ranks 2,
     * {@code 0} = CELLULAR ranks 1, anything else 0; a network without
     * {@code hasCapability(12)} = NET_CAPABILITY_INTERNET is not a candidate at all.
     */
    private static Network underlying(ConnectivityManager cm) {
        Network active = cm.getActiveNetwork();
        if (active != null && rank(cm, active) >= 0) {
            return active;
        }
        Network[] all = cm.getAllNetworks();
        if (all == null) {
            return null;
        }
        Network best = null;
        int bestRank = Integer.MIN_VALUE;
        for (Network n : all) {
            int r = rank(cm, n);
            if (r >= 0 && (best == null || r > bestRank)) {
                best = n;
                bestRank = r;
            }
        }
        return best;
    }

    private static int rank(ConnectivityManager cm, Network network) {
        NetworkCapabilities c = cm.getNetworkCapabilities(network);
        if (c == null || c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                || !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return -1;
        }
        if (c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return 3;
        }
        if (c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return 2;
        }
        return c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? 1 : 0;
    }
}
