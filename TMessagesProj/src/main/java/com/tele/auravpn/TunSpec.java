package com.tele.auravpn;

import java.util.Collections;
import java.util.List;

/** TUN interface parameters shared by the service and the native core. */
public final class TunSpec {
    public static final String IPV4 = "10.111.222.1";
    public static final int IPV4_PREFIX = 30;
    public static final String IPV6 = "fd6e:a75c:9d1f::1";
    public static final int IPV6_PREFIX = 126;
    public static final int MTU = 1280;
    public static final TunSpec INSTANCE = new TunSpec();
    public static final String DNS = "10.111.222.2";
    private static final List<String> RESOLVERS = Collections.unmodifiableList(java.util.Arrays.asList(DNS, "fd6e:a75c:9d1f::2"));

    private TunSpec() {
    }

    public List<String> getRESOLVERS() {
        return RESOLVERS;
    }
}
