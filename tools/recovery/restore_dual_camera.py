"""Remap a retained APK decompilation; never fabricate controller method bodies."""
from pathlib import Path
import re,sys
s=Path(sys.argv[1]).read_text()
s=re.sub(r'/\*.*?\*/\s*','',s,flags=re.S)
s=s.replace('package defpackage;', '''/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * KiraXgram APK reconstruction. GPL-3.0-or-later; see ADDITIONAL_TERMS.md.
 * Controller bindings documented in docs/recovery/dual-camera.md.
 */
package uz.unnarsx.cherrygram.camera;
import androidx.core.content.ContextCompat;
import androidx.camera.lifecycle.ProcessCameraProvider;
import org.telegram.messenger.camera.CameraSessionWrapper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;''')
for a,b in {
'org.telegram.messenger.し':'org.telegram.messenger.FileLog',
'org.telegram.messenger.㔃':'org.telegram.messenger.AndroidUtilities',
'C0633':'CameraXDualSource','C0635':'Session','InterfaceC0634':'SessionCallback',
'C0425.ጚ':'CameraXController.CameraLifecycle','C0425':'CameraXController',
'ur9':'ProcessCameraProvider','vhd':'org.telegram.messenger.camera.Size',
'extends 㓿':'extends CameraSessionWrapper',
'C0791.f4503.m4815()':'CherrygramCameraConfig.INSTANCE.getCameraAspectRatio()',
'㟩.㔀':'ContextCompat.getMainExecutor','ProcessCameraProvider.ᵄ':'ProcessCameraProvider.getInstance',
'し.ز':'FileLog.e','㔃.㗪':'AndroidUtilities.runOnUIThread','㔃.ྊ':'AndroidUtilities.cancelRunOnUIThread','㔃.ᴣ':'AndroidUtilities.runOnUIThread',
'.f4114.ⷊ()':'.f4114.destroy()', '.f4114.ᬕ()':'.f4114.start()',
'.f4119.ⷊ(':'.f4119.bindToLifecycle(','.f4119.ᬕ(':'.f4119.bindToLifecycle(',
'ProcessCameraProviderVar.㐹()':'ProcessCameraProviderVar.unbindAll()',
'new ᐾ()':'new androidx.core.util.Consumer<SurfaceRequest.Result>()',
'void accept(Object obj)':'void accept(SurfaceRequest.Result obj)',
'm4408':'estimateDisplaySize','m4411':'estimateDisplaySize','m4414':'isDualSupported',
'm4419':'open','m4420':'onZoomReady','m4421':'setOnError','m4422':'findSession',
'm4423':'onProviderReady','m4424':'createPreview','m4425':'findConcurrentPair',
'm4426':'setMainFront','m4427':'closeSession','m4428':'release','m4431':'onSurfaceRequested',
'm4430':'unbind','m4432':'getMainExposureValue','m4433':'setOnMainCameraChanged',
'm4434':'getController','m4435':'rebind','m4436':'scheduleRebind','m4437':'configureCamera',
'm4438':'onOpened',
'm4448':'getWorldAngle','m4449':'focusToRect','m4451':'isSameTakePictureOrientation',
'm4453':'isInitiated','m4454':'getResolution','m4455':'getCameraId','m4456':'getCurrentOrientation',
'm4459':'setZoom','m4460':'getCurrentFlashMode','m4463':'hasFlashModes','m4464':'getNextFlashMode',
'm4465':'getDisplaySize','m4466':'destroy','m4457':'stopVideoRecording','m4458':'updateRotation',
'm4462':'getObject','m4450':'setOptimizeForBarcode','m4452':'setCurrentFlashMode','m4461':'setFlipFront',
# These names must also be used when the controller itself is ported.
'.m3808()':'.notifyCameraReady()', '.m3768(':'.attachExternalCamera(',
'.m3824()':'.detachExternalCamera()', '.m3764()':'.usesCaptureRequestOptions()',
'.m3777(':'.applyCaptureRequestOptions(', 'CameraXController.m3718(':'CameraXController.getInitialZoomRatio(',
}.items():s=s.replace(a,b)
s=s.replace('new Session(z, surfaceTexture, interfaceC0634)','new Session(this, z, surfaceTexture, interfaceC0634)')
s=s.replace('this.f3678.rebind()', 'CameraXDualSource.this.rebind()').replace('this.f4000.onProviderReady(', 'CameraXDualSource.this.onProviderReady(').replace('this.f4079.onSurfaceRequested(', 'CameraXDualSource.this.onSurfaceRequested(').replace('this.f4100.onZoomReady(', 'CameraXDualSource.this.onZoomReady(')
s=s.replace('for (CameraInfo cameraInfo3 : (List) it.next())','for (CameraInfo cameraInfo3 : (List<CameraInfo>) it.next())')
# DEX at 0x0096 and 0x00c2 converts both operands before div-float at 0x00c4.
s=s.replace('return (exposureState.getExposureCompensationIndex() - ((Integer) exposureCompensationRange.getLower()).intValue()) / (((Integer) exposureCompensationRange.getUpper()).intValue() - ((Integer) exposureCompensationRange.getLower()).intValue());', 'return CameraZoomMath.normalizeExposure(exposureState.getExposureCompensationIndex(), ((Integer) exposureCompensationRange.getLower()).intValue(), ((Integer) exposureCompensationRange.getUpper()).intValue());')
Path(sys.argv[2]).write_text(s)
