"""Stage 1: map exact retained member identities. Not valid until repair stage.
Usage: script ROUND_RAW CONTROLLER_RAW CONFIG_RAW OUTPUT
Requires javalang. See docs/recovery/round-camerax.md.
"""
from pathlib import Path
import re,json,ast,javalang,sys
root=Path(__file__).resolve().parents[2];raw=Path(sys.argv[1]).read_text()
def method_aliases(path):
 s=Path(path).read_text();t=javalang.parse.parse(s);out={}
 for m in t.types[0].methods:
  before='\n'.join(s.splitlines()[:m.position.line-1]);matches=list(re.finditer(r'renamed from: ([^,\s]+)',before))
  if matches:out[matches[-1][1]]=m.name
 return out
# Retained method comments provide cross-decompilation identities.
controller=method_aliases(sys.argv[2])
tool=ast.parse((root/'tools/recovery/remap_camera_controller.py').read_text())
ren=next(ast.literal_eval(n.value) for n in tool.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='replace' for t in n.targets))
for k,v in list(controller.items()):controller[k]=ren.get(v,v)
config=method_aliases(sys.argv[3])
cm=json.loads((root/'docs/recovery/evidence/camera-config-accessors.json').read_text())
config={k:cm[v]['target'] for k,v in config.items() if v in cm}
s=re.sub(r'/\*.*?\*/\s*','',raw,flags=re.S)
s=s.replace('package defpackage;', '''package org.telegram.utils.recorder.round;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;
import androidx.lifecycle.Observer;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import uz.unnarsx.cherrygram.camera.CameraXController;
import uz.unnarsx.cherrygram.camera.CameraXLifecycle;
import uz.unnarsx.cherrygram.camera.CameraXUtils;
import uz.unnarsx.cherrygram.camera.CherryZoomSliderView;
import uz.unnarsx.cherrygram.camera.roundvideo.VideoMessagesHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
''')
# Methods of known controller receivers and config receivers only.
for old,new in controller.items():
 for receiver in ['f7650','r2','CameraXController']:
  s=s.replace(receiver+'.'+old+'(',receiver+'.'+new+'(')
 # Static receiver still bears original class name.
 s=s.replace('ଔ.'+old+'(','CameraXController.'+new+'(')
for old,new in config.items():
 for receiver in ['㡭.㦗','r0']:
  s=s.replace(receiver+'.'+old+'(',receiver+'.'+new+'(')
repl={
'ksb':'RoundVideoCameraXController','vqb':'RoundVideoCameraSource','ctb':'RoundVideoMp4Writer','osb':'RoundVideoDiagnostics','nsb':'RoundVideoCodecRecorder','btb':'RoundVideoGlProcessor',
'pub.EnumC1645':'RoundVideoSession.CameraFacing','pub.EnumC1646':'RoundVideoSession.FrameRate','pub.㐳':'RoundVideoSession.OutputResolution','pub.ॺ':'RoundVideoSession.CameraResolution',
'RoundVideoSession.CameraResolution.ἄ':'RoundVideoSession.CameraResolution.MEDIUM','RoundVideoSession.CameraResolution.ḧ':'RoundVideoSession.CameraResolution.HIGH','RoundVideoSession.CameraResolution.መ':'RoundVideoSession.CameraResolution.LOW',
'tqb.InterfaceC1890':'RoundVideoCameraController.Callback','tqb.C1882':'RoundVideoCameraController.CameraInfo',
'C4622$':'CameraXLifecycle','㔃':'CameraXUtils.UltraWideInfo','㰞':'CherryZoomSliderView.ZoomController','㨍':'CameraXController.ExternalLensSwitchDelegate','ᦲ':'CameraXController.LensSwitchListener','ଔ':'CameraXController','㡭.㦗':'CherrygramCameraConfig.INSTANCE','㡭':'CherrygramCameraConfig',
'ur9':'ProcessCameraProvider','ft7':'Observer<CameraState>','public final void mo5928(Object obj)':'public final void onChanged(CameraState obj)',
'new bqb(interfaceC1890)':'interfaceC1890::onError','bqb bqbVar':'RoundVideoCodecRecorder.ErrorListener bqbVar','new cqb(interfaceC1891)':'interfaceC1891::onSegmentInterrupted','new dqb(interfaceC1892)':'interfaceC1892::onAmplitude','new eqb(interfaceC1893)':'interfaceC1893::onError','new csb(this)':'this::m9355',
'm9438':'canSwitchLens','m9440':'switchLens','m9447':'onLensSettled',
'm9441':'getLensRatios','m9442':'setSelectedPreset','m9443':'isLensSwitching','m9444':'setOnZoomStateChanged','m9445':'isFrontface','m9446':'getZoomPresets',
'mo9377':'setCameraFacing','mo9398':'setTorchEnabled','mo9401':'startSegment','mo9413':'setZoom','mo9428':'stopSegment','mo9435':'release','m9422':'getZoomController','m9425':'getCameraXController','m9427':'focusToPoint',
'.m12474()':'.getValue()', 'r4.ஓ()':'r4.getSize()',
'.m11735(':'.log(','.m11737(':'.error(',
'.mo12467()':'.onRecordingStarted()','.mo12470(':'.onError(','.mo12469(':'.onConfigured(','.mo12463(':'.onCameraSwitchStarted(','.mo12462()':'.onCameraSwitchFirstFrame()','.mo12459(':'.onSegmentInterrupted(','.mo12468()':'.onRecordingStopped()',
'.m10735()':'.requestStop()','.m10736(':'.startRecording(','.m10753()':'.isStarted()','.m10756()':'.getTimeOriginNs()','.m10761(':'.setAmplitudeListener(','.m10752()':'.prepare()','.m10759()':'.stop()',
'.m4253(':'.setSecondaryInputActive(','.m4240(':'.stopRecordingAt(','.m4236(':'.setSecondaryInputActive(','.m4219(':'.setDisplayRotation(','.m4213(':'.setFirstFrameListener(','.m4223(':'.beginCameraSwitch(','.m4226(':'.configureSecondaryInput(','.m4228()':'.getSecondaryCameraSurface()', '.m4233(':'.setSwitchHold(','.m4247(':'.startRecording(','.m4257()':'.getUsableFrameCount()', '.m4258()':'.stop()', '.m4259()':'.start()', '.m4262(':'.updateInputConfiguration(','.m4261()':'.getCameraSurface()', '.m4260()':'.onCameraSessionConfigured()',
'.m18504()':'.start()', '.m18505()':'.destroy()',
'.m14853()':'.unbindAll()','.m14851(':'.bindToLifecycle(','.m14850(':'.bindToLifecycle(','.m14852(':'.bindToLifecycle(','ProcessCameraProvider.m14849(':'ProcessCameraProvider.getInstance(',
'AbstractC4252.m22353':'ContextCompat.getMainExecutor','FirebaseCrashlyticsHelper.㦗.ᬕ':'FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal',
'n8h.ᑔ()':'VideoMessagesHelper.isCamera60Fps()','n8h.ᖡ()':'VideoMessagesHelper.getFpsRange()',
'㛩.㜬':'CameraXUtils.getRoundVideoQualityShortSide','㛩.ࢽ':'CameraXUtils.getVideoQuality','㛩.ᣆ':'CameraXUtils.getRoundVideoCameraSelector','㛩.ἄ':'CameraXUtils.findSeparateUltraWide','㛩.ր':'CameraXUtils.getMaxZoomRatio','㛩.ᴸ':'CameraXUtils.selectorForId','㛩.လ':'CameraXUtils.createRoundVideoResolutionSelector','㛩.ㄺ':'CameraXUtils.createRoundVideoResolutionSelector',
'.f7626.㦗':'.f7626.cameraId','.f7626.ஓ':'.f7626.factor',
'InterfaceC3135':'Consumer<SurfaceRequest.Result>','public final void accept(Object obj)':'public final void accept(SurfaceRequest.Result obj)',
}
for a,b in repl.items():
 if a in ['ksb','vqb','ctb','osb','nsb','btb','ur9','ft7']:s=re.sub(r'\b'+re.escape(a)+r'\b',b,s)
 else:s=s.replace(a,b)
# r0 in focus routine is a CameraResolution, not a config receiver.
# anonymous synthetic receiver references exclude actual fields of each owning class.
t=javalang.parse.parse(raw).types[0];fields={v.name for f in t.fields for v in f.declarators}
s=re.sub(r'this\.(f\d+)\.(?=(?:m\d+|getController|focusToPoint)\()', lambda m:m.group(0) if m[1] in fields else 'RoundVideoCameraXController.this.',s)
s=s.replace('this.f7145.m9439()', 'C1282.this.m9439()')
Path(sys.argv[4]).write_text(s)
javalang.parse.parse(s)
