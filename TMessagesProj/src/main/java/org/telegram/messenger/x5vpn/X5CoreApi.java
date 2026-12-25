package org.telegram.messenger.x5vpn;

import java.lang.reflect.Method;

/**
 * The one core call the stock AAR does not export, reached without a compile-time dependency.
 *
 * <p>{@code com.hiddify.core.HiddifyCoreKt} of the pinned upstream build is the entire interface:
 * {@code setup / setupWithPlatform / start / stop / pause / wake / wakeNow / cancelStart / close /
 * redirectStderr / setCoreStoppedListener / getServerPublicKey / addGrpcClientPublicKey /
 * setMemoryLimit / findConnectionOwnerUid} and the libbox helpers. There is no way to hand the core
 * its Hiddify options, and without them {@code enable-tun} stays false, so the core never builds a
 * TUN inbound ({@code v2/config/builder.go:671}) and never calls {@code openTun}. The official app
 * sets it over gRPC; our core runs with {@code SetupMode_OLD}, which starts no gRPC server, so the
 * repository adds the export itself — {@code core-aar/ffi/x5_hiddify_settings.go}, built into the AAR
 * by {@code tools/build_core_aar.sh}, which fails the build when the name is missing from the
 * produced {@code classes.jar}.
 *
 * <p>Reflection rather than a direct call, on purpose: the app then compiles against both the stock
 * and the patched AAR, and a phone running an APK whose core lacks the export sees this sentence as
 * the failure instead of a {@code NoSuchMethodError} crash. The AAR is rebuilt in the same CI run as
 * the APK, so in the shipped build the method is always there.
 */
final class X5CoreApi {

    private static volatile Method changeSettings;
    private static volatile boolean resolved;

    private X5CoreApi() {}

    private static synchronized void resolve() {
        if (resolved) return;
        try {
            Class<?> kt = Class.forName("com.hiddify.core.HiddifyCoreKt");
            for (Method m : kt.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 1 && p[0] == String.class
                        && m.getName().toLowerCase().contains("hiddifysettings")) {
                    m.setAccessible(true);
                    changeSettings = m;
                    break;
                }
            }
        } catch (Throwable ignored) {
            // no such class at all: an older AAR, or one whose JNI failed to load
        }
        resolved = true;
    }

    /** Whether this build's core can be told that it is a VPN. */
    static boolean hasSettingsApi() {
        resolve();
        return changeSettings != null;
    }

    /**
     * Sends {@link X5CoreConfig#hiddifySettings()} to the core.
     *
     * @return null when the core accepted it, otherwise the reason — never an empty string.
     */
    static String applyHiddifySettings(String json) {
        resolve();
        Method m = changeSettings;
        if (m == null) {
            return "this build's core has no settings API: the AAR was not built from "
                    + "core-aar/ffi/x5_hiddify_settings.go, so it can never open a tunnel";
        }
        try {
            m.invoke(null, json);
            return null;
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            String msg = c.getMessage();
            return "core refused the VPN options: " + (msg == null ? c.getClass().getSimpleName() : msg);
        }
    }
}
