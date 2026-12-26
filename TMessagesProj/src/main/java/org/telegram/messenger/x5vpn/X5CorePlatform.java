package org.telegram.messenger.x5vpn;

import android.net.IpPrefix;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import android.text.TextUtils;

import com.hiddify.core.AutoRedirectHandlerRef;
import com.hiddify.core.AutoRedirectSession;
import com.hiddify.core.BridgeOptions;
import com.hiddify.core.BridgeSession;
import com.hiddify.core.ConnectionOwner;
import com.hiddify.core.InterfaceUpdateListenerRef;
import com.hiddify.core.LocalDNSTransport;
import com.hiddify.core.NeighborUpdateListenerRef;
import com.hiddify.core.NetworkInterface;
import com.hiddify.core.Notification;
import com.hiddify.core.PlatformInterface;
import com.hiddify.core.PlatformUser;
import com.hiddify.core.RoutePrefix;
import com.hiddify.core.ShellSession;
import com.hiddify.core.TunOptions;
import com.hiddify.core.WIFIState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * The Android half of the core's platform contract.
 *
 * <p>Everything here is written against the API as it exists in the pinned AAR (verified with
 * {@code javap} on {@code classes.jar}), not against the upstream Go source: the interface has
 * 30 methods, and the ones this fork has no use for report "not on Android" instead of pretending.
 *
 * <p>Two methods carry the whole design:
 * <ul>
 *   <li>{@link #openTun} — the core asks for a tunnel and we hand it the fd of a
 *       {@code VpnService} interface whose allow-list is <b>this package only</b> (Aura's scope:
 *       our messages go through WARP, no other app is touched).</li>
 *   <li>{@link #autoDetectInterfaceControl} — the core hands us the fd of each <b>outbound</b>
 *       socket so we can {@code protect()} it; without this the WARP connection would try to
 *       connect through the tunnel it is creating, and the app would have no route at all.</li>
 * </ul>
 */
public final class X5CorePlatform implements PlatformInterface {

    private final X5VpnService service;
    private final List<ParcelFileDescriptor> heldFds = new ArrayList<>();

    X5CorePlatform(X5VpnService service) {
        this.service = service;
    }

    /**
     * Opens the tunnel the core described, and returns its raw fd (kept referenced by us).
     *
     * <p><b>This method is a port, not an invention.</b> It follows
     * {@code app.hiddify.vpn.bg.VPNService.openTun} in the official Hiddify Android client
     * ({@code hiddify/hiddify-app}, GPL-3.0), the real consumer of the same core library: the same
     * permission retry, the same order (mtu → addresses → dns → routes → exclusions → packages),
     * and the same treatment of {@code autoRoute}. Two changes are ours on purpose:
     * <ul>
     *   <li>the tunnel is limited to this package, because a Telegram fork's WARP must not take
     *       other apps' traffic with it (Aura's scope);</li>
     *   <li>the fd is kept referenced by {@link #heldFds} and the callback to the UI is ours.</li>
     * </ul>
     *
     * <p><b>Why the exclusions are no longer skipped.</b> The core used to get its tunnel from a
     * {@code tun} inbound written here; it does not (see {@link X5CoreConfig}), and the inbound the
     * core builds itself comes with {@code route_exclude_address} filled from its own options
     * ({@code tunRouteExcludeAddress}, v2/config/tun_options.go:149). Ignoring those routes puts
     * destinations the core believes are direct inside the tunnel.
     */
    @Override
    public int openTun(TunOptions opts) throws Exception {
        // Hiddify retries prepare() for a second: the consent can be granted a moment after the
        // core reaches for the interface, and a single check fails the whole start for nothing.
        boolean hasPermission = false;
        for (int i = 0; i < 20; i++) {
            if (VpnService.prepare(service) == null) {
                hasPermission = true;
                break;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        if (!hasPermission) {
            throw new Exception("android: missing vpn permission");
        }

        VpnService.Builder b = service.newBuilder();
        b.setSession("X5 VPN");
        b.setMtu(opts != null && opts.getMtu() > 0 ? opts.getMtu() : 1280);
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            b.setMetered(false); // declare the tunnel unmetered so the OS does not throttle it
        }

        boolean v4 = false, v6 = false;
        if (opts != null) {
            for (RoutePrefix p : opts.getInet4Address()) {
                b.addAddress(p.getAddress(), p.getPrefix());
                v4 = true;
            }
            for (RoutePrefix p : opts.getInet6Address()) {
                b.addAddress(p.getAddress(), p.getPrefix());
                v6 = true;
            }
        }
        // Aura's documented tunnel spec, and the core's own default: 10.111.222.1/30 and
        // fd6e:a75c:9d1f::1/126. Only reached if the core named none (it does name them).
        if (!v4) b.addAddress("10.111.222.1", 30);
        if (!v6) b.addAddress("fd6e:a75c:9d1f::1", 126);

        if (opts != null) {
            if (opts.getAutoRoute()) {
                // DNSModeDisabled is the constant of the generated interface, "disabled".
                if (!"disabled".equals(opts.getDnsMode())) {
                    for (String ip : opts.getDnsServerAddress()) {
                        if (!TextUtils.isEmpty(ip)) b.addDnsServer(ip);
                    }
                }
                if (addRoutes(b, opts.getInet4RouteAddress()) == 0) {
                    // Aura captures its whole app (AuraVpnService.java:95-100 -> TunnelGate.open,
                    // builder.allow(getPackageName())), and that is what we do too — with one
                    // exception carved out of the route table: the address of the proxy the app is
                    // standing on. Without it, a WARP that fails mid-session takes messaging with it,
                    // which is exactly the complaint about #14 ("من وفعل ال vpn يفصل التطبيق حتى لو
                    // مفعل البروكسي"). A route the tunnel does not claim falls back to the physical
                    // interface, so the proxy cannot be reached through a dead tunnel.
                    addIpv4DefaultExceptProxy(b);
                }
                if (addRoutes(b, opts.getInet6RouteAddress()) == 0) {
                    b.addRoute("::", 0);
                }
                excludeRoutes(b, opts.getInet4RouteExcludeAddress());
                excludeRoutes(b, opts.getInet6RouteExcludeAddress());
            } else {
                // Not auto_route: the config says exactly what belongs in the tunnel.
                addRoutes(b, opts.getInet4RouteRange());
                addRoutes(b, opts.getInet6RouteRange());
            }
            if (opts.getDnsServerAddress().isEmpty()
                    && !"disabled".equals(opts.getDnsMode()) && opts.getAutoRoute()) {
                // The core names its own resolver addresses (the TUN's system DNS). If it named none
                // and still routes everything, Android would leave the system resolvers in place and
                // their answers would bypass the tunnel — so an address has to be named.
                //
                // <b>This line is the reason the last three builds hung.</b> The phone read
                // "انقطع: no name resolved through the tunnel (UnknownHostException)": every name the
                // app asked for died. I had copied Aura's numbers here — 10.111.222.2 and
                // fd6e:a75c:9d1f::2 (TunSpec.DNS / TunSpec.RESOLVERS) — without checking what answers
                // them. In Aura those are not "resolver addresses", they are the two sockets of
                // Aura's own xray core: 10.111.222.2 sits inside the tunnel's own /30
                // (10.111.222.1/30) and the core listens on it. Our engine is different, and it
                // listens on nothing: setInbound in hiddify-core (v2/config/builder.go:670-726 at
                // aabc19ac) builds TunInboundOptions with Stack/MTU/AutoRoute/StrictRoute/
                // AutoRedirect/RouteExcludeAddress and never assigns its Dns field, so no address of
                // ours is hijacked, and a query to 10.111.222.2 goes out through the tunnel to an
                // address that exists nowhere. Silence, then the timeout.
                //
                // What works with this engine is a resolver that is really reachable: the query enters
                // the tunnel, leaves by the tunnel's own outbound, and Cloudflare/Google answer it.
                // One v4 plus one v6, so a v6-only network is not left without a resolver either.
                b.addDnsServer("1.1.1.1");
                b.addDnsServer("2606:4700:4700::1111");
            }
        }

        // Allow-list: this app only, unless the core asked for an explicit list. Never "every app".
        List<String> allow = opts == null
                ? Collections.<String>emptyList() : opts.getIncludePackage();
        if (allow.isEmpty()) {
            b.addAllowedApplication(service.getPackageName());
        } else {
            for (String pkg : allow) {
                if (!TextUtils.isEmpty(pkg)) {
                    try {
                        b.addAllowedApplication(pkg);
                    } catch (Exception ignored) { // an unknown package is not a reason to fail
                    }
                }
            }
        }
        if (opts != null) {
            for (String pkg : opts.getExcludePackage()) {
                if (TextUtils.isEmpty(pkg)) continue;
                try {
                    b.addDisallowedApplication(pkg);
                } catch (Exception ignored) {
                }
            }
        }
        b.setConfigureIntent(service.configureIntent());

        ParcelFileDescriptor pfd = b.establish();
        if (pfd == null) {
            throw new Exception("VpnService.establish() returned null — permission revoked, or another tunnel owns the interface");
        }
        // This is the first moment anything is provably true about the tunnel: the interface exists
        // and the core asked for it. "connected" waits for a packet to actually cross WARP.
        service.onTunnelOpened();
        synchronized (heldFds) {
            heldFds.add(pfd); // the fd is only valid while the ParcelFileDescriptor stays referenced
        }
        return pfd.getFd();
    }

    /**
     * Adds every prefix of {@code list}, returning how many were accepted.
     *
     * <p>{@code IpPrefix}, and the {@code Builder} overloads that take it, are API 33; below it the
     * {@code (String, int)} overload is used — the official client simply does not add prefixes
     * below 33 ({@code VPNService.openTun} guards the same way with {@code Build.VERSION_CODES
     * .TIRAMISU}), and its {@code toIpPrefix()} extension is {@code IpPrefix(InetAddress, int)}.
     * A prefix the OS rejects is skipped rather than fatal: losing one route is survivable, losing
     * the tunnel is not.
     */
    /**
     * "Everything except this one address", expressed the only way {@code VpnService} allows before
     * API 33: the complement of a /32 inside 0.0.0.0/0 is exactly one prefix at every length from 0
     * to 31, so the excluded address matches no tunnel route and the kernel sends it out of the
     * physical interface. 32 routes, which is what a split-tunnel VPN normally installs anyway.
     *
     * <p>{@code addExcludedRoute()} (API 33) would be shorter, but the phone that reported the bug
     * cannot be assumed to be on 13+, and a route that silently fails to install is worse than one
     * that is merely verbose.
     */
    private void addIpv4DefaultExceptProxy(VpnService.Builder b) {
        String proxy = proxyAddress();
        int prefix = -1;
        if (proxy != null) {
            prefix = ipv4PrefixBits(proxy);
        }
        if (prefix < 0) {
            b.addRoute("0.0.0.0", 0);
            return;
        }
        long target = toIpv4Int(proxy);
        int added = 0;
        // 1..31, never 0: /0 has no sibling, and computing one wraps back to 0.0.0.0/0 — which would
        // install the whole internet INTO the tunnel and exclude nothing. That bug was caught by
        // simulating this exact arithmetic over seven addresses and 150k samples before shipping it.
        for (int len = 1; len <= 31; len++) {
            long mask = (0xFFFFFFFFL << (32 - len)) & 0xFFFFFFFFL;
            long baseAddr = target & mask;
            long sibling = (baseAddr ^ (1L << (32 - len))) & 0xFFFFFFFFL;
            b.addRoute(fromIpv4Int(sibling), len);
            added++;
        }
        // The address sharing the /31 with the proxy is inside every sibling above, so it needs the
        // one more /32. Without it the tunnel would claim the proxy's neighbour, which for a
        // datacenter IP is the same host's control plane.
        b.addRoute(fromIpv4Int((target ^ 1L) & 0xFFFFFFFFL), 32);
        added++;
        android.util.Log.i("X5Vpn", "tunnel routes everything but the proxy " + proxy + "/32 ("
                + added + " routes)");
    }

    /** The address of the proxy the app is standing on, or null when there is none. */
    private String proxyAddress() {
        try {
            String[] p = org.telegram.messenger.X5AutoProxyController.startupProxy();
            if (p != null && p.length > 0 && !TextUtils.isEmpty(p[0]) && ipv4PrefixBits(p[0]) >= 0) {
                return p[0];
            }
        } catch (Throwable ignored) {
        }
        // A proxy the user set by hand is not read here: this fork installs the AutoProxy address
        // into the connection (tgnet/ConnectionsManager.java:294-297, native_setProxySettings), and
        // that is the path whose exclusion is measurable. Guessing at another accessor and being
        // wrong would exclude nothing while claiming to.
        return null;
    }

    /** @return 32 for a dotted quad, -1 for anything else (a name cannot be excluded by route). */
    private static int ipv4PrefixBits(String address) {
        return toIpv4Int(address) >= 0 ? 32 : -1;
    }

    private static long toIpv4Int(String address) {
        if (address == null) return -1L;
        String[] parts = address.split("\\.");
        if (parts.length != 4) return -1L;
        long v = 0L;
        for (String p : parts) {
            if (p.length() == 0 || p.length() > 3) return -1L;
            int n;
            try {
                n = Integer.parseInt(p);
            } catch (NumberFormatException e) {
                return -1L;
            }
            if (n < 0 || n > 255) return -1L;
            v = (v << 8) | n;
        }
        return v;
    }

    private static String fromIpv4Int(long v) {
        return ((v >> 24) & 0xFF) + "." + ((v >> 16) & 0xFF) + "." + ((v >> 8) & 0xFF) + "."
                + (v & 0xFF);
    }

    private static int addRoutes(VpnService.Builder b, List<RoutePrefix> list) {
        int added = 0;
        if (list == null) return 0;
        for (RoutePrefix p : list) {
            if (p == null || TextUtils.isEmpty(p.getAddress())) continue;
            try {
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    IpPrefix prefix = toIpPrefix(p);
                    if (prefix == null) continue;
                    b.addRoute(prefix);
                } else {
                    b.addRoute(p.getAddress(), p.getPrefix());
                }
                added++;
            } catch (Throwable ignored) {
            }
        }
        return added;
    }

    /** Keeps the core's excluded destinations out of the tunnel. API 33 only, as Hiddify's own code. */
    private static void excludeRoutes(VpnService.Builder b, List<RoutePrefix> list) {
        if (list == null || android.os.Build.VERSION.SDK_INT < 33) return;
        for (RoutePrefix p : list) {
            if (p == null || TextUtils.isEmpty(p.getAddress())) continue;
            try {
                IpPrefix prefix = toIpPrefix(p);
                if (prefix != null) b.excludeRoute(prefix);
            } catch (Throwable ignored) {
            }
        }
    }

    /** {@code RoutePrefix(String address, int prefix)} from the core, as an Android prefix. */
    private static IpPrefix toIpPrefix(RoutePrefix p) {
        try {
            return new IpPrefix(java.net.InetAddress.getByName(p.getAddress()), p.getPrefix());
        } catch (Throwable t) {
            return null; // not an address, or a prefix length the OS will not take
        }
    }

    /** Called with the fd of every socket the core opens towards the real network. */
    @Override
    public void autoDetectInterfaceControl(int fd) {
        try {
            service.protect(fd);
        } catch (Throwable ignored) {
            // protect() fails on a closed fd; the core will surface the connect error itself
        }
    }

    @Override
    public boolean usePlatformAutoDetectInterfaceControl() {
        return true; // we do protect() above, so the core must route its own traffic around the tunnel
    }

    @Override
    public void closeDefaultInterfaceMonitor(InterfaceUpdateListenerRef listener) {}

    @Override
    public void startDefaultInterfaceMonitor(InterfaceUpdateListenerRef listener) {
        // Left unimplemented on purpose: the core's auto-route is off for an app-only tunnel, and
        // Android itself kills the tunnel fd when the underlying network goes away (onRevoke).
    }

    @Override
    public void closeNeighborMonitor(NeighborUpdateListenerRef listener) {}

    @Override
    public void startNeighborMonitor(NeighborUpdateListenerRef listener) {}

    /** Enumerated from the OS so the core can pick an interface for its detours. */
    @Override
    public List<NetworkInterface> getInterfaces() {
        List<NetworkInterface> out = new ArrayList<>();
        try {
            Enumeration<java.net.NetworkInterface> all = java.net.NetworkInterface.getNetworkInterfaces();
            while (all != null && all.hasMoreElements()) {
                java.net.NetworkInterface nif = all.nextElement();
                List<String> addrs = new ArrayList<>();
                Enumeration<java.net.InetAddress> ips = nif.getInetAddresses();
                while (ips != null && ips.hasMoreElements()) {
                    addrs.add(ips.nextElement().getHostAddress());
                }
                int type;
                String name = nif.getName();
                if (nif.isLoopback()) type = 0;
                else if (name != null && name.startsWith("wlan")) type = 2; // InterfaceTypeWIFI
                else if (name != null && (name.startsWith("rmnet") || name.startsWith("ccni")
                        || name.startsWith("pdp") || name.startsWith("wwan"))) {
                    type = 1; // InterfaceTypeCellular
                } else type = 3; // InterfaceTypeOther
                out.add(new NetworkInterface(nif.getIndex(), nif.getMTU(), name, addrs,
                        nif.isUp() ? 1 : 0, type, new ArrayList<String>(),
                        new ArrayList<String>(), new ArrayList<String>(), false));
            }
        } catch (Throwable ignored) {}
        return out;
    }

    @Override
    public ConnectionOwner findConnectionOwner(int uidOrFamily, String source, int sourcePort, String dest, int destPort) {
        return null; // per-socket ownership lookup needs system privileges; the core does not need it here
    }

    @Override
    public WIFIState readWIFIState() {
        return new WIFIState("", "");
    }

    /**
     * Android's trust store, as PEM. Returning nothing was the first attempt, on the assumption
     * that Go finds roots by itself — it does not: the app process cannot read
     * /system/etc/security/cacerts, which is exactly why this callback exists on the interface
     * (hiddify-core platform/platform.go:26 SystemCertificates() []string). With an empty list every
     * TLS handshake the core makes fails verification, so both the tunnel's DoH and the WARP
     * enrolment die after the interface is already up: the app reports "connected" and nothing
     * works. That is the failure the user saw.
     */
    private volatile List<String> cachedCerts;

    @Override
    public List<String> systemCertificates() {
        List<String> done = cachedCerts;
        if (done != null) return done;
        List<String> out = new ArrayList<>();
        try {
            java.security.KeyStore ks = java.security.KeyStore.getInstance("AndroidCAStore");
            ks.load(null);
            Enumeration<String> aliases = ks.aliases();
            while (aliases != null && aliases.hasMoreElements()) {
                String a = aliases.nextElement();
                java.security.cert.Certificate c = ks.getCertificate(a);
                if (c == null) continue;
                byte[] der = c.getEncoded();
                if (der == null || der.length == 0) continue;
                out.add(toPem(der));
            }
        } catch (Throwable ignored) {
            // a missing trust store must not abort the tunnel; the core falls back to its own
        }
        cachedCerts = out;
        return out;
    }

    private static String toPem(byte[] der) {
        String b64 = android.util.Base64.encodeToString(der, android.util.Base64.NO_WRAP);
        StringBuilder sb = new StringBuilder("-----BEGIN CERTIFICATE-----\n");
        for (int i = 0; i < b64.length(); i += 64) {
            sb.append(b64, i, Math.min(i + 64, b64.length())).append('\n');
        }
        return sb.append("-----END CERTIFICATE-----\n").toString();
    }

    @Override
    public void clearDNSCache() {}

    @Override
    public boolean includeAllNetworks() {
        return false; // app-only tunnel, never the whole device
    }

    @Override
    public boolean underNetworkExtension() {
        return true; // we are the network extension on this platform
    }

    @Override
    public boolean underAppStore() {
        return false;
    }

    @Override
    public void registerMyInterface(String name) {}

    @Override
    public void sendNotification(Notification n) {
        // The service owns the foreground notification; the core's copy is ignored.
    }

    @Override
    public void cancelNotification(String tag, int id) {}

    @Override
    public LocalDNSTransport localDNSTransport() {
        return null; // DNS goes through the tunnel, not back into Java
    }

    // ---- not supported on this platform; the core only calls these when a tag asks for them ----

    @Override
    public void checkPlatformShell() throws Exception {
        throw new Exception("platform shell is not available");
    }

    @Override
    public boolean usePlatformShell() {
        return false;
    }

    @Override
    public boolean usePlatformBridge() {
        return false;
    }

    @Override
    public boolean usePlatformAutoRedirect() {
        return false;
    }

    @Override
    public BridgeSession createBridge(BridgeOptions options) throws Exception {
        throw new Exception("platform bridge is not available");
    }

    @Override
    public AutoRedirectSession createAutoRedirect(byte[] args, AutoRedirectHandlerRef handler) throws Exception {
        throw new Exception("platform auto-redirect is not available");
    }

    @Override
    public ShellSession openShellSession(PlatformUser user, String command, List<String> args,
                                        String dir, int uid, int gid) throws Exception {
        throw new Exception("platform shell is not available");
    }

    @Override
    public PlatformUser lookupUser(String name) throws Exception {
        throw new Exception("platform users are not available");
    }

    @Override
    public String lookupSFTPServer() throws Exception {
        throw new Exception("sftp is not available");
    }

    @Override
    public String readSystemSSHHostKey() throws Exception {
        throw new Exception("ssh is not available");
    }

    @Override
    public String tailscaleHostname() {
        throw new UnsupportedOperationException("tailscale is not used");
    }

    void releaseAll() {
        synchronized (heldFds) {
            for (ParcelFileDescriptor pfd : heldFds) {
                try {
                    pfd.close();
                } catch (Throwable ignored) {}
            }
            heldFds.clear();
        }
    }
}
