# Main-menu transition and press recovery

These production collaborators are recovered from the official 11.7.0 APK's `jw5` implementation. They are not yet a replacement for the missing main `MessageMenuHelper.kt` coordinator, and do not clear the source-input guard.

## Recovered collaborators

- `MessageMenuTransitionMath`: independent snapshot-to-snapshot source/preview geometry, scale clamp, media crop and corner conversion.
- `MessageMenuTransitionGeometry`: Android/Telegram snapshot adapter, including grouped document and album geometry.
- `MessageMenuTransitionFrame`: preview, popup, reactions, avatar, rounded clipping, video and quantized blur progress updates.
- `MessageMenuSpring`: spring response and settling duration sampled using the APK's six-sample tolerance rule.
- `MessageMenuTransitionAnimator`: opening spring, delayed menu/reaction reveal, closing source geometry resampling, video return and source visibility timing.
- `MessageMenuPressController`: grouped-cell pivot union, long-press scale animation, held-press suppression of release, restoration of original unit scale/default pivot. Recovery adds an empty-group fallback and nonnegative duration clamp for defensive handling of incomplete layout/platform timing.

The press controller receives an explicit `allowed` decision. It does not make or weaken feature entitlement decisions. Transition blur callbacks require a real coordinator implementation; passing a callback does not establish that the window blur lifecycle has been restored.

## Evidence and verification

Reference: official APK SHA256 `5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`; main class `Ljw5;`, spring utility `Lᅴ;`. Geometry was checked against the full DEX instruction stream, not just malformed JADX output. Press paths correspond to candidate methods m494/m495/m508/m515/m517 and cancellation listener C0029.

Commands run:

```
bash tools/test_recovered_algorithms.sh
JAVA_HOME=/home/user/.cache/jdk bash tools/recovery/check_menu_api.sh '/home/user/.cache/camera-api/*'
```

Results: 474 independent JVM assertions in twelve groups, including 107 geometry and 127 spring assertions; 31 collaborator-fixture assertions; narrow production-collaborator Android API compilation passes. Two optional Kotlin annotation warnings and a preexisting deprecated API note remain. The press controller is compile-checked only: no on-device press interaction test was run.

This is **not** a full app compile, on-device integration test, successful workflow or generated APK.

## Remaining integration

The main coordinator still needs typed assembly of clone/album/selection/video, measured pre-draw layout, real chat and source restoration, native blur/keyboard/status-bar lifecycle, drag-to-select/long-press touch handling and cleanup/queued callbacks. Do not add an empty helper or disable the source guard to obtain a green build.

Additional DEX mapping confirmed during this work: main `ϡ()` returns the negation of the active theme's `isMonet()` predicate. The referenced theme predicate compares the names Monet Dark, Monet Light and Monet AMOLED. This is evidence for the existing theme API, not permission to relax the main entitlement condition.
