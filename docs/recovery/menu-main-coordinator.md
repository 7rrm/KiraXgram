# Main MessageMenuHelper recovery

## Provenance and implementation

`MessageMenuHelper.java` is a manually repaired, typed adaptation of Cherrygram 11.7.0 APK class `Ljw5;`, not the unmodified malformed JADX candidate and not an empty compatibility facade. Official APK SHA256:

`5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`

Java is intentional: the existing `tools/check_source_inputs.py` supports Java/Kotlin alternate implementations without modification. There is no duplicate Kotlin helper and the inventory guard has not been weakened.

Recovered entry-point families (candidate method names are navigation aids, not stable upstream names):

| APK candidate | Typed recovery |
| --- | --- |
| m441, m500, m522, m454 | per-account instance; SDK + Premium + marketplace-account + configured-enable gate; TTL action exclusion; native-blur preference |
| m426, m477, m524 | themed gap color, non-Monet gap visibility, real GapView |
| m476, m480, m484, m515, m516, m517 | long-press timing, grouped pivots, held single-cell press and canvas transform through PressController |
| m521, m487, m505, m483 | measured scroll/stack assembly, clone/action/album, temporary group caption, protected-message and send-price notices |
| m493, m503 | real text-selection overlay, tap handling and disposal |
| m475, m479, m498, m510, m518, m519, m523, m526 | chat-list touch cancellation, drag threshold, recursive hit testing, pressed feedback and click dispatch |
| m482, m502 | source-cell/image visibility and grouped album restoration |
| m485, m492, opening pre-draw listener | typed geometry, spring transition, copy-in-chat rendering, rounded clips, avatar and window progress |
| m501 and RunnableC0030 | keyboard hiding, three stable IME frames before status-bar hide, bounded polling with cancellation |
| m512, m490, m496 | animated/immediate close, source-row relookup, video return, caption/keyboard/status-bar restoration, callback drain and reference cleanup |

The main helper now assembles the previously recovered CloneOwner, AlbumView, CloneCell/Factory, DelegateBridge, PopupContainer, ScrollView, SelectionController, VideoHandoff, TransitionFrame/Geometry/Animator and PressController. Closing disposes selection observers and video, restores album delegates, resets press pivots/layers, cancels pending pre-draw/keyboard work and drains queued actions only after cleanup. Its public Java caller contract is compile-checked by `MessageMenuMainApiFixture.java`.

## Entitlement mapping, checked against DEX

The APK's main entitlement method requires SDK >= 30, PremiumLicense `ios_message_menu`, `CherrygramMessagesConfig.vA()` and a delegated boolean. Additional DEX inspection resolved that boolean: `Lឣ;->ஓ()Z` reads delegate field `₵`, initialized from `CP_BlurMessageMenuBackground`. The `<clinit>` property descriptor is `getBlurMessageMenuBackground()Z`. All four conditions are retained; no license or server check is bypassed.

Main `ϡ()` negates active theme `isMonet()`; the theme's DEX predicate compares Monet Dark, Monet Light and Monet AMOLED. `showGap()` uses the real Theme API, not an invented theme test.

## Verification scope

- 474 independent JVM arithmetic/policy assertions pass.
- 31 collaborator-fixture assertions pass.
- Narrow Android 36 API compilation now includes the production main helper, window-blur helper, all recovered menu collaborators and the Java caller-contract fixture. It passes with optional Kotlin annotation/deprecation warnings.
- The unchanged source-input inventory now finds all 18 required entry points without known decompiler-error markers.

**These results do not establish a successful full Android build or on-device rendering/interaction parity.** The main compile stage still supplies Telegram/configuration fixtures. A full Gradle/APK run is required, with the project's real deployment and signing configuration.

## Adaptation boundaries / remaining device validation

The implementation uses direct Canvas drawing instead of the APK's optional API29 RenderNode cache, preserving drawing semantics without the cache. Empty/incomplete groups have a safe single-cell pivot fallback. MaxHeightLinearLayout uses bounded AT_MOST measurement for unconstrained dimensions. Close geometry resamples the live row, but the APK's extra pre-draw rebind path for pin/round-playback layout mutations is not yet reproduced exactly. IME/insets, avatar clipping, grouped documents, footer swipe-back sizing and playback-return transitions must be exercised on device. These are fidelity/validation items, not evidence of APK success.

Never use original-developer Telegram API keys, signing identities or other secrets extracted from the APK to configure this independent build.

## Full build attempt after this recovery

Initialized the pinned media3 (`393837e1b6f2591d0fa943c176fefeb5952955ad`) and jlatexmath (`7f5bf74af829081093b01155dbdd85acd2ee7c90`) submodules. Installed a real Android SDK platform 36, build tools 36.0.0, platform tools, NDK 27.2.12479018 and CMake 3.22.1. Media3 additionally installed its own required NDK 28.2.13676358. These are local toolchain caches, not committed binaries.

A Gradle attempt with 256 MiB metaspace exhausted metaspace and was stopped. Retrying with 512 MiB metaspace and in-process Kotlin compilation eliminated that failure. A subsequent **real** `:TMessagesProj_AppStandalone:assembleAfatStandalone` run progressed through 271 tasks (200 executed, 58 cached, 13 up-to-date) and failed after 4m35s at `:TMessagesProj:verifyKiraXgramDeployment` with:

```
Configure your own KIRAX_TELEGRAM_API_ID
```

The project's deployment/signing inputs are not available locally. This guard was not disabled; no dummy IDs or original-developer secrets were supplied. The app's main Java/Kotlin integration compilation was not reached. There is no APK from this run. Local diagnostic logs are `/home/user/KiraXgram-main-assemble.log` and `/home/user/KiraXgram-main-compile-retry.log`.
