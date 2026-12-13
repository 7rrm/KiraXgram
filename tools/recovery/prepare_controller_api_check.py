"""Generate LOCAL-ONLY collaborator stubs for a limited javac/CameraX API check.
This deliberately does NOT prove full Telegram integration. Never copy these stubs into the app.
Usage: python prepare_controller_api_check.py /absolute/scratch/path
"""
from pathlib import Path
import json,shutil,sys
root=Path(sys.argv[1]).resolve();src=root/'src';src.mkdir(parents=True,exist_ok=True)
project=Path(__file__).resolve().parents[2]
base=project/'TMessagesProj/src/main/java'
def put(pkg,body,name=None):
 if name is None:
  import re
  name=re.search(r'public (?:final )?(?:class|interface) (\w+)',body)[1]
 p=src/Path(pkg.replace('.','/'))/(name+'.java');p.parent.mkdir(parents=True,exist_ok=True);p.write_text('package '+pkg+';\n'+body)
# These are intentionally narrow, local-only collaborator stubs. They are NOT app code.
for n,body in {
'AndroidUtilities':'public static void runOnUIThread(Runnable r){} public static void runOnUIThread(Runnable r,long d){} public static void cancelRunOnUIThread(Runnable r){}',
'ApplicationLoader':'public static android.content.Context applicationContext;',
'FileLog':'public static void e(Throwable t){}',
'FileLoader':'public static java.io.File getDirectory(int i){return null;}',
'ImageLoader':'public static ImageLoader getInstance(){return null;} public void putImageToCache(android.graphics.drawable.BitmapDrawable b,String s,boolean v){}',
'SendMessagesHelper':'public static android.graphics.Bitmap createVideoThumbnail(String s,int k){return null;}',
'MediaController':'',
'NotificationCenter':'public static final int cgDestroyCameraX=0;public static NotificationCenter getInstance(int i){return null;}public void postNotificationName(int id,Object... args){}',
'SharedConfig':'public static int getDevicePerformanceClass(){return 0;}public static int getLastLocalId(){return 0;}public static void saveConfig(){}',
'UserConfig':'public static int selectedAccount;',
'Utilities':'public static String MD5(String s){return null;}',
}.items():put('org.telegram.messenger','public class '+n+' {'+body+'}')
put('uz.unnarsx.cherrygram.core','public class CherrygramLogger {public static void d(String s,kotlin.jvm.functions.Function0<String> f){} public static void e(kotlin.jvm.functions.Function0<String> f){} public static void w(String s,kotlin.jvm.functions.Function0<String> f){} }')
put('uz.unnarsx.cherrygram.core.firebase.crashlytics','public class FirebaseCrashlyticsHelper {public static final FirebaseCrashlyticsHelper INSTANCE=new FirebaseCrashlyticsHelper(); public void logAsNonFatal(Throwable t){} }')
put('uz.unnarsx.cherrygram.core.helpers','public class DeeplinkHelper {public static class DeepLinksRepo { public static final String CG_Camera="camera"; } }')
a=json.loads((project/'docs/recovery/evidence/camera-config-accessors.json').read_text());methods=[]
for row in a.values():
 t=row['type'];ret='' if t=='void' else ('return false;' if t=='boolean' else 'return 0;')
 methods.append(f"public {t} {row['target']}({row['arguments']}){{{ret}}}")
put('uz.unnarsx.cherrygram.core.configs','public class CherrygramCameraConfig {public static final CherrygramCameraConfig INSTANCE=new CherrygramCameraConfig();'+''.join(methods)+'}')
put('uz.unnarsx.cherrygram.camera.roundvideo','public class VideoMessagesHelper {public static boolean isCamera60Fps(){return false;} public static android.util.Range<Integer> getFpsRange(){return null;}}')
put('uz.unnarsx.cherrygram.camera','public class CameraXView {public interface VideoSavedCallback {void onFinishVideoRecording(String path,long duration);} }')
put('uz.unnarsx.cherrygram.camera','''public class CherryZoomSliderView {public interface ZoomController {
float getMaxZoomRatio();float getMinZoomRatio();float getZoomRatio();void setZoomRatio(float f);float[] getLensRatios();void setSelectedPreset(float f);boolean isLensSwitching();void setOnZoomStateChanged(Runnable r);boolean isFrontface();float[] getZoomPresets();}}''')
put('uz.unnarsx.cherrygram.camera','''public class CameraXUtils {
public static class UltraWideInfo {public String cameraId,mainCameraId;public float factor;public boolean mainHasFlash;public int mainMaxTorchStrength;}
public static float getMaxZoomRatio(androidx.camera.core.CameraInfo i){return 1;}
public static androidx.camera.core.CameraSelector getDefaultWideAngleCamera(androidx.camera.lifecycle.ProcessCameraProvider p){return null;}
public static androidx.camera.video.Quality getVideoQuality(){return null;}
public static boolean isWideAngleAvailable(androidx.camera.lifecycle.ProcessCameraProvider p){return false;}
public static androidx.camera.core.CameraSelector selectorForId(String s){return null;}
public static UltraWideInfo findSeparateUltraWide(androidx.camera.lifecycle.ProcessCameraProvider p,androidx.camera.core.CameraInfo i){return null;}
}''')
for n in ['JpegImageUtils','CameraXLifecycle','CameraXImageCaptureCallback','CameraZoomMath','CameraXController']:
 s=base/f'uz/unnarsx/cherrygram/camera/{n}.java';t=src/s.relative_to(base);t.parent.mkdir(parents=True,exist_ok=True);shutil.copy(s,t)
print('Local-only collaborator stubs generated, actual CameraX jars used. NOT full app compilation.')

source=base/'org/telegram/messenger/camera/Size.java'
target=src/source.relative_to(base);target.parent.mkdir(parents=True,exist_ok=True);shutil.copy(source,target)
