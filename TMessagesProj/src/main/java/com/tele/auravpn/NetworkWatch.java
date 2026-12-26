package com.tele.auravpn;

import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.RouteInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tracks the best underlying (non-VPN) network and its link properties.
 * Fires onChange when the network or its addresses materially change —
 * the moment the tunnel's sockets need rebinding.
 */
public final class NetworkWatch extends ConnectivityManager.NetworkCallback {
    private final LinkedHashSet<Network> candidates = new LinkedHashSet<>();
    private volatile Link link;
    private final ConnectivityManager manager;
    private volatile Network network;
    private final Runnable onChange;

    public NetworkWatch(ConnectivityManager manager, Runnable onChange) {
        this.manager = manager;
        this.onChange = onChange;
    }

    static final class Link {
        private final boolean ipv6;
        private final Set<Inet4Address> ipv4;
        private final String name;

        Link(String name, Set<Inet4Address> ipv4, boolean ipv6) {
            this.name = name;
            this.ipv4 = ipv4;
            this.ipv6 = ipv6;
        }

        public Set<Inet4Address> getIpv4() {
            return this.ipv4;
        }

        public boolean getIpv6() {
            return this.ipv6;
        }

        public String getName() {
            return this.name;
        }
    }

    public Network getNetwork() {
        return this.network;
    }

    public boolean getConnected() {
        return this.network != null;
    }

    public boolean getHasIpv6() {
        Link current = this.link;
        return current != null && current.ipv6;
    }

    public void start() {
        this.network = underlying(this.manager);
        Network current = this.network;
        LinkProperties properties = current == null ? null : this.manager.getLinkProperties(current);
        this.link = properties == null ? null : linkOf(properties);
        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                .build();
        if (Build.VERSION.SDK_INT >= 31) {
            this.manager.registerNetworkCallback(request, this, new Handler(Looper.getMainLooper()));
        } else {
            this.manager.registerNetworkCallback(request, this);
        }
    }

    public void stop() {
        try {
            this.manager.unregisterNetworkCallback(this);
        } catch (IllegalArgumentException unused) {
        }
        this.candidates.clear();
    }

    @Override
    public synchronized void onAvailable(Network network) {
        if (Build.VERSION.SDK_INT >= 31) {
            use(network);
        } else {
            this.candidates.add(network);
            use(best(this.manager, this.candidates));
        }
    }

    @Override
    public synchronized void onLost(Network network) {
        if (Build.VERSION.SDK_INT >= 31) {
            if (Objects.equals(network, this.network)) {
                use(null);
            }
        } else {
            this.candidates.remove(network);
            use(best(this.manager, this.candidates));
        }
    }

    @Override
    public synchronized void onLinkPropertiesChanged(Network network, LinkProperties properties) {
        if (!Objects.equals(network, this.network)) {
            return;
        }
        Link old = this.link;
        Link updated = linkOf(properties);
        this.link = updated;
        if (old != null && (!Objects.equals(old.name, updated.name) || !updated.ipv4.containsAll(old.ipv4))) {
            this.onChange.run();
        }
    }

    private synchronized void use(Network network) {
        if (Objects.equals(network, this.network)) {
            return;
        }
        this.network = network;
        LinkProperties properties = network == null ? null : this.manager.getLinkProperties(network);
        this.link = properties == null ? null : linkOf(properties);
        this.onChange.run();
    }

    private Link linkOf(LinkProperties properties) {
        String interfaceName = properties.getInterfaceName();
        LinkedHashSet<Inet4Address> ipv4 = new LinkedHashSet<>();
        for (LinkAddress linkAddress : properties.getLinkAddresses()) {
            InetAddress address = linkAddress.getAddress();
            if (address instanceof Inet4Address) {
                ipv4.add((Inet4Address) address);
            }
        }
        boolean ipv6 = false;
        for (RouteInfo route : properties.getRoutes()) {
            if (route.isDefaultRoute() && route.getDestination().getAddress() instanceof Inet6Address) {
                for (LinkAddress linkAddress : properties.getLinkAddresses()) {
                    InetAddress address = linkAddress.getAddress();
                    if (address instanceof Inet6Address && !address.isLinkLocalAddress()) {
                        ipv6 = true;
                        break;
                    }
                }
            }
            if (ipv6) {
                break;
            }
        }
        return new Link(interfaceName, ipv4, ipv6);
    }

    public static Network underlying(ConnectivityManager manager) {
        Network active = manager.getActiveNetwork();
        if (active != null && rank(manager, active) >= 0) {
            return active;
        }
        List<Network> all = new ArrayList<>();
        for (Network network : manager.getAllNetworks()) {
            all.add(network);
        }
        return best(manager, all);
    }

    private static Network best(ConnectivityManager manager, Collection<Network> networks) {
        Network best = null;
        int bestRank = -1;
        for (Network network : networks) {
            int rank = rank(manager, network);
            if (rank >= 0 && rank > bestRank) {
                best = network;
                bestRank = rank;
            }
        }
        return best;
    }

    static int rank(ConnectivityManager manager, Network network) {
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        if (capabilities == null || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return -1;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return 3;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return 2;
        }
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? 1 : 0;
    }
}
