/*
 * Ported from Aura's own VPN helpers, so the transplanted controller sees the network exactly the
 * way Aura does when its tunnel is up:
 *
 *   com.tele.auravpn.AuraVpn#owns(Context, NetworkCapabilities)   sel/sources/.../AuraVpn.java:216
 *   com.tele.auravpn.AuraVpn#underlying(ConnectivityManager)      sel/sources/.../AuraVpn.java:223
 *   com.tele.auravpn.AuraVpn#isOn(Context)                        sel/sources/.../AuraVpn.java:199
 *   com.tele.auravpn.NetworkWatch#underlying / #best / #rank      sel/sources/.../NetworkWatch.java:224-277
 *
 * Where Aura's class is named, ours is named after it; AuraVpnService becomes X5VpnService, and the
 * desugared API calls (Aura was built with coreLibraryDesugaring) are written against the platform
 * directly, guarded by the same SDK levels:
 *   NetworkCapabilities#getOwnerUid  -> API 30 (Aura's ExternalSyntheticApiModelOutline0.m)
 *   rank()'s magic numbers           -> the named constants of the same values:
 *        transport 0 = CELLULAR, 1 = WIFI, 3 = ETHERNET, 4 = VPN; capability 12 = INTERNET.
 *
 * Why the app cares: X5AutoProxyController (line 878 of Aura's source) asks this before it measures
 * anything — while a VPN owns the device, `getActiveNetwork()` answers *the tunnel*, and every
 * latency taken through it is a latency of the tunnel, not of the line. Aura then ranks the real
 * networks itself and probes over one of them.
 */
package org.telegram.messenger;

import android.app.ActivityManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Process;

import java.util.ArrayList;
import java.util.List;

public final class X5VpnNet {

    private X5VpnNet() {}

    /** Aura: AuraVpn.owns — on R+ the tunnel is ours when its owner uid is our uid. */
    public static boolean owns(Context context, NetworkCapabilities vpn) {
        if (context == null || vpn == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= 30) {
            return vpn.getOwnerUid() == Process.myUid();
        }
        return isOn(context);
    }

    /** Aura: AuraVpn.isOn — is our own VPN service running in the foreground. */
    public static boolean isOn(Context context) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) {
                return false;
            }
            List<ActivityManager.RunningServiceInfo> services = am.getRunningServices(Integer.MAX_VALUE);
            if (services == null || services.isEmpty()) {
                return false;
            }
            String mine = "org.telegram.messenger.x5vpn.X5VpnService";
            for (ActivityManager.RunningServiceInfo info : services) {
                if (info.service != null && mine.equals(info.service.getClassName()) && info.foreground) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Aura: AuraVpn.underlying → NetworkWatch.underlying — the network behind any tunnel. */
    public static Network underlying(ConnectivityManager manager) {
        if (manager == null) {
            return null;
        }
        Network active = manager.getActiveNetwork();
        if (active != null && rank(manager, active) >= 0) {
            return active;
        }
        Network[] all = manager.getAllNetworks();
        return best(manager, all == null ? new ArrayList<Network>() : java.util.Arrays.asList(all));
    }

    /** Aura: NetworkWatch.best — the highest-ranked network that is not a tunnel. */
    private static Network best(ConnectivityManager manager, List<Network> networks) {
        Network chosen = null;
        int chosenRank = -1;
        for (Network n : networks) {
            int r = rank(manager, n);
            if (r >= 0 && (chosen == null || r > chosenRank)) {
                chosen = n;
                chosenRank = r;
            }
        }
        return chosen;
    }

    /** Aura: NetworkWatch.rank — -1 for anything unusable (a VPN, or no internet), else by transport. */
    private static int rank(ConnectivityManager manager, Network network) {
        NetworkCapabilities caps = manager.getNetworkCapabilities(network);
        if (caps == null
                || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return -1;
        }
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return 3;
        }
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return 2;
        }
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? 1 : 0;
    }
}
