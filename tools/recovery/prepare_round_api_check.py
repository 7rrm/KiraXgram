"""LOCAL-ONLY fixtures: never copy generated collaborators into the app.
Run prepare_controller_api_check.py SCRATCH then this script SCRATCH once.
Compiles actual round controller, GL, codec, overlay, writer, diagnostics and
switch timing code, but Telegram app/session/native glue is stubbed locally.
"""
from pathlib import Path
import shutil,sys
project=Path(__file__).resolve().parents[2];src=Path(sys.argv[1]).resolve()/'src';base=project/'TMessagesProj/src/main/java';pkg='org/telegram/utils/recorder/round/'
def put(p,s):
 f=src/p;f.parent.mkdir(parents=True,exist_ok=True);f.write_text(s)
for n in ['RoundVideoCameraSource','RoundVideoCodecRecorder','RoundVideoGlProcessor','RoundVideoDiagnostics','RoundVideoSwitchTimingStore','RoundVideoOverlayRenderer','RoundVideoMp4Writer']:
 put(pkg+n+'.java',(base/pkg/(n+'.java')).read_text())
put(pkg+'RoundVideoCameraXController.java',(base/pkg/'RoundVideoCameraXController.java').read_text())
# Extract the actual retained declaration surface, not guessed callback signatures.
s=(base/pkg/'RoundVideoCameraController.java').read_text();a=s.index('    interface Callback');b=s.index('    /** What the controller',a)
put(pkg+'RoundVideoCameraController.java','package org.telegram.utils.recorder.round;import android.util.Size;import androidx.annotation.NonNull;class RoundVideoCameraController {\n'+s[a:b]+'}')
s=(base/pkg/'RoundVideoSession.java').read_text();a=s.index('    public enum OutputResolution');b=s.index('    public enum State',a)
put(pkg+'RoundVideoSession.java','package org.telegram.utils.recorder.round;class RoundVideoSession {\n'+s[a:b]+'}')
p=src/'uz/unnarsx/cherrygram/camera/CameraXUtils.java';s=p.read_text().replace('public class CameraXUtils {','''public class CameraXUtils {
public static int getRoundVideoQualityShortSide(){return 0;}
public static androidx.camera.core.CameraSelector getRoundVideoCameraSelector(androidx.camera.lifecycle.ProcessCameraProvider p,boolean f){return null;}
public static androidx.camera.core.resolutionselector.ResolutionSelector createRoundVideoResolutionSelector(int a,int b,int c){return null;}
public static androidx.camera.core.resolutionselector.ResolutionSelector createRoundVideoResolutionSelector(int a,int b,int c,float d){return null;}
''');p.write_text(s)
put('org/telegram/messenger/BuildVars.java','package org.telegram.messenger;public class BuildVars {public static boolean LOGS_ENABLED;}')
p=src/'org/telegram/messenger/FileLog.java';s=p.read_text().replace('public class FileLog {','public class FileLog {public static void d(String s){}');p.write_text(s)
put('org/telegram/messenger/video/MP4Builder.java','''package org.telegram.messenger.video;public class MP4Builder {public MP4Builder createMovie(Mp4Movie m,boolean a,boolean b)throws java.io.IOException{return this;}public int addTrack(android.media.MediaFormat f,boolean a){return 0;}public void finishMovie()throws java.io.IOException{}public void finishMovie(java.io.File f)throws java.io.IOException{}public long writeSampleData(int t,java.nio.ByteBuffer b,android.media.MediaCodec.BufferInfo i,boolean l)throws java.io.IOException{return 0;}}''')
put('org/telegram/messenger/video/Mp4Movie.java','package org.telegram.messenger.video;public class Mp4Movie {public void setCacheFile(java.io.File f){}public void setSize(int w,int h){}}')
put('uz/unnarsx/cherrygram/chats/AudioEnhance.java','''package uz.unnarsx.cherrygram.chats; public class AudioEnhance {public static android.media.AudioRecord createRecorder(int r,int b){return null;}public static int outputChannels(android.media.AudioRecord r){return 1;}public static class MonoMixer {public int read(android.media.AudioRecord r,java.nio.ByteBuffer b,int n,boolean s){return 0;}}}''')
put('org/telegram/ui/Components/RLottieNative.java','package org.telegram.ui.Components;public class RLottieNative {public static RLottieNative createFromRawJson(String s){return null;}public void getFrame(int f,android.graphics.Bitmap b,boolean a){} public void destroy(){}public void recycle(){}}')
p=src/'org/telegram/messenger/FileLog.java';p.write_text(p.read_text().replace('public class FileLog {','public class FileLog {public static void e(String s){}'))
p=src/'org/telegram/messenger/R.java';p.write_text(p.read_text().replace('public class R {','public class R {public static class raw {public static int round_overlay_animation_cherry,round_blur_overlay_text_cherry;}'))
p=src/'org/telegram/messenger/AndroidUtilities.java';p.write_text(p.read_text().replace('public class AndroidUtilities {','public class AndroidUtilities {public static String readRes(int i){return null;}public static android.graphics.Bitmap getBitmapFromRaw(int i){return null;}'))
