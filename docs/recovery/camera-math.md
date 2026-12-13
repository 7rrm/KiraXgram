# Camera controller recovery: verified arithmetic and dependencies

Reference APK downloaded again from the official Cherrygram 11.7.0 release and
verified SHA-256 `5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`.
Source decompilation alone was not treated as authoritative.

CameraZoomMath recovers slider rounding, sorted/epsilon-deduplicated presets,
physical stops, default presets and controller lens-switch ratio selection. It
is a supporting component, **not** a substitute CameraXController implementation.
The app uses its exposure normalization now. Its other methods are prepared for
the unfinished slider/controller port; no claim is made that those UIs use them.

21 assertions exercise the actual arithmetic implementation with integer/half/
tenth rounding, nonfinite inputs, bounds, duplicate stops, two lens layouts and
fractional exposure. Combined dependency-free tests now total 68 passing checks.
These assertions are not an Android compilation or rendered/device parity test.

## Important newly confirmed controller dependencies

- Controller `ଔ.ʓ` has descriptor `L㛩$㔃;`: this is the separate ultrawide-info
  data used by CameraXUtils.UltraWideInfo, not a generic camera capability blob.
- Controller lifecycle `ଔ$ጚ` is in **classes.dex**, not classes6.dex. Its registry
  getter and transitions are preserved in evidence/camera-selected-dex.txt.
  Enum state names still require binding to the lifecycle library before porting.
- Camera config class is `㡭` / JADX `C0791`. Its retained Kotlin property metadata
  permits exact accessor mapping. `map_camera_config.py` produces
  evidence/camera-config-accessors.json from that class without copying any keys.

## Remaining work

CameraXController, CherryZoomSliderView, RoundVideoCameraXController,
MessageMenuHelper and project-owned Extra configuration are still missing from
the Gradle source set. Presence remains 12/17. Do not add dummy bodies, force
feature gates true or disable the guard to manufacture a successful APK.
