"""First-stage symbol remapping. Output is NOT valid until repair_camera_controller.py runs.
Input: classes6-only JADX class C0425, from the published APK recovery bundle.
"""
from pathlib import Path
import sys
import re,json
root=Path(__file__).resolve().parents[2]
s=Path(sys.argv[1]).read_text()
s=re.sub(r'/\*.*?\*/\s*','',s,flags=re.S)
s=s.replace('package defpackage;', '''package uz.unnarsx.cherrygram.camera;
import androidx.core.content.ContextCompat;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.annotation.IntDef;
import androidx.lifecycle.Lifecycle;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import uz.unnarsx.cherrygram.camera.roundvideo.VideoMessagesHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
import uz.unnarsx.cherrygram.core.CherrygramLogger;
''')
# Exact retained Kotlin property metadata, not field-order guesses.
config=json.loads((root/'docs/recovery/evidence/camera-config-accessors.json').read_text())
for name,row in config.items():s=s.replace('.'+name+'(','.'+row['target']+'(')
replace={
'import androidx.lifecycle.ॺ;':'',
'import org.telegram.messenger.Ң;':'','import org.telegram.messenger.ݙ;':'',
'import org.telegram.messenger.ස;':'','import org.telegram.messenger.ະ;':'',
'import org.telegram.messenger.ሏ;':'','import org.telegram.messenger.ᳬ;':'',
'import org.telegram.messenger.Ṕ;':'','import org.telegram.messenger.㔃;':'import org.telegram.messenger.AndroidUtilities;',
'C0375.InterfaceC0384':'CherryZoomSliderView.ZoomController',
'C0375.m3489()':'CherrygramCameraConfig.INSTANCE.getFixZoomSlider()',
'C0375.m3507(':'CameraZoomMath.roundLensRatio(',
'C0791.f4503':'CherrygramCameraConfig.INSTANCE','C0791':'CherrygramCameraConfig',
'AbstractC0767.C0769':'CameraXUtils.UltraWideInfo',
'AbstractC0767.m4705':'CameraXUtils.getMaxZoomRatio',
'AbstractC0767.m4706':'CameraXUtils.getDefaultWideAngleCamera',
'AbstractC0767.m4707':'CameraXUtils.getVideoQuality',
'AbstractC0767.m4713':'CameraXUtils.isWideAngleAvailable',
'AbstractC0767.m4724':'CameraXUtils.selectorForId',
'AbstractC0767.m4727':'CameraXUtils.findSeparateUltraWide',
'.f4384':'.factor','.f4385':'.mainCameraId','.f4386':'.mainMaxTorchStrength','.f4387':'.mainHasFlash','.f4388':'.cameraId',
'C0322.InterfaceC0328':'CameraXView.VideoSavedCallback','.m3332(':'.onFinishVideoRecording(',
'C0425':'CameraXController','ጚ':'CameraXLifecycle','InterfaceC0427':'LensSwitchListener','InterfaceC0429':'ExternalLensSwitchDelegate',
'm3826':'onLensSettled','m3827':'onLensSwitchStarted','m3828':'canSwitchLens','m3829':'switchLens',
'ur9':'ProcessCameraProvider','vhd':'org.telegram.messenger.camera.Size',
'new ᶽ()':'(Executor) Runnable::run','㟩.㔀':'ContextCompat.getMainExecutor',
'ProcessCameraProvider.ᵄ':'ProcessCameraProvider.getInstance',
'.f3624.ᬕ(':'.f3624.bindToLifecycle(','.f3624.ⷊ(':'.f3624.bindToLifecycle(',
'.f3624.㐹()':'.f3624.unbindAll()','ProcessCameraProviderVar.㐹()':'ProcessCameraProviderVar.unbindAll()',
'.f3609.ᴓ().ஓ()':'.f3609.getLifecycle().getCurrentState()',
'.f3609.㦗()':'.f3609.isDestroyed()', '.f3609.ᬕ()':'.f3609.start()',
'r1.ⷊ()':'r1.destroy()', 'ur9Var.㐹()':'ur9Var.unbindAll()', 'ur9Var.ᬕ(':'ur9Var.bindToLifecycle(',
'ॺ.㔃.ἄ':'Lifecycle.State.DESTROYED',
'new ະ(this, file, runnable2, runnable)':'new CameraXImageCaptureCallback(file, this::isFrontface, runnable2, runnable)',
'ະ.መ':'ApplicationLoader.applicationContext','ᳬ.ѷ':'UserConfig.selectedAccount',
'ස.㜬':'NotificationCenter.getInstance','.ᴸ(ස.㞭':'.postNotificationName(NotificationCenter.cgDestroyCameraX',
'Ṕ.ⴏ()':'SharedConfig.getDevicePerformanceClass()', 'Ṕ.㠷()':'SharedConfig.getLastLocalId()', 'Ṕ.ல()':'SharedConfig.saveConfig()',
'Ң.㧗':'FileLoader.getDirectory','ݙ.㜯':'SendMessagesHelper.createVideoThumbnail',
'ሏ.ㆂ()':'ImageLoader.getInstance()', '.ᣞ(new BitmapDrawable':'.putImageToCache(new BitmapDrawable','Utilities.ᬕ':'Utilities.MD5',
'㔃.ྊ':'AndroidUtilities.cancelRunOnUIThread','㔃.ᴣ':'AndroidUtilities.runOnUIThread','㔃.㗪':'AndroidUtilities.runOnUIThread',
'n8h.ᑔ()':'VideoMessagesHelper.isCamera60Fps()','n8h.ᖡ()':'VideoMessagesHelper.getFpsRange()',
'㱞.㦗()':'CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE','ᛖ.㦗()':'CaptureRequest.FLASH_STRENGTH_LEVEL',
'new bj1()':'new kotlin.jvm.functions.Function0<String>()','public final Object invoke()':'public final String invoke()',
'C0399.m3608':'CherrygramLogger.d','C0399.m3613':'CherrygramLogger.e','C0399.m3620':'FileLog.e',
'FirebaseCrashlyticsHelper.f2566.m2550':'FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal',
'new ᐾ()':'new androidx.core.util.Consumer<VideoRecordEvent>()','void accept(Object obj)':'void accept(VideoRecordEvent obj)',
# Public binding names are derived from retained application callsites and bodies.
'm3721':'setMeteringPointFactory','m3723':'setCameraEffect','m3728':'setOnLensSettled',
'm3733':'setOnLensSwitchStarted','m3735':'setUseInitialZoom','m3737':'getPreviewSize',
'm3740':'setExposureCompensation','m3741':'setCaptureRotation','m3742':'setRoundVideoConfig',
'm3744':'addLensSwitchListener','m3746':'focusToPoint','m3754':'switchCamera','m3759':'isInitiated',
'm3762':'focusToPoint','m3764':'usesCaptureRequestOptions','m3768':'attachExternalCamera',
'm3769':'hasFlashUnit','m3772':'setExternalLensSwitchDelegate','m3773':'resetZoom',
'm3777':'applyCaptureRequestOptions','m3779':'setPreviewRotation','m3780':'setZoom',
'm3787':'setNextFlashMode','m3788':'hasFrontFaceCamera','m3789':'isExposureCompensationSupported',
'm3790':'getCameraEffect','m3793':'updateInitialLensChoice','m3783':'setFrontFace','m3795':'bindUseCasesKeepingZoom',
'm3796':'setTorchIntensity','m3798':'getCurrentFlashMode','m3799':'recordVideo','m3800':'takePicture',
'm3804':'isAvailableHdrMode','m3806':'stopVideoRecording','m3807':'isAvailableWideMode','m3808':'notifyCameraReady',
'm3809':'isAvailableNightMode','m3812':'isAvailableAutoMode','m3815':'initCamera','m3821':'closeCamera','m3824':'detachExternalCamera',
'm3708':'getZoomRatioRange','m3718':'getInitialZoomRatio','m3697':'hasGoodCamera','mo3603':'isFrontface',
'mo3599':'getLensRatios','mo3600':'setSelectedPreset','mo3601':'isLensSwitching','mo3602':'setOnZoomStateChanged','mo3604':'getZoomPresets',
}
for a,b in replace.items():
 if a in ['vhd','ur9']:s=re.sub(r'\b'+a+r'\b',b,s)
 else:s=s.replace(a,b)
# Original synthetic receiver fields are not fields of the anonymous class in Java.
import javalang
raw=Path(sys.argv[1]).read_text()
original=javalang.parse.parse(raw).types[0]
outer_fields={v.name for field in original.fields for v in field.declarators}
def fix_receiver(match):
 field=match.group(1)
 return match.group(0) if field in outer_fields else 'CameraXController.this.'
s=re.sub(r'this\.(f\d+)\.(?=(?:m\d+|set|get|is|bind|notify|close|take|focus|reset|stop|init|attach|detach)\w*\()',fix_receiver,s)

# Remove final on a decompiler-joined variable reassigned along the zoom clamp path.
s=s.replace('final float fM3718;', 'float fM3718;')
Path(sys.argv[2]).write_text(s)
