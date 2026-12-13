"""Repair recovered control-flow/type joins; see camera-controller.md for DEX evidence.
Requires javalang. Updates the first-stage candidate in place, outside Gradle sources.
"""
from pathlib import Path
import re,javalang,sys
p=Path(sys.argv[1]);s=p.read_text()
def body(name,new):
 global s
 ast=javalang.parse.parse(s).types[0]
 m=next(x for x in ast.methods if x.name==name)
 start=sum(len(l)+1 for l in s.splitlines()[:m.position.line-1])
 a=s.index('{',start)
 masked=re.sub(r'"(?:\\.|[^"\\])*"',lambda x:' '*len(x[0]),s)
 depth=1;b=a+1
 while depth:
  if masked[b]=='{':depth+=1
  elif masked[b]=='}':depth-=1
  b+=1
 s=s[:a+1]+'\n'+new+'\n    '+s[b-1:]
body('m3681','''        if (context == null || cameraInfo == null || Build.VERSION.SDK_INT < 28) return null;
        try {
            String id = Camera2CameraInfo.from(cameraInfo).getCameraId();
            CameraManager manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            Set<String> physicalIds = manager.getCameraCharacteristics(id).getPhysicalCameraIds();
            if (physicalIds == null || physicalIds.size() < 2) return null;
            boolean fix = CherrygramCameraConfig.INSTANCE.getFixZoomSlider();
            ArrayList<Float> factors = new ArrayList<>();
            for (String physicalId : physicalIds) {
                try {
                    CameraCharacteristics info = manager.getCameraCharacteristics(physicalId);
                    float[] focal = info.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                    SizeF sensor = info.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
                    if (focal == null || focal.length == 0 || sensor == null) continue;
                    if (!fix) { factors.add(sensor.getWidth() / focal[0]); continue; }
                    if (focal[0] <= 0) continue;
                    Integer orientation = info.get(CameraCharacteristics.SENSOR_ORIENTATION);
                    boolean rotated = orientation != null && orientation % 180 == 90;
                    float sensorSize = rotated ? sensor.getHeight() : sensor.getWidth();
                    Rect active = info.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                    Size pixels = info.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                    if (active != null && pixels != null) {
                        float activeSize = rotated ? active.height() : active.width();
                        float pixelSize = rotated ? pixels.getHeight() : pixels.getWidth();
                        if (activeSize > 0 && pixelSize > 0) sensorSize *= Math.min(1f, activeSize/pixelSize);
                    }
                    factors.add(sensorSize/focal[0]);
                } catch (Exception error) { FileLog.e(error); }
            }
            if (factors.size() < 2) return null;
            factors.sort(Collections.reverseOrder());
            if (fix) return CameraZoomMath.lensSwitchRatios(factors, f, z);
            float[] ratios = new float[factors.size()]; ratios[0] = f;
            for (int i=1;i<ratios.length;i++) ratios[i]=ratios[i-1]*(factors.get(i-1)/factors.get(i));
            if (z) for (int i=0;i<ratios.length;i++) {
                float rounded=Math.round(ratios[i]);
                if (Math.abs(ratios[i]-rounded)<.15f*rounded) ratios[i]=rounded;
            }
            return ratios;
        } catch (Exception error) { FileLog.e(error); return null; }''')
body('getInitialZoomRatio','''        if (!CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam() || z) return 1f;
        try {
            Range<Float> range = getZoomRatioRange(cameraInfo);
            return Math.min(range != null ? range.getLower() : 1f, 1f);
        } catch (Exception error) { FileLog.e(error); return 1f; }''')
body('m3822','''        long seconds=0;
        MediaMetadataRetriever retriever=null;
        try {
            retriever=new MediaMetadataRetriever(); retriever.setDataSource(file.getAbsolutePath());
            String duration=retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if(duration!=null) seconds=(int)Math.ceil(Long.parseLong(duration)/1000.0f);
        } catch(Exception error) { FileLog.e(error); }
        finally { if(retriever!=null) try { retriever.release(); } catch(Exception error) { FileLog.e(error); } }
        Bitmap bitmap=SendMessagesHelper.createVideoThumbnail(file.getAbsolutePath(),1);
        if(bitmap!=null && z) {
            Bitmap mirrored=Bitmap.createBitmap(bitmap.getWidth(),bitmap.getHeight(),Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(mirrored);
            canvas.scale(-1f,1f,mirrored.getWidth()/2f,mirrored.getHeight()/2f);
            canvas.drawBitmap(bitmap,0f,0f,(Paint)null); bitmap.recycle(); bitmap=mirrored;
        }
        final Bitmap thumb=bitmap;
        final File thumbFile=new File(FileLoader.getDirectory(4),"-2147483648_"+SharedConfig.getLastLocalId()+".jpg");
        if(thumb!=null) try(FileOutputStream stream=new FileOutputStream(thumbFile)) {
            thumb.compress(Bitmap.CompressFormat.JPEG,87,stream);
        } catch(IOException error) { FileLog.e(error); }
        SharedConfig.saveConfig(); final long durationSeconds=seconds;
        AndroidUtilities.runOnUIThread(()->m3803(thumbFile,thumb,durationSeconds));''')
s=s.replace('throws Throwable','')
s=s.replace('focusToPoint(i, i2, z);', 'focusToPoint((float)i, (float)i2, z);')
s=re.sub(r'public VideoCapture (f\d+);',r'public VideoCapture<Recorder> \1;',s)
s=s.replace('UseCase useCaseBuild = resolutionSelector.build();','ImageCapture useCaseBuild = resolutionSelector.build();')
# Decompiler branch-joined exception variable only belongs to binding fallback.
a=s.index('                    ImageCapture useCaseBuild = ');b=s.index('\n                m3770();',a)
t=s[a:b].replace('e = null;','bindFailure = null;').replace('e = e3;','bindFailure = e3;').replace('e = e4;','bindFailure = e4;').replace('logAsNonFatal(e)','logAsNonFatal(bindFailure)').replace('m3791(e)','m3791(bindFailure)')
s=s[:a]+'                    Exception bindFailure;\n'+t+s[b:]
# A value clamped before a callback must be final only after calculation.
a=s.index('    public final void m3732(');b=s.index('    public void setOnLensSwitchStarted',a)
t=s[a:b].replace('float fM3718;', 'float initial;').replace('fM3718','initial')
t=t.replace('            ZoomState zoomState =','            final float fM3718=initial;\n            ZoomState zoomState =')
# Remaining uses after declaration must use the final capture variable.
pos=t.index('            final float fM3718=initial;')+len('            final float fM3718=initial;')
t=t[:pos]+t[pos:].replace('initial','fM3718')
s=s[:a]+t+s[b:]
# Add the public declaration surface retained in consumers (R8 stripped constants/annotations).
marker='public class CameraXController implements CherryZoomSliderView.ZoomController {'
s=s.replace(marker,marker+'''
    public static final int CAMERA_NONE=0, CAMERA_HDR=1, CAMERA_NIGHT=2, CAMERA_AUTO=3, CAMERA_WIDE=4, CAMERA_ASPECT_RATIO_SELECTOR=5;
    @IntDef({CAMERA_NONE,CAMERA_HDR,CAMERA_NIGHT,CAMERA_AUTO,CAMERA_WIDE,CAMERA_ASPECT_RATIO_SELECTOR})
    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.SOURCE)
    public @interface EffectFacing {}
    public static class CameraLifecycle extends CameraXLifecycle {}
''')
p.write_text(s)
