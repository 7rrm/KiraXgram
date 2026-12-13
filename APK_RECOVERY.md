# APK implementation recovery — still incomplete

Reference: Cherrygram 11.7.0 / Telegram 13.4.6, public source
`254241cfe5aa1ee6b73c991c4cd6818cc2c932c4`.
APK SHA-256: `5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`.

## Integrated local source (12 files, 9 required entry points)

| Component | APK class | State |
|---|---|---|
| WindowBlurHelper | yqi, classes5 | Reconstructed; DECAL verified in bridge bytecode |
| MessageMenuReactionsGlass | xx5, classes5 | Reconstructed height selection, alpha compensation, window opacity |
| RecoveredMenuMaterial | yv5, classes5 | Reconstructed renderer; no device screenshot proof |
| RecoveredMenuProviders | ᛉ factories, classes5 | Recovered provider settings; theme names mapped from czf registry |
| GlassPopupBackground | uw1, classes5 | Reconstructed padding-aware popup drawable |
| MessageMenuCompactView | wv5, classes6 | Reconstructed actions and unchanged entitlement checks |
| FilterTextEngine + MessagesFilterHelper | pp6, classes6 | Reconstructed; broken exclusion branch repaired against DEX |
| FoldersHelper | jb1, classes5 | Reconstructed layout, blur captures and delayed entitlement check |
| CGProfileMusicBeat | Γ, classes.dex | Reconstructed PCM detector and listener dispatch |
| MainTabsPreviewCell | bu4, classes6 | Reconstructed drag reorder and persistence |
| VideoMessagesHelper | n8h, classes5 | Reconstructed flash/exposure/switch helpers; CameraX dependency still missing |

The provisional reaction-provider adaptation from the previous commit has now
been replaced by a recovered provider. That resolves the known settings mismatch,
**not** the need for rendering/device verification. Global theme files unchanged.

## Extracted, but not ready for Gradle sources

CameraXController (ଔ), CameraXDualSource (ᶂ), CherryZoomSliderView (ߐ),
RoundVideoCameraXController (ksb), CGProfileAvatarEffectsLayout (ዶ),
CGProfileGiftsView (㜭), and MessageMenuHelper (jw5) have recovered raw Java output.
They still need member/type mapping and typechecking against this source tree.
The menu's two missing bodies now have decompiler output after a local tool fix,
but retain invalid inferred types/branches. They are **not** repaired source yet.
Raw outputs remain in the separate local recovery archive, not the application.

Extra.kt is intentionally not reconstructed using original developer keys.
Project-owned API/Firebase/signing configuration is a separate prerequisite.
The unused/ignored InstantCameraSwitchTransition filename has no established
standalone mapping; ignored filenames alone do not prove a class survives R8.

## Tests actually executed

`bash tools/test_recovered_algorithms.sh` compiles the real, dependency-free
FilterTextEngine and CGProfileMusicBeat implementations with javac and runs:

- 13 text-engine assertions: phrases, delimiters, transliteration, exact matching,
  word expansion, merging, Arabic and UTF-16 offsets.
- 23 PCM/music assertions: five encodings, silence, malformed formats, listener
  deduplication/removal, nonfinite values, buffer position preservation, bass pulse.
- All 12 reconstructed source files pass a Java grammar parser (javalang).

These are **not** a full Java/Android typecheck, device test, performance result
or visual parity proof. UI and configuration integration still require testing.
The updated source-input guard reports **9/17** required entry points present,
with **8 missing**, instead of checking only the original short six-file list.
No known decompiler-stub bodies were inserted into the build source tree.

## Build attempt and environment

- Gradle wrapper 9.9.2 downloaded and starts successfully.
- Installed a local Java 21 toolchain; original Java 11 cannot run this build.
- Restored exactly pinned media `393837e1b6f2591d0fa943c176fefeb5952955ad` and
  jlatexmath `7f5bf74af829081093b01155dbdd85acd2ee7c90` submodules for diagnostics.
- An initial attempt exhausted the chosen metaspace budget. Retried with a
  single worker and adjusted process-only memory settings (no workflow change).
- Latest attempt reaches configuration of `:TMessagesProj` and **fails because
  no Android SDK is installed/configured**. It does not reach app compilation.
- Missing source inputs independently remain a blocker even with an SDK.
- No APK was produced. No CI success or runtime success is claimed.

No original developer secrets or donor lists were added. No entitlement checks
were removed or forced true. Existing MeeroX v269 was not edited. See
`docs/recovery/symbol-evidence.md` for the matching evidence and remaining caveats.

## Continuation update (supersedes the counts/environment above)

Recovered and integrated CGProfileAvatarEffectsLayout, CGProfileGiftsView and
its additional dependency CGProfileGiftPhysics. Now **15 reconstructed Java
files**, **11/17 required entry points present**, **6 missing**. Pure Java tests:
13 text + 23 music + 11 gift physics = **47 passing assertions**.
See docs/recovery/profile-effects.md for mappings and remaining validation limits.

Installed SDK platform 36, build tools 36.0.0, platform tools, NDK 27.2.12479018.
The SDK-location failure is resolved locally. An actual configuration attempt
then exposed incompatible ndk.abiFilters plus splits.abi filters in Huawei and
Standalone projects. Disabled redundant splits; the arm64-only NDK filter stays.
Next configuration attempt exhausted its 384 MiB heap in media's Gradle Kotlin
scripts. A 768 MiB heap / 448 MiB metaspace retry was started; consult the latest
build log for its final outcome. No app compilation or APK success is claimed.

GitHub authentication was subsequently authorized for this task. Previously
local commits through 046acc4 were successfully pushed. No credential is stored
in the repository or its Git configuration.

## Dual-camera continuation

CameraXDualSource is now remapped into the application source with its Session
implementation and a reproducible remapping script. This makes **12/17 entry
points present**; **5 remain missing**. It is not independently usable before
CameraXController is recovered. See docs/recovery/dual-camera.md for controller
bindings and an unresolved decompiler arithmetic ambiguity. All 47 existing
algorithm assertions pass; no Android compile success is claimed.

The public CI run for a941073 completed failure at the required-source guard
(49094679879); it did not attempt Gradle or produce an APK. The currently available
workspace no longer contains the prior SDK/JDK caches or full local build state.
Sources were restored from the existing remote rather than treating the truncated
workspace as a complete checkout. The remote already includes the profile work.

## Camera arithmetic / DEX verification update

Re-downloaded the official APK and verified its original SHA-256. DEX proves a
floating-point exposure division that the decompiler had incorrectly emitted as
integer division. Corrected the dual-camera source and regeneration script.
Recovered CameraZoomMath as an additional supporting implementation, with 21
passing regression assertions (68 total across all algorithm tests). Recovered
an exact map of 48 camera-setting accessors from 24 retained Kotlin properties,
and located the separate lifecycle class in classes.dex. Evidence and tools are
in docs/recovery/camera-math.md and tools/recovery. Controller/slider recovery is
still incomplete; 12/17 required entry points remain present. No APK is claimed.

## Cross-DEX controller dependencies

Recovered the controller's omitted nested lifecycle and image-capture callback
bodies using classes.dex + classes6.dex. CameraXLifecycle now supplies the real
lifecycle owner used by CameraXDualSource. It passes a narrow javac 21 typecheck
against Android API 36 and real Lifecycle 2.1.0 API jars. The image callback's
CameraX 1.6.2 method signatures were inspected, but it has NOT been compiled as
part of the application. Neither component is a substitute controller, and the
main controller still needs integration. The five missing required entry points
remain missing; no claim of a complete or successful APK build is made. Detailed
provenance and reproduction notes: docs/recovery/controller-dependencies.md.

## Controller + slider continuation (supersedes older missing counts above)

CameraXController and CherryZoomSliderView are now reconstructed in the actual
application source set. Required-source presence is **14/17**; remaining:
Extra, MessageMenuHelper, RoundVideoCameraXController. They are real recovered
implementations, not source-guard markers. The controller and slider compile
together with real Android36/CameraX1.6.2/dynamicanimation1.0.0 APIs and local-only
Telegram/Kotlin collaborator stubs. This limited check is NOT full app compile,
APK generation, runtime tests or visual parity. The 68 algorithm assertions pass.
See docs/recovery/camera-controller.md and camera-slider.md for exact repairs,
evidence, scope limits and reproducible transformations. Full CI remains blocked
until the other three implementations are restored and integration is validated.

## Round CameraX + Extra continuation (supersedes earlier counts)

Restored RoundVideoCameraXController into application sources, compiling it with
real existing codec/GL/overlay/writer helpers and actual CameraX APIs under the
explicitly limited local fixture check. Restored Extra.java public user-facing
functions and isolated project-owned API/signing/integrity configuration; original
developer credentials were NOT imported. Configuration is still required and
fails closed rather than pretending the app is deployable. The opaque original
integrity-name mapping is NOT claimed recovered; see docs/recovery/extra.md.

Inventory now **16/17**. MessageMenuHelper is still missing; 85 algorithm
assertions pass. Full app/Gradle/device/APK validation has NOT succeeded. New
provenance and limitations: docs/recovery/round-camerax.md and extra.md.
