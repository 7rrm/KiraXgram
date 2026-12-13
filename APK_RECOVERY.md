# APK implementation recovery — work in progress

Reference: Cherrygram 11.7.0 / Telegram 13.4.6, source
`254241cfe5aa1ee6b73c991c4cd6818cc2c932c4`.
APK SHA-256: `5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`.

## Integrated locally

- `WindowBlurHelper.java`: APK `yqi`, classes5. Recovered status-bar,
  RenderEffect and dim-overlay behavior; named methods against public callsites.
  The obfuscated TileMode accessor was verified in DEX instructions: **DECAL**,
  not CLAMP. Negative radius means 95 physical pixels; nonnegative radius is dp.
- `MessageMenuReactionsGlass.java`: APK `xx5`, classes5. Recovered height-based
  material selection, main-panel alpha compensation and window opacity ramp.
- `RecoveredMenuMaterial.java`: APK `yv5`, classes5. Recovered path rendering,
  shadow, edge-gradient caching, outline and pre-Android-12 opacity fallback.

**Important adaptation:** the renderer's provider factory currently uses public
`BlurredBackgroundProviderImpl.messageMenuReactionsBackground`. Inspection of
APK factory `ᛉ.ኤ` proves that its settings differ from that public factory
(e.g. stroke settings and compact-mode overrides). This is a provisional source
integration, **not visual parity**. Do not mark recovery complete or promote
this build before restoring/verifying that provider and testing on-device.
No global theme/provider behavior was modified.

## Extracted but not integrated

- `pp6`: MessagesFilterHelper, 586 decompiled lines.
- `wv5`: MessageMenuCompactView, 243 decompiled lines.
- `jb1`: FoldersHelper, 162 decompiled lines.
- `jw5`: MessageMenuHelper, 5039 decompiled lines, two failed methods.
  Default, simple-mode and no-inline/no-debug/high-type-limit decompilation
  have not repaired those two bodies. They require bytecode-guided reconstruction.

The raw recovery archive is kept outside this repository; it is not included
in Gradle sources. No developer credentials, donor lists or entitlement bypass
are part of this recovery. Other missing camera/profile/Extra files still block
building the application. The source-input guard intentionally remains active.

## Verification and limits

All three integrated Java files passed a Java grammar parser (javalang).
This is **not a Java typecheck, Android build, device test or screenshot match**.
No APK has been produced by this recovery. Existing MeeroX v269 was not edited.
