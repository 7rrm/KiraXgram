# CameraXDualSource recovery

APK class `ᶂ` (`C0633`), classes6.dex. The raw APK recovery bundle preserves
its original decompilation. `tools/recovery/restore_dual_camera.py` records the
mechanical remapping; synthetic callback receiver fields are replaced by the
actual enclosing instance. Session construction now supplies its explicit owner.

Recovered behaviors: concurrent front/back capability discovery, 50 ms rebind
coalescing, provider/lifecycle binding, per-camera SurfaceTexture provisioning
and release, front/rear session lookup, focus/metering, orientation calculation,
linear zoom, exposure normalization expression, and teardown/error callbacks.
The no-op legacy Camera1 methods in Session are present in the APK, not substitutes
for unimplemented CameraX recording. Recording uses CameraView's existing GL path.

## Controller bindings still required

The controller itself is still missing. These names are obligations for its
future port, NOT implementations or proof the app compiles:

| APK controller method | Source binding |
|---|---|
| m3768(Context,Camera,boolean) | attachExternalCamera |
| m3824() | detachExternalCamera |
| m3808() | notifyCameraReady |
| m3764() | usesCaptureRequestOptions |
| m3777(Camera,boolean,int) | applyCaptureRequestOptions |
| m3718(CameraInfo,boolean) | getInitialZoomRatio |
| lifecycle ᬕ / ⷊ | start / destroy |

`CameraXController.CameraLifecycle` remains an unresolved dependency. No stub was
added to hide this. Existing VideoMessagesHelper also requires setTorchIntensity.

## Unresolved validation

The decompiled exposure expression performs integer division before returning a
float. It is retained until the DEX instruction order can be checked; assuming
that the APK uses floating-point division would not be evidence-based recovery.
Android API typechecking, concurrent camera/device testing, capture-request
behavior and visual parity are pending. Java grammar/presence tests are not them.
