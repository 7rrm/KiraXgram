# Actual controller nested-body recovery

A classes6-only extraction omitted `ଔ$ጚ` (lifecycle) and `ଔ$ະ` (image callback),
because both bodies are in **classes.dex**. A bounded two-DEX decompilation now
recovers both complete bodies. The full APK attempt exhausted a 768 MiB Java
heap during the usage pass; it produced no source and was not treated as success.
The smaller classes.dex + classes6.dex pass completed successfully at 640 MiB.

The retained lifecycle enum names resolve earlier uncertainties: initial/stop
CREATED, start RESUMED, teardown DESTROYED. All three transition helpers catch
IllegalStateException, and stop refuses to resurrect an already destroyed owner.
CameraXLifecycle reconstructs this real LifecycleRegistry owner.

CameraXImageCaptureCallback reconstructs the omitted image path: capture image
rotation, conditional EXIF orientation read, front-face axis selection, conversion
using the existing JpegImageUtils, JPEG output, EXIF timestamp/orientation save,
ImageProxy cleanup, and completion posted to UI. Request errors run cleanup
without falsely reporting success. The original anonymous callback uses the
controller's front-face flag when it runs; the extracted helper takes a BooleanSupplier
and reads it when processing the image. Its eventual controller callsite should
supply this::isFrontface, not a snapshot taken when the request was submitted.

Both files are supporting implementations; neither is represented as the missing
CameraXController entry point. They are not yet wired into that absent controller.
Do not count them as a ready camera implementation. Android typechecking,
capture failure-path/device testing and end-to-end recording remain pending.

The original callback bodies (including decompiler imperfections) are preserved
in evidence/controller-nested-classes.md. CameraX 1.6.2 is pinned in this project.
No original developer secrets or entitlement changes are involved.

## Narrow compilation actually performed

CameraXLifecycle.java compiled with javac 21 against Android API 36 android.jar,
androidx.lifecycle:lifecycle-common:2.1.0, lifecycle-runtime:2.1.0 and
androidx.annotation:annotation:1.2.0. No fake LifecycleRegistry or Android stubs
were authored for that check (the Android SDK android.jar itself is the official
API stub jar). This is not a full application or resolved Gradle-classpath build.

The CameraXImageCaptureCallback API calls were checked with javap against the
project's camera-core 1.6.2 AAR. That inspection is NOT a Java compilation of the
callback. Its AndroidUtilities, FileLog and JpegImageUtils integration still needs
the full application build.

CameraXDualSource now uses the real standalone CameraXLifecycle. The future
CameraXController constructor must accept that owner (or a LifecycleOwner),
while CameraXView's expected nested CameraLifecycle can extend this class.
There is no newly introduced pretend controller class or empty method body.
