# CameraXController application-source reconstruction

APK class `ଔ`, classes6.dex, with lifecycle and still-image callback dependencies
from classes.dex. Reference APK SHA-256:
`5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`.

The controller is now in the application source set, not represented by a marker,
empty controller or throwing decompiler-stub bodies. Internal fNNNN/mNNNN labels
are retained where semantic renaming would add risk. Restored implementation
includes provider/extensions initialization, use-case binding and fallback,
preview/photo/video, external/concurrent cameras, focus/exposure, capture options,
torch strength and main-module torch fallback, physical lens ratios, ultrawide
switching, zoom state listeners, metadata/thumbnail finalization and teardown.

## Repairs beyond renaming

- Kotlin camera settings are mapped through 48 exact retained metadata accessors.
- Anonymous synthetic receiver fields are replaced only if they are NOT actual
  fields declared by the outer class; blanket replacement would corrupt access.
- The image callback and lifecycle reuse separately recovered implementation.
- Physical lens field-of-view repair restores sensor orientation/active-array
  selection lost in the malformed decompiler branch join.
- Video thumbnail DEX proves the mirror branch requires a NON-null bitmap and
  mirror flag. The decompiled `bitmap == null && mirror` would dereference null.
- Metadata retriever/file-stream cleanup and branch-joined exception variables
  are reconstructed without duplicated catch blocks or out-of-scope variables.
- Capture request/recorder types use ImageCapture and VideoCapture<Recorder>,
  not the decompiler's over-widened UseCase/VideoOutput types.
- Initial-zoom failure returns the original default 1, rather than reading an
  uninitialized Java local variable.
- Focus wrapper explicitly converts int coordinates to float before delegation;
  giving both recovered methods the same public name must not create recursion.

Selected raw instructions for the branch repairs are in
`evidence/controller-repaired-methods-dex.txt`. No original developer secret or
feature-entitlement check is involved in this camera controller recovery.

## What was actually compiled

javac 21 compiled the controller, CameraXLifecycle, CameraXImageCaptureCallback,
CameraZoomMath, the existing JpegImageUtils and original Telegram camera Size
against official Android API 36 and real CameraX 1.6.2 jars (core, camera2,
lifecycle, extensions, video), AndroidX core and lifecycle API jars.

**Telegram/Kotlin integration collaborators were replaced by local-only test
stubs**: logger/dispatch, app context, image cache/thumbnail helper, controller
consumers, CameraXUtils, config accessor declarations and other small glue types.
That check catches controller-local Java errors and CameraX API mismatches. It
is NOT compilation against the complete app, resolved Gradle dependencies,
resource generation, R8, native builds, device tests or a parity proof. A subsequent paired check also compiles the real recovered slider; its
Telegram/theme/glass collaborators still use local-only fixtures.

`prepare_controller_api_check.py` reproduces those clearly marked test stubs in
a chosen SCRATCH directory; do not place them in the application tree. It uses
actual app source for the recovered controller/helpers and JpegImageUtils.

## Reproduction and limitations

1. Obtain the classes6-only C0425 raw class from the previous recovery bundle.
2. Run `remap_camera_controller.py RAW CANDIDATE` with javalang installed.
3. Run `repair_camera_controller.py CANDIDATE`. Output matches application code
   except for the attribution header. Never integrate the first stage alone.
4. For the narrow check, provide official jars separately, generate fixtures with
   `prepare_controller_api_check.py SCRATCH`, then javac SCRATCH/src with those jars.

Public constant/annotation names are reconstructed from retained consumers;
rendering and effects choices still need a device check. Video thumbnail error
paths, capture failure recovery and lens switching need integration/runtime
validation. Required-source presence is now 14/17, NOT proof the app builds.
