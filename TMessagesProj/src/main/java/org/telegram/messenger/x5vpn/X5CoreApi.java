package org.telegram.messenger.x5vpn;

/**
 * The one core call the stock AAR does not have, and the reason every build of this feature failed.
 *
 * <p>{@code com.hiddify.core.HiddifyCoreKt} of the pinned upstream build is the whole interface:
 * {@code setup / setupWithPlatform / start / stop / pause / wake / wakeNow / cancelStart / close /
 * redirectStderr / setCoreStoppedListener / getServerPublicKey / addGrpcClientPublicKey /
 * setMemoryLimit / findConnectionOwnerUid} and the libbox helpers. Nothing in it hands the core its
 * Hiddify options, and without them {@code enable-tun} stays false, so the core never builds a TUN
 * inbound ({@code v2/config/builder.go:671}) and never calls {@code openTun}. The official app sets
 * it over gRPC; our core runs at {@code SetupMode_OLD}, which starts no gRPC server. So the
 * repository adds the export itself — {@code core-aar/ffi/x5_hiddify_settings.go}, built into the AAR
 * by {@code tools/build_core_aar.sh}, which fails the build when the name is missing from the
 * produced {@code classes.jar}.
 *
 * <p><b>Why this is a direct call and not a lookup by name.</b> The first version of this file found
 * the method with {@code Class.forName("com.hiddify.core.HiddifyCoreKt")}. That cannot work in a
 * release APK, and the shipped artifact proved it: the AAR's own consumer rules
 * ({@code proguard.txt}, 93 bytes) keep only
 *
 * <pre>-keep class com.hiddify.core.Native { *; }
 * -keep interface com.hiddify.core._Callback { *; }</pre>
 *
 * so R8 renames everything else. Searching the seven {@code classes*.dex} of the built APK:
 * {@code HiddifyCoreKt} 0 times, {@code changeHiddifySettings} 0 times, {@code openTun} 0 times,
 * {@code onCoreStopped} 0 times — while the string literals of our own code in the same classes are
 * there. A name lookup would have failed on the phone and reported "no settings API" on a core that
 * does have it. A compiled reference is renamed on both sides together, which is why the rest of
 * this package calls {@code HiddifyCoreKt} directly and so does this.
 *
 * <p>Hiddify's own client documents the same trap: it stopped using reflection to find its gRPC
 * client class because "a release build's R8 renaming broke" it (BoxService.sendStartOptions).
 */
final class X5CoreApi {

    private X5CoreApi() {}

    /** Whether this build's core can be told that it is a VPN — a linked method is a build fact. */
    static boolean hasSettingsApi() {
        return true;
    }

    /**
     * Sends {@link X5CoreConfig#hiddifySettings(X5WarpAccount)} to the core, between setup and start.
     *
     * @return null when the core accepted it, otherwise the reason — never an empty string.
     */
    static String applyHiddifySettings(String json) {
        try {
            com.hiddify.core.HiddifyCoreKt.changeHiddifySettings(json);
            return null;
        } catch (NoSuchMethodError e) {
            // Only an APK paired with an unpatched AAR can get here; the app workflow builds both
            // in one job and the AAR step fails without the export, so this is a packaging accident.
            return "this build's core has no settings API: the AAR was not built from "
                    + "core-aar/ffi/x5_hiddify_settings.go, so it can never open a tunnel";
        } catch (Throwable t) {
            // sing-ffi turns the Go error into a thrown GoException; its text is the reason.
            Throwable c = t.getCause() != null ? t.getCause() : t;
            String msg = c.getMessage();
            return "core refused the VPN options: "
                    + (msg == null ? c.getClass().getSimpleName() : msg);
        }
    }
}
