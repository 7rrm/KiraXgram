# RoundVideoCameraXController reconstruction

Source: `Lksb;`, official 11.7.0 classes.dex. Application implementation now
contains the full restored provider/lifecycle, sequential and concurrent-camera
binding, frame-time watchdog, camera/lens switching, zoom smoothing, focus,
torch, GL/codec segment setup, A/V synchronized start, stop and teardown bodies.
No decompiler throw-stub or marker controller is used. Internal mNNNN/fNNNN
labels remain to avoid speculative semantic renaming.

## Evidence-based repair

Cross-decompilation method mapping uses the original Unicode member labels,
restricted to TOP-LEVEL methods (nested interface methods repeat labels and
must not overwrite this map). Config getters/setters reuse the exact delegated
property map. Controller methods reuse the existing recovered controller map.

The standalone class decompilation loses/merges three trivial wrappers:

- `hsb.run -> ksb.ᨧ -> ksb.ⶥ(Exception) -> ksb.Ჷ(Exception)`;
  the final body is recovered m9424, GL dual-active error fallback.
- `yrb.onSurfaceRequested -> ksb.ᑬ -> ksb.Ṥ(info,request)` and
  `zrb.onSurfaceRequested -> ksb.ᴸ -> ksb.ࢬ(info,request)` both delegate to
  `ksb.㐄(request,info)` (m9403); argument order is intentionally reversed.
- The single-input provider similarly calls m9426(request,info), not the
  decompiler's invalid argument ordering.

Actual DEX instructions checked those wrappers. The inner lens-switch callback
belongs to C1282, not the outer controller. The ultra-wide flash flag is the
existing UltraWideInfo.mainHasFlash field, not an unresolved Unicode field.

Malformed two/three-level catch joins are consolidated into explicit failure
variables or a common outer failure exit. Partial GL creation failures stop
codec and release any preview Surface before propagating; a checked codec
prepare IOException is declared and caught by the existing caller. A/V failure,
60->30fps fallback, rear-camera fallback and dual-active fallback stay present.

## Validation and limits

javac21 passed against actual Android36, CameraX1.6.2, dynamicanimation1.0.0,
AndroidX/lifecycle API jars, compiling the restored camera controller and slider
TOGETHER with actual existing RoundVideoCodecRecorder, RoundVideoGlProcessor,
RoundVideoOverlayRenderer, RoundVideoMp4Writer, RoundVideoCameraSource,
RoundVideoDiagnostics and RoundVideoSwitchTimingStore.

Local-only test fixtures stand in for Telegram app APIs, Kotlin configuration,
AudioEnhance, native Lottie/MP4 glue and the enclosing session. Session enum and
callback declaration surfaces are extracted from the actual existing sources,
not guessed. This is NOT a complete Gradle app compilation, native execution,
MP4 validity/device test or a claim of behavioral parity. Recording/stop races,
concurrent camera support and vendor fallbacks still require device validation.

Reproduction tools: remap_round_camerax.py (raw round/controller/config inputs),
then repair_round_camerax.py; prepare_controller_api_check.py SCRATCH followed by
prepare_round_api_check.py SCRATCH prepares the explicit limited javac fixture.
Do not include fixture stubs in the app or remove the source guard.
