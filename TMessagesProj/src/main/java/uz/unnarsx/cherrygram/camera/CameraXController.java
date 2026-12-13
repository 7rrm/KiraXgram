/*
 * Cherrygram for Android — github.com/arsLan4k1390 and contributors, 2022-2026.
 * KiraXgram reconstruction of APK class ଔ. GPL-3.0-or-later.
 * See LICENSE, ADDITIONAL_TERMS.md and docs/recovery/camera-controller.md.
 * Internal obfuscated member labels remain until separately validated renaming.
 */
package uz.unnarsx.cherrygram.camera;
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


import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.MediaMetadataRetriever;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Range;
import android.util.Size;
import android.util.SizeF;
import android.view.WindowManager;
import android.widget.Toast;
import androidx.camera.camera2.interop.Camera2CameraControl;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.camera2.interop.CaptureRequestOptions;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraInfoUnavailableException;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ConcurrentCamera;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.MeteringPointFactory;
import androidx.camera.core.Preview;
import androidx.camera.core.UseCase;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.core.ZoomState;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionFilter;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.extensions.ExtensionsManager;
import androidx.camera.video.FallbackStrategy;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.video.internal.muxer.MediaMuxerImpl;
import androidx.camera.video.internal.muxer.Muxer;
import androidx.camera.video.internal.muxer.MuxerFactory;

import com.google.common.util.concurrent.ListenableFuture;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.telegram.messenger.Utilities;







import org.telegram.messenger.AndroidUtilities;
import uz.unnarsx.cherrygram.core.firebase.crashlytics.FirebaseCrashlyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;

public class CameraXController implements CherryZoomSliderView.ZoomController {
    public static final int CAMERA_NONE=0, CAMERA_HDR=1, CAMERA_NIGHT=2, CAMERA_AUTO=3, CAMERA_WIDE=4, CAMERA_ASPECT_RATIO_SELECTOR=5;
    @IntDef({CAMERA_NONE,CAMERA_HDR,CAMERA_NIGHT,CAMERA_AUTO,CAMERA_WIDE,CAMERA_ASPECT_RATIO_SELECTOR})
    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.SOURCE)
    public @interface EffectFacing {}
    public static class CameraLifecycle extends CameraXLifecycle {}


    public static final Executor f3573 = Executors.newCachedThreadPool();

    public Camera f3574;

    public Runnable f3575;

    public CameraXUtils.UltraWideInfo f3576;

    public Recording f3577;

    public VideoCapture<Recorder> f3581;

    public boolean f3584;

    public boolean f3585;

    public String f3587;

    public final Preview.SurfaceProvider f3588;

    public Camera f3590;

    public Range f3591;

    public Runnable f3592;

    public Runnable f3593;

    public VideoCapture<Recorder> f3594;

    public MeteringPointFactory f3595;

    public boolean f3596;

    public Camera f3597;

    public boolean f3598;

    public Preview f3599;

    public Boolean f3600;

    public int f3604;

    public boolean f3605;

    public Consumer f3607;

    public final CameraXLifecycle f3609;

    public ExternalLensSwitchDelegate f3610;

    public float[] f3612;

    public Camera f3613;

    public boolean f3614;

    public float[] f3615;

    public float f3616;

    public boolean f3617;

    public boolean f3621;

    public VideoCapture<Recorder> f3622;

    public boolean f3623;

    public ProcessCameraProvider f3624;

    public Runnable f3626;

    public ExtensionsManager f3627;

    public CameraXView.VideoSavedCallback f3628;

    public CameraManager.TorchCallback f3629;

    public boolean f3630;

    public ImageCapture f3632;

    public Camera f3633;

    public CameraSelector f3634;

    public float f3636;

    public float f3637;

    public Context f3638;

    public boolean f3640;

    public boolean f3583 = false;

    public boolean f3582 = false;

    public boolean f3619 = false;

    public boolean f3580 = false;

    public int f3579 = 0;

    public int f3611 = 0;

    public boolean f3631 = true;

    public float f3618 = -1.0f;

    public float f3589 = Float.NaN;

    public float f3620 = 1.0f;

    public float f3578 = Float.NaN;

    public float f3603 = Float.NaN;

    public int f3586 = -1;

    public final ArrayList f3602 = new ArrayList();

    public final Runnable f3625 = new Runnable() { // from class: 㑗
        @Override // java.lang.Runnable
        public final void run() {
            CameraXController.this.m3726();
        }
    };

    public final Runnable f3601 = new Runnable() { // from class: ც
        @Override // java.lang.Runnable
        public final void run() {
            CameraXController.this.m3727();
        }
    };

    public float f3639 = 0.0f;

    public final Runnable f3635 = new RunnableC0428();

    public final Preview.SurfaceProvider f3608 = null;

    public final Preview.SurfaceProvider f3606 = null;

    public class C0426 extends CameraManager.TorchCallback {
        public C0426() {
        }

        public static String m3825() {
            return "Main-module torch is free again, lighting it";
        }

        @Override // android.hardware.camera2.CameraManager.TorchCallback
        public void onTorchModeChanged(String str, boolean z) {
            int i = CameraXController.this.f3586;
            if (i < 0 || z || CameraXController.this.f3576 == null || !str.equals(CameraXController.this.f3576.mainCameraId)) {
                return;
            }
            if (!CameraXController.this.m3767()) {
                CameraXController.this.f3586 = -1;
            } else {
                CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: ဖ
                    public final String invoke() {
                        return CameraXController.C0426.m3825();
                    }
                });
                CameraXController.this.m3755(true, i);
            }
        }
    }

    public class RunnableC0428 implements Runnable {
        public RunnableC0428() {
        }

        @Override // java.lang.Runnable
        public void run() {
            if (CameraXController.this.f3613 != null) {
                CameraXController.this.f3636 += (CameraXController.this.f3616 - CameraXController.this.f3636) * 0.1f;
                if (Math.abs(CameraXController.this.f3616 - CameraXController.this.f3636) < 0.001f) {
                    CameraXController c0425 = CameraXController.this;
                    c0425.f3636 = c0425.f3616;
                }
                CameraXController.this.f3613.getCameraControl().setLinearZoom(CameraXController.this.f3636);
                if (CameraXController.this.f3636 != CameraXController.this.f3616) {
                    AndroidUtilities.runOnUIThread(this, 16L);
                }
            }
        }
    }

    public interface ExternalLensSwitchDelegate {
        boolean canSwitchLens();

        void switchLens(boolean z);
    }

    public CameraXController(CameraXLifecycle r3, MeteringPointFactory meteringPointFactory, Preview.SurfaceProvider surfaceProvider) {
        this.f3609 = r3;
        this.f3595 = meteringPointFactory;
        this.f3588 = surfaceProvider;
    }

    public static void m3678(String str) {
        Toast.makeText(ApplicationLoader.applicationContext, str, 1).show();
        NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.cgDestroyCameraX, new Object[0]);
    }

    public static String m3679() {
        return "Lens switch timed out";
    }

    public static float[] m3681(Context context, CameraInfo cameraInfo, float f, boolean z) {
        if (context == null || cameraInfo == null || Build.VERSION.SDK_INT < 28) return null;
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
        } catch (Exception error) { FileLog.e(error); return null; }
    }

    public static String m3682(float f) {
        return "Applying Zoom: " + f;
    }

    public static List m3687(List list, int i) {
        ArrayList arrayList = new ArrayList();
        Iterator it = list.iterator();
        while (it.hasNext()) {
            Size size = (Size) it.next();
            if (size.getWidth() == size.getHeight()) {
                arrayList.add(size);
            }
        }
        return arrayList.isEmpty() ? list : arrayList;
    }

    public static String m3689(boolean z) {
        return "Lens switch: ultraWide=" + z;
    }

    public static String m3693(String str, Exception exc) {
        return str + exc;
    }

    public static VideoCapture m3695(Quality quality) {
        return VideoCapture.withOutput(new Recorder.Builder().setQualitySelector(QualitySelector.from(quality, FallbackStrategy.higherQualityOrLowerThan(quality))).build());
    }

    public static String m3696(boolean z, int i) {
        return "Main-module torch on the ultra-wide: on=" + z + ", level=" + i;
    }

    public static boolean hasGoodCamera(Context context) {
        return context.getPackageManager().hasSystemFeature("android.hardware.camera.any");
    }

    public static String m3700(Exception exc) {
        return "Main-module torch failed: " + exc;
    }

    public static String m3703(Exception exc) {
        return "Ultra-wide bind failed, using the main camera: " + exc;
    }

    public static String m3706(String str, float[] fArr) {
        return "Lens switch ratios of " + str + ": " + Arrays.toString(fArr);
    }

    public static Range getZoomRatioRange(CameraInfo cameraInfo) {
        if (cameraInfo == null || Build.VERSION.SDK_INT < 30) {
            return null;
        }
        return (Range) Camera2CameraInfo.from(cameraInfo).getCameraCharacteristic(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
    }

    public static Muxer m3710(int i) {
        return new MediaMuxerImpl();
    }

    public static int m3711(CameraInfo cameraInfo) {
        if (cameraInfo != null && Build.VERSION.SDK_INT >= 35) {
            try {
                Integer num = (Integer) Camera2CameraInfo.from(cameraInfo).getCameraCharacteristic(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                if (num != null) {
                    return num.intValue();
                }
                return 1;
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return 1;
    }

    public static float[] m3714(ArrayList arrayList, float f, boolean z, final String str) {
        double d = Double.MAX_VALUE;
        int i = 0;
        for (int i2 = 0; i2 < arrayList.size(); i2++) {
            double dAbs = Math.abs(Math.log((((Float) arrayList.get(0)).floatValue() * f) / ((Float) arrayList.get(i2)).floatValue()));
            if (dAbs < d) {
                i = i2;
                d = dAbs;
            }
        }
        float fFloatValue = ((Float) arrayList.get(i)).floatValue();
        int size = arrayList.size();
        final float[] fArr = new float[size];
        for (int i3 = 0; i3 < size; i3++) {
            fArr[i3] = fFloatValue / ((Float) arrayList.get(i3)).floatValue();
        }
        if (i <= 0) {
            f = 1.0f;
        }
        fArr[0] = f;
        for (int i4 = i > 0 ? 1 : 0; i4 < size; i4++) {
            float fM3507 = CameraZoomMath.roundLensRatio(fArr[i4]);
            if (z || fM3507 < fArr[i4]) {
                fArr[i4] = fM3507;
            }
        }
        if (!z) {
            CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: ハ
                public final String invoke() {
                    return CameraXController.m3706(str, fArr);
                }
            });
        }
        return fArr;
    }

    public static List m3715(List list, int i) {
        ArrayList arrayList = new ArrayList();
        Iterator it = list.iterator();
        while (it.hasNext()) {
            Size size = (Size) it.next();
            if (size.getWidth() == size.getHeight()) {
                arrayList.add(size);
            }
        }
        return arrayList.isEmpty() ? list : arrayList;
    }

    public static String m3717(boolean z, Exception exc) {
        return "Camera torch " + z + " failed: " + exc;
    }

    public static float getInitialZoomRatio(CameraInfo cameraInfo, boolean z) {
        if (!CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam() || z) return 1f;
        try {
            Range<Float> range = getZoomRatioRange(cameraInfo);
            return Math.min(range != null ? range.getLower() : 1f, 1f);
        } catch (Exception error) { FileLog.e(error); return 1f; }
    }

    public static void m3719(ListenableFuture listenableFuture, final boolean z) {
        try {
            listenableFuture.get();
        } catch (Exception e) {
            CherrygramLogger.e(new kotlin.jvm.functions.Function0<String>() { // from class: ـ
                public final String invoke() {
                    return CameraXController.m3717(z, e);
                }
            });
        }
    }

    public static float[] m3720(Context context, CameraInfo cameraInfo, float f) {
        return m3681(context, cameraInfo, f, true);
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public float getMaxZoomRatio() {
        if (m3775()) {
            return Math.max(1.0f, this.f3620);
        }
        Camera camera = this.f3613;
        ZoomState zoomState = camera != null ? (ZoomState) camera.getCameraInfo().getZoomState().getValue() : null;
        if (zoomState != null) {
            return zoomState.getMaxZoomRatio();
        }
        return 1.0f;
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public float getMinZoomRatio() {
        if (m3775()) {
            return this.f3576.factor;
        }
        Camera camera = this.f3613;
        ZoomState zoomState = camera != null ? (ZoomState) camera.getCameraInfo().getZoomState().getValue() : null;
        if (zoomState != null) {
            return zoomState.getMinZoomRatio();
        }
        return 1.0f;
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public float getZoomRatio() {
        float fM3763 = m3763();
        return (m3775() && this.f3630) ? fM3763 * this.f3576.factor : fM3763;
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public void setZoomRatio(float f) {
        if (this.f3585) {
            this.f3578 = f;
            m3816(f);
            return;
        }
        if (this.f3613 == null) {
            return;
        }
        if (!m3775()) {
            this.f3613.getCameraControl().setZoomRatio(f);
            return;
        }
        boolean zM3797 = m3797(f);
        if (zM3797 == this.f3630 || !m3724()) {
            m3802(m3823(f));
        } else {
            this.f3578 = f;
            m3811(zM3797);
        }
    }

    public void setMeteringPointFactory(MeteringPointFactory meteringPointFactory) {
        this.f3595 = meteringPointFactory;
    }

    public final Integer m3722() {
        int iM4815 = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio();
        if (iM4815 == 2) {
            return null;
        }
        if (iM4815 == 1) {
            return 0;
        }
        return iM4815 == 0 ? 1 : -1;
    }

    public void setCameraEffect(int i) {
        this.f3579 = i;
        this.f3630 = m3729();
        m3805();
    }

    public final boolean m3724() {
        ExternalLensSwitchDelegate interfaceC0429 = this.f3610;
        if (interfaceC0429 != null) {
            return interfaceC0429.canSwitchLens();
        }
        return (this.f3577 != null || this.f3624 == null || this.f3609.isDestroyed()) ? false : true;
    }

    public final void m3725(File file, boolean z, VideoRecordEvent videoRecordEvent)  {
        if (videoRecordEvent instanceof VideoRecordEvent.Finalize) {
            final VideoRecordEvent.Finalize finalize = (VideoRecordEvent.Finalize) videoRecordEvent;
            this.f3577 = null;
            if (this.f3580 && this.f3624 != null && this.f3609 != null) {
                AndroidUtilities.runOnUIThread(new Runnable() { // from class: ㅴ
                    @Override // java.lang.Runnable
                    public final void run() {
                        CameraXController.this.m3750();
                    }
                });
            }
            if (finalize.hasError()) {
                CherrygramLogger.e(new kotlin.jvm.functions.Function0<String>() { // from class: Ϟ
                    public final String invoke() {
                        return finalize.toString();
                    }
                });
                if (finalize.getCause() != null) {
                    FileLog.e(finalize.getCause());
                    return;
                }
                return;
            }
            if (this.f3582) {
                this.f3582 = false;
                return;
            }
            m3822(file, z);
            if (this.f3632.getFlashMode() != 1 || this.f3613 == null) {
                return;
            }
            try {
                m3801(false);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }

    public final void m3726() {
        if (!this.f3596 || this.f3585) {
            return;
        }
        int i = 0;
        this.f3596 = false;
        this.f3604++;
        AndroidUtilities.cancelRunOnUIThread(this.f3625);
        CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: ㄓ
            public final String invoke() {
                return CameraXController.this.m3810();
            }
        });
        m3747();
        Runnable runnable = this.f3575;
        if (runnable != null) {
            runnable.run();
        }
        ArrayList arrayList = new ArrayList(this.f3602);
        int size = arrayList.size();
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ((LensSwitchListener) obj).onLensSettled();
        }
    }

    public final void m3727() {
        if (this.f3585) {
            CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: ࢫ
                public final String invoke() {
                    return CameraXController.m3679();
                }
            });
            m3766();
        }
    }

    public void setOnLensSettled(Runnable runnable) {
        this.f3575 = runnable;
    }

    public final boolean m3729() {
        return this.f3576 != null && this.f3631 && CherrygramCameraConfig.INSTANCE.getStartFromUltraWideCam();
    }

    public final void m3730(final String str, final Exception exc) {
        CherrygramLogger.e(new kotlin.jvm.functions.Function0<String>() { // from class: ᐗ
            public final String invoke() {
                return CameraXController.m3693(str, exc);
            }
        });
        CherrygramCameraConfig.INSTANCE.setUseDualCamera(false);
        AndroidUtilities.runOnUIThread(new Runnable() { // from class: అ
            @Override // java.lang.Runnable
            public final void run() {
                CameraXController.m3678(str);
            }
        });
    }

    public final void m3731(File file, Runnable runnable) {
        m3758(file, runnable, new Runnable() { // from class: ἷ
            @Override // java.lang.Runnable
            public final void run() {
                CameraXController.this.m3756();
            }
        });
    }

    public final void m3732(final Camera camera, boolean z, boolean z2) {
        float initial;
        Consumer consumer;
        if (camera != null) {
            if (!z2 || this.f3618 <= 0.0f) {
                initial = this.f3631 ? getInitialZoomRatio(camera.getCameraInfo(), z) : 1.0f;
            } else {
                boolean zM3775 = m3775();
                initial = this.f3618;
                if (zM3775) {
                    initial = m3823(initial);
                }
                Range rangeM3708 = getZoomRatioRange(camera.getCameraInfo());
                if (rangeM3708 != null) {
                    initial = Math.max(((Float) rangeM3708.getLower()).floatValue(), Math.min(((Float) rangeM3708.getUpper()).floatValue(), initial));
                }
            }
            final float fM3718=initial;
            ZoomState zoomState = (ZoomState) camera.getCameraInfo().getZoomState().getValue();
            if (Math.abs((zoomState != null ? zoomState.getZoomRatio() : fM3718) - fM3718) >= 0.01f) {
                CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: ᅢ
                    public final String invoke() {
                        return CameraXController.m3682(fM3718);
                    }
                });
                final int i = this.f3611 + 1;
                this.f3611 = i;
                ListenableFuture zoomRatio = camera.getCameraControl().setZoomRatio(fM3718);
                if (z2) {
                    Runnable runnable = new Runnable() { // from class: ץ
                        @Override // java.lang.Runnable
                        public final void run() {
                            CameraXController.this.m3792(camera, i);
                        }
                    };
                    Context context = this.f3638;
                    zoomRatio.addListener(runnable, context != null ? ContextCompat.getMainExecutor(context) : (Executor) Runnable::run);
                    return;
                }
                return;
            }
            if (this.f3585) {
                if (z2) {
                    m3766();
                    return;
                }
                return;
            }
            if (z2 && (consumer = this.f3607) != null && zoomState != null) {
                consumer.accept(Float.valueOf(zoomState.getLinearZoom()));
            }
            this.f3605 = true;
            Runnable runnable2 = this.f3593;
            if (runnable2 != null) {
                runnable2.run();
            }
        }
    }

    public void setOnLensSwitchStarted(Runnable runnable) {
        this.f3592 = runnable;
    }

    public final void m3734() {
        AndroidUtilities.cancelRunOnUIThread(this.f3635);
        this.f3636 = 0.0f;
        this.f3616 = 0.0f;
        this.f3639 = 0.0f;
    }

    // Source-call-site aliases for the recovered controller's actual operations.
    public void setUltraWideStartAllowed(boolean allowed) {
        setUseInitialZoom(allowed);
    }

    public boolean isCameraReady() {
        return f3605;
    }

    public boolean isFlashAvailable() {
        return hasFlashUnit();
    }

    public void setTorchEnabled(boolean enabled) {
        m3801(enabled);
    }

    public void setUseInitialZoom(boolean z) {
        this.f3631 = z;
    }

    public boolean m3736() {
        return CherrygramCameraConfig.INSTANCE.getUseDualCamera();
    }

    public org.telegram.messenger.camera.Size getPreviewSize() {
        Size attachedSurfaceResolution;
        org.telegram.messenger.camera.Size vhdVar = new org.telegram.messenger.camera.Size(0, 0);
        Preview preview = this.f3599;
        return (preview == null || (attachedSurfaceResolution = preview.getAttachedSurfaceResolution()) == null) ? vhdVar : new org.telegram.messenger.camera.Size(attachedSurfaceResolution.getWidth(), attachedSurfaceResolution.getHeight());
    }

    public final void m3738(int i) {
        if (this.f3613 == null || Build.VERSION.SDK_INT < 35 || m3817() <= 1) {
            return;
        }
        try {
            m3753(i);
            this.f3621 = true;
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public final void m3739(ListenableFuture listenableFuture, Context context, final Runnable runnable) {
        try {
            ProcessCameraProvider ur9Var = (ProcessCameraProvider) listenableFuture.get();
            this.f3624 = ur9Var;
            final ListenableFuture instanceAsync = ExtensionsManager.getInstanceAsync(context, ur9Var);
            instanceAsync.addListener(new Runnable() { // from class: 㚝
                @Override // java.lang.Runnable
                public final void run() {
                    CameraXController.this.m3781(instanceAsync, runnable);
                }
            }, ContextCompat.getMainExecutor(context));
        } catch (InterruptedException | ExecutionException e) {
            FileLog.e(e);
        }
    }

    public void setExposureCompensation(float f) {
        this.f3603 = f;
        Camera camera = this.f3613;
        if (camera == null || !camera.getCameraInfo().getExposureState().isExposureCompensationSupported()) {
            return;
        }
        Range exposureCompensationRange = this.f3613.getCameraInfo().getExposureState().getExposureCompensationRange();
        this.f3613.getCameraControl().setExposureCompensationIndex(Math.round(m3757(Float.valueOf(((Integer) exposureCompensationRange.getLower()).floatValue()), Float.valueOf(((Integer) exposureCompensationRange.getUpper()).floatValue()), Float.valueOf(Math.max(0.0f, Math.min(1.0f, f))))));
    }

    public void setCaptureRotation(int i) {
        ImageCapture imageCapture = this.f3632;
        if (imageCapture != null) {
            imageCapture.setTargetRotation(i);
        }
        VideoCapture videoCapture = this.f3594;
        if (videoCapture != null) {
            videoCapture.setTargetRotation(i);
        }
    }

    public void setRoundVideoConfig(boolean z, Range range) {
        this.f3614 = z;
        this.f3591 = range;
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public float[] getLensRatios() {
        if (m3775()) {
            return new float[]{this.f3576.factor, 1.0f, 2.0f};
        }
        if (this.f3613 == null || this.f3638 == null) {
            return null;
        }
        boolean zM3489 = CherrygramCameraConfig.INSTANCE.getFixZoomSlider();
        Camera camera = this.f3590;
        Camera camera2 = this.f3613;
        if (camera != camera2 || this.f3598 != zM3489) {
            this.f3590 = camera2;
            this.f3598 = zM3489;
            Range rangeM3708 = getZoomRatioRange(camera2.getCameraInfo());
            this.f3612 = m3720(this.f3638, this.f3613.getCameraInfo(), rangeM3708 != null ? ((Float) rangeM3708.getLower()).floatValue() : getMinZoomRatio());
        }
        return this.f3612;
    }

    public CaptureRequestOptions m3743(boolean z) {
        return m3774(z).build();
    }

    public void addLensSwitchListener(LensSwitchListener interfaceC0427) {
        if (this.f3602.contains(interfaceC0427)) {
            return;
        }
        this.f3602.add(interfaceC0427);
    }

    public final void m3745(float f) {
        if (f <= 0.05f) {
            m3755(false, 0);
        } else {
            int i = this.f3576.mainMaxTorchStrength;
            m3755(true, i > 1 ? Math.max(1, (int) (f * i)) : 0);
        }
    }

    public void focusToPoint(float f, float f2, boolean z) {
        FocusMeteringAction.Builder builder = new FocusMeteringAction.Builder(this.f3595.createPoint(f, f2), 7);
        if (z) {
            builder.disableAutoCancel();
        }
        Camera camera = this.f3613;
        if (camera == null || camera.getCameraControl() == null) {
            return;
        }
        this.f3613.getCameraControl().startFocusAndMetering(builder.build());
    }

    public final void m3747() {
        Camera camera = this.f3613;
        if (camera == null || this.f3640 || this.f3637 <= 0.05f) {
            return;
        }
        final boolean zHasFlashUnit = camera.getCameraInfo().hasFlashUnit();
        final boolean zM3767 = m3767();
        CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: 㐆
            public final String invoke() {
                return CameraXController.this.m3776(zHasFlashUnit, zM3767);
            }
        });
        setTorchIntensity(this.f3637);
    }

    public void m3748() {
        int i;
        if (this.f3624 != null) {
            boolean z = true;
            this.f3617 = !this.f3619;
            int iM3778 = m3778();
            Preview.Builder builder = new Preview.Builder();
            builder.setTargetRotation(iM3778);
            Integer numM3722 = m3722();
            ResolutionSelector resolutionSelectorBuild = numM3722 != null ? new ResolutionSelector.Builder().setAspectRatioStrategy(new AspectRatioStrategy(numM3722.intValue(), 0)).build() : new ResolutionSelector.Builder().setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY).setResolutionFilter(new ResolutionFilter() { // from class: Რ
                public final List filter(List list, int i2) {
                    return CameraXController.m3687(list, i2);
                }
            }).build();
            builder.setResolutionSelector(resolutionSelectorBuild);
            builder.setTargetFrameRate(VideoMessagesHelper.getFpsRange());
            if (!this.f3640 && this.f3579 == 4) {
                this.f3634 = CameraXUtils.getDefaultWideAngleCamera(this.f3624);
            } else if (m3775() && this.f3630) {
                this.f3634 = CameraXUtils.selectorForId(this.f3576.cameraId);
            } else {
                this.f3634 = this.f3640 ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
            }
            if (!this.f3640) {
                int i2 = this.f3579;
                if (i2 == 1) {
                    i = 3;
                } else if (i2 == 2) {
                    i = 2;
                } else if (i2 != 3) {
                    i = 0;
                } else {
                    i = 5;
                }
            } else if (CherrygramCameraConfig.INSTANCE.getBokehEffect()) {
                i = 1;
            } else {
                i = 0;
            }
            try {
                this.f3634 = this.f3627.getExtensionEnabledCameraSelector(this.f3634, i);
            } catch (Exception e) {
                CherrygramCameraConfig.INSTANCE.setBokehEffect(false);
                FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(e);
                this.f3634 = this.f3627.getExtensionEnabledCameraSelector(this.f3634, 0);
            }
            Quality qualityM4707 = CameraXUtils.getVideoQuality();
            Recorder.Builder qualitySelector = new Recorder.Builder().setMuxerFactory(new MuxerFactory() { // from class: 㘎
                public final Muxer create(int i3) {
                    return CameraXController.m3710(i3);
                }
            }).setQualitySelector(QualitySelector.from(qualityM4707, FallbackStrategy.higherQualityOrLowerThan(qualityM4707)));
            if (numM3722 != null) {
                qualitySelector.setAspectRatio(numM3722.intValue());
            }
            this.f3594 = VideoCapture.withOutput(qualitySelector.build());
            ImageCapture.Builder resolutionSelector = new ImageCapture.Builder().setCaptureMode(0).setTargetRotation(m3778()).setResolutionSelector(resolutionSelectorBuild);
            this.f3624.unbindAll();
            Preview previewBuild = builder.build();
            this.f3599 = previewBuild;
            previewBuild.setSurfaceProvider(this.f3588);
            if (this.f3609.getLifecycle().getCurrentState() != Lifecycle.State.DESTROYED) {
                if (this.f3619) {
                    try {
                        this.f3613 = this.f3624.bindToLifecycle(this.f3609, this.f3634, new UseCase[]{this.f3599, this.f3594});
                    } catch (Exception e2) {
                        if (m3791(e2)) {
                            return;
                        }
                        CherrygramCameraConfig.INSTANCE.setBokehEffect(false);
                        FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(e2);
                    }
                    if (usesCaptureRequestOptions()) {
                        Camera2CameraControl.from(this.f3613.getCameraControl()).setCaptureRequestOptions(m3743(this.f3640));
                    }
                } else {
                    ImageCapture imageCapture = this.f3632;
                    if (imageCapture != null) {
                        resolutionSelector.setFlashMode(imageCapture.getFlashMode());
                    }
                    Exception bindFailure;
                    ImageCapture useCaseBuild = resolutionSelector.build();
                    this.f3632 = useCaseBuild;
                    try {
                        this.f3613 = this.f3624.bindToLifecycle(this.f3609, this.f3634, new UseCase[]{this.f3599, this.f3594, useCaseBuild});
                        this.f3580 = false;
                        bindFailure = null;
                    } catch (IllegalArgumentException e3) {
                        bindFailure = e3;
                        FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(bindFailure);
                        this.f3580 = true;
                        try {
                            this.f3613 = this.f3624.bindToLifecycle(this.f3609, this.f3634, new UseCase[]{this.f3599, this.f3632});
                        } catch (IllegalArgumentException e4) {
                            bindFailure = e4;
                            z = false;
                        }
                    }
                    if (!z && m3791(bindFailure)) {
                        return;
                    }
                    if (this.f3613 != null && i == 0 && usesCaptureRequestOptions()) {
                        try {
                            Camera2CameraControl.from(this.f3613.getCameraControl()).setCaptureRequestOptions(m3743(this.f3640));
                        } catch (Exception e5) {
                            FileLog.e(e5);
                        }
                    }
                }
                m3770();
            }
        }
    }

    public final void m3749() {
        Camera camera;
        this.f3617 = false;
        this.f3624.unbindAll();
        this.f3633 = null;
        this.f3597 = null;
        this.f3581 = null;
        this.f3622 = null;
        this.f3632 = null;
        try {
            Preview previewM3782 = m3782();
            VideoCapture videoCaptureM3814 = m3814();
            previewM3782.setSurfaceProvider(this.f3608);
            ConcurrentCamera.SingleCameraConfig singleCameraConfig = new ConcurrentCamera.SingleCameraConfig(CameraSelector.DEFAULT_FRONT_CAMERA, new UseCaseGroup.Builder().addUseCase(previewM3782).addUseCase(videoCaptureM3814).build(), this.f3609);
            Preview previewM3783 = m3782();
            VideoCapture videoCaptureM3815 = m3814();
            previewM3783.setSurfaceProvider(this.f3606);
            for (Camera camera2 : this.f3624.bindToLifecycle(Arrays.asList(singleCameraConfig, new ConcurrentCamera.SingleCameraConfig(CameraSelector.DEFAULT_BACK_CAMERA, new UseCaseGroup.Builder().addUseCase(previewM3783).addUseCase(videoCaptureM3815).build(), this.f3609))).getCameras()) {
                Integer num = (Integer) Camera2CameraInfo.from(camera2.getCameraInfo()).getCameraCharacteristic(CameraCharacteristics.LENS_FACING);
                if (num == null || num.intValue() != 0) {
                    this.f3597 = camera2;
                } else {
                    this.f3633 = camera2;
                }
            }
            Camera camera3 = this.f3633;
            if (camera3 == null || (camera = this.f3597) == null) {
                throw new UnsupportedOperationException("Could not resolve front/back cameras from ConcurrentCamera by LENS_FACING");
            }
            this.f3581 = videoCaptureM3814;
            this.f3622 = videoCaptureM3815;
            boolean z = this.f3640;
            if (!z) {
                camera3 = camera;
            }
            this.f3613 = camera3;
            if (!z) {
                videoCaptureM3814 = videoCaptureM3815;
            }
            this.f3594 = videoCaptureM3814;
            if (usesCaptureRequestOptions()) {
                Camera2CameraControl.from(this.f3613.getCameraControl()).setCaptureRequestOptions(m3743(this.f3640));
            }
            m3732(this.f3633, true, this.f3640);
            m3732(this.f3597, false, !this.f3640);
        } catch (UnsupportedOperationException e) {
            m3730("Concurrent camera is not supported on this device. ", e);
        } catch (Exception e2) {
            m3730("Unknown error during binding concurrent camera: ", e2);
        }
    }

    public final void m3750() {
        try {
            this.f3624.unbindAll();
            this.f3624.bindToLifecycle(this.f3609, this.f3634, new UseCase[]{this.f3599, this.f3632});
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public boolean m3751() {
        return this.f3630;
    }

    public final void m3752() {
        this.f3596 = true;
        this.f3585 = false;
        m3726();
    }

    public void m3753(int i) {
        Camera camera = this.f3613;
        if (camera == null) {
            return;
        }
        applyCaptureRequestOptions(camera, this.f3640, i);
    }

    public void switchCamera() {
        this.f3640 = !this.f3640;
        this.f3630 = m3729();
        m3805();
    }

    public final void m3755(final boolean z, final int i) {
        String str;
        int i2;
        Context context = this.f3638;
        if (context != null) {
            if (z) {
                CameraXUtils.UltraWideInfo c0769 = this.f3576;
                str = c0769 != null ? c0769.mainCameraId : null;
            } else {
                str = this.f3587;
            }
            this.f3586 = -1;
            if (str != null) {
                try {
                    CameraManager cameraManager = (CameraManager) context.getSystemService(DeeplinkHelper.DeepLinksRepo.CG_Camera);
                    if (!z || i <= 1 || Build.VERSION.SDK_INT < 33 || (i2 = this.f3576.mainMaxTorchStrength) <= 1) {
                        cameraManager.setTorchMode(str, z);
                    } else {
                        cameraManager.turnOnTorchWithStrengthLevel(str, Math.min(i, i2));
                    }
                    if (!z) {
                        str = null;
                    }
                    this.f3587 = str;
                    CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: ඎ
                        public final String invoke() {
                            return CameraXController.m3696(z, i);
                        }
                    });
                } catch (Exception e) {
                    CherrygramLogger.e(new kotlin.jvm.functions.Function0<String>() { // from class: 㘚
                        public final String invoke() {
                            return CameraXController.m3700(e);
                        }
                    });
                    if (z) {
                        m3785(i);
                    } else {
                        this.f3587 = null;
                    }
                }
            }
        }
    }

    public final void m3756() {
        AndroidUtilities.runOnUIThread(new Runnable() { // from class: ມ
            @Override // java.lang.Runnable
            public final void run() {
                CameraXController.this.m3820();
            }
        });
    }

    public final float m3757(Float f, Float f2, Float f3) {
        return (f.floatValue() * (1.0f - f3.floatValue())) + (f2.floatValue() * f3.floatValue());
    }

    public final void m3758(File file, Runnable runnable, Runnable runnable2) {
        ImageCapture imageCapture = this.f3632;
        if (imageCapture != null) {
            imageCapture.takePicture(f3573, new CameraXImageCaptureCallback(file, this::isFrontface, runnable2, runnable));
        } else if (runnable2 != null) {
            runnable2.run();
        }
    }

    public boolean isInitiated() {
        return this.f3583;
    }

    public final void m3760() {
        this.f3587 = null;
        this.f3586 = -1;
    }

    public final void m3761() {
        this.f3596 = true;
        AndroidUtilities.cancelRunOnUIThread(this.f3625);
        AndroidUtilities.runOnUIThread(this.f3625, 1500L);
    }

    public void focusToPoint(int i, int i2, boolean z) {
        focusToPoint((float)i, (float)i2, z);
    }

    public float m3763() {
        Camera camera = this.f3613;
        ZoomState zoomState = camera != null ? (ZoomState) camera.getCameraInfo().getZoomState().getValue() : null;
        if (zoomState != null) {
            return zoomState.getZoomRatio();
        }
        return 1.0f;
    }

    public boolean usesCaptureRequestOptions() {
        if (this.f3614) {
            return false;
        }
        CherrygramCameraConfig c0791 = CherrygramCameraConfig.INSTANCE;
        if (c0791.getOpticalStabilisation() || c0791.getVideoStabilisation() || c0791.getContinuousAutofocus() || c0791.getNoiceReduction() || c0791.getFaceDetection()) {
            return true;
        }
        return !this.f3617 && VideoMessagesHelper.isCamera60Fps();
    }

    public void m3765() {
        if (this.f3613 == null || !this.f3621 || Build.VERSION.SDK_INT < 35) {
            return;
        }
        try {
            m3753(0);
            this.f3621 = false;
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public final void m3766() {
        AndroidUtilities.cancelRunOnUIThread(this.f3601);
        this.f3585 = false;
        this.f3605 = true;
        float f = this.f3578;
        this.f3578 = Float.NaN;
        if (this.f3613 != null && !Float.isNaN(this.f3603)) {
            setExposureCompensation(this.f3603);
        }
        Runnable runnable = this.f3626;
        if (runnable != null) {
            runnable.run();
        }
        this.f3584 = false;
        m3761();
        int i = this.f3604;
        if (this.f3613 != null && !Float.isNaN(f)) {
            setZoomRatio(f);
        }
        if (i != this.f3604 || this.f3585) {
            return;
        }
        m3786(null);
    }

    public final boolean m3767() {
        return this.f3613 != null && !this.f3640 && m3775() && this.f3630 && this.f3576.mainHasFlash && !this.f3613.getCameraInfo().hasFlashUnit();
    }

    public void attachExternalCamera(Context context, Camera camera, boolean z) {
        this.f3638 = context;
        this.f3613 = camera;
        this.f3640 = z;
        this.f3617 = false;
        m3734();
        this.f3605 = false;
        this.f3621 = false;
        if (this.f3614) {
            m3794(camera);
        } else if (usesCaptureRequestOptions()) {
            try {
                m3753(0);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        if (this.f3585) {
            this.f3584 = true;
            m3816(this.f3578);
        }
    }

    public boolean hasFlashUnit() {
        Camera camera = this.f3613;
        if (camera == null) {
            return false;
        }
        return camera.getCameraInfo().hasFlashUnit() || m3767();
    }

    public final void m3770() {
        Camera camera = this.f3613;
        if (camera == null) {
            return;
        }
        m3732(camera, this.f3640, true);
    }

    public void m3771(CameraXUtils.UltraWideInfo c0769, float f) {
        this.f3576 = c0769;
        this.f3620 = f;
        if (c0769 == null) {
            this.f3630 = false;
            if (this.f3585) {
                AndroidUtilities.cancelRunOnUIThread(this.f3601);
                this.f3585 = false;
                this.f3578 = Float.NaN;
                m3752();
            }
        }
    }

    public void setExternalLensSwitchDelegate(ExternalLensSwitchDelegate interfaceC0429) {
        this.f3610 = interfaceC0429;
    }

    public float resetZoom() {
        if (this.f3613 == null) {
            return 0.0f;
        }
        m3734();
        this.f3613.getCameraControl().setLinearZoom(0.0f);
        return 0.0f;
    }

    public CaptureRequestOptions.Builder m3774(boolean z) {
        int i = 1;
        CaptureRequestOptions.Builder builder = new CaptureRequestOptions.Builder();
        if (!this.f3614) {
            CherrygramCameraConfig c0791 = CherrygramCameraConfig.INSTANCE;
            if (c0791.getOpticalStabilisation()) {
                builder.setCaptureRequestOption(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, 1);
            }
            if (c0791.getVideoStabilisation()) {
                builder.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, 1);
            }
            if (c0791.getContinuousAutofocus()) {
                builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, Integer.valueOf(this.f3617 ? 4 : 3));
            }
            if (c0791.getNoiceReduction()) {
                builder.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, 1);
            }
            if (c0791.getFaceDetection()) {
                CaptureRequest.Key key = CaptureRequest.STATISTICS_FACE_DETECT_MODE;
                if (SharedConfig.getDevicePerformanceClass() >= 1 && z) {
                    i = 2;
                }
                builder.setCaptureRequestOption(key, Integer.valueOf(i));
            }
            if (!this.f3617) {
                CaptureRequest.Key key2 = CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE;
                Range range = this.f3591;
                if (range == null) {
                    range = VideoMessagesHelper.getFpsRange();
                }
                builder.setCaptureRequestOption(key2, range);
            }
        }
        return builder;
    }

    public final boolean m3775() {
        return this.f3576 != null && !this.f3640 && this.f3579 == 0 && this.f3633 == null;
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public void setSelectedPreset(float f) {
        this.f3589 = f;
    }

    public final String m3776(boolean z, boolean z2) {
        return "Torch restore on the settled lens: ultraWide=" + this.f3630 + ", hasFlashUnit=" + z + ", mainModuleTorch=" + z2 + ", intensity=" + this.f3637;
    }

    public void applyCaptureRequestOptions(Camera camera, boolean z, int i) {
        CaptureRequestOptions.Builder builderM3774 = m3774(z);
        if (i > 0 && Build.VERSION.SDK_INT >= 35) {
            builderM3774.setCaptureRequestOption(CaptureRequest.FLASH_MODE, 2);
            builderM3774.setCaptureRequestOption(CaptureRequest.FLASH_STRENGTH_LEVEL, Integer.valueOf(i));
        }
        Camera2CameraControl.from(camera.getCameraControl()).setCaptureRequestOptions(builderM3774.build());
    }

    public int m3778() {
        Context context;
        if (Build.VERSION.SDK_INT >= 30 && (context = this.f3638) != null) {
            try {
                return context.getDisplay().getRotation();
            } catch (UnsupportedOperationException e) {
                FileLog.e(e);
            }
        }
        return ((WindowManager) ApplicationLoader.applicationContext.getSystemService("window")).getDefaultDisplay().getRotation();
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public boolean isLensSwitching() {
        return this.f3613 != null;
    }

    public void setPreviewRotation(int i) {
        Preview preview = this.f3599;
        if (preview != null) {
            preview.setTargetRotation(i);
        }
    }

    public void setZoom(float f) {
        Camera camera = this.f3613;
        if (camera == null) {
            return;
        }
        ZoomState zoomState = (ZoomState) camera.getCameraInfo().getZoomState().getValue();
        if (Math.abs(this.f3636 - this.f3616) < 0.001f && zoomState != null) {
            this.f3636 = zoomState.getLinearZoom();
        }
        this.f3616 = f;
        AndroidUtilities.cancelRunOnUIThread(this.f3635);
        AndroidUtilities.runOnUIThread(this.f3635);
    }

    public final void m3781(ListenableFuture listenableFuture, Runnable runnable) {
        try {
            this.f3627 = (ExtensionsManager) listenableFuture.get();
            m3818();
            m3805();
            this.f3618 = -1.0f;
            if (this.f3585) {
                this.f3584 = true;
                m3816(this.f3578);
            }
            this.f3609.start();
            runnable.run();
            this.f3583 = true;
        } catch (InterruptedException | ExecutionException e) {
            FileLog.e(e);
        }
    }

    public final Preview m3782() {
        Preview.Builder builder = new Preview.Builder();
        builder.setTargetRotation(m3778());
        int iM4815 = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio();
        ResolutionSelector.Builder builder2 = new ResolutionSelector.Builder();
        if (iM4815 == 2) {
            builder.setResolutionSelector(new ResolutionSelector.Builder().setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY).setResolutionFilter(new ResolutionFilter() { // from class: ᵋ
                public final List filter(List list, int i) {
                    return CameraXController.m3715(list, i);
                }
            }).build());
        } else {
            int i = 1;
            if (iM4815 == 1) {
                i = 0;
            } else if (iM4815 != 0) {
                i = -1;
            }
            builder2.setAspectRatioStrategy(new AspectRatioStrategy(i, 0));
            builder.setResolutionSelector(builder2.build());
        }
        builder.setTargetFrameRate(VideoMessagesHelper.getFpsRange());
        return builder.build();
    }

    public void setFrontFace(boolean z) {
        Camera camera;
        Camera camera2 = this.f3613;
        boolean z2 = this.f3640;
        this.f3640 = z;
        Camera camera3 = this.f3633;
        if (camera3 == null || (camera = this.f3597) == null) {
            return;
        }
        if (!z) {
            camera3 = camera;
        }
        this.f3613 = camera3;
        this.f3594 = z ? this.f3581 : this.f3622;
        m3734();
        if (camera2 != null) {
            m3732(camera2, z2, false);
        }
        m3732(this.f3613, this.f3640, true);
    }

    public final void m3784(int i) {
        if (i == this.f3604 && this.f3596 && !this.f3585) {
            m3726();
        }
    }

    public final void m3785(int i) {
        this.f3586 = i;
        if (this.f3629 != null || this.f3638 == null) {
            return;
        }
        this.f3629 = new C0426();
        try {
            ((CameraManager) this.f3638.getSystemService(DeeplinkHelper.DeepLinksRepo.CG_Camera)).registerTorchCallback(this.f3629, new Handler(Looper.getMainLooper()));
        } catch (Exception e) {
            FileLog.e(e);
            this.f3629 = null;
        }
    }

    public final void m3786(ListenableFuture listenableFuture) {
        final int i = this.f3604 + 1;
        this.f3604 = i;
        Runnable runnable = new Runnable() { // from class: ฤ
            @Override // java.lang.Runnable
            public final void run() {
                CameraXController.this.m3819(i);
            }
        };
        if (listenableFuture == null) {
            runnable.run();
        } else {
            Context context = this.f3638;
            listenableFuture.addListener(runnable, context != null ? ContextCompat.getMainExecutor(context) : (Executor) Runnable::run);
        }
    }

    public int setNextFlashMode() {
        ImageCapture imageCapture = this.f3632;
        int i = 2;
        if (imageCapture == null) {
            return 2;
        }
        int flashMode = imageCapture.getFlashMode();
        if (flashMode == 0) {
            i = 1;
        } else if (flashMode != 1) {
            i = 0;
        }
        this.f3632.setFlashMode(i);
        return i;
    }

    public boolean hasFrontFaceCamera() {
        ProcessCameraProvider ur9Var = this.f3624;
        if (ur9Var == null) {
            return false;
        }
        try {
            return ur9Var.hasCamera(new CameraSelector.Builder().requireLensFacing(0).build());
        } catch (CameraInfoUnavailableException unused) {
            return false;
        }
    }

    public boolean isExposureCompensationSupported() {
        Camera camera = this.f3613;
        if (camera == null) {
            return false;
        }
        return camera.getCameraInfo().getExposureState().isExposureCompensationSupported();
    }

    public int getCameraEffect() {
        return this.f3579;
    }

    public final boolean m3791(final Exception exc) {
        if (!this.f3630 || !m3775()) {
            return false;
        }
        CherrygramLogger.e(new kotlin.jvm.functions.Function0<String>() { // from class: ᬨ
            public final String invoke() {
                return CameraXController.m3703(exc);
            }
        });
        this.f3576 = null;
        this.f3630 = false;
        AndroidUtilities.cancelRunOnUIThread(this.f3601);
        this.f3585 = false;
        this.f3578 = Float.NaN;
        this.f3618 = -1.0f;
        m3805();
        m3752();
        return true;
    }

    public final void m3792(Camera camera, int i) {
        if (camera == this.f3613 && i == this.f3611) {
            if (this.f3585) {
                m3766();
                return;
            }
            if (this.f3607 != null) {
                ZoomState zoomState = (ZoomState) camera.getCameraInfo().getZoomState().getValue();
                this.f3607.accept(Float.valueOf(zoomState != null ? zoomState.getLinearZoom() : 0.0f));
            }
            this.f3605 = true;
            Runnable runnable = this.f3593;
            if (runnable != null) {
                runnable.run();
            }
        }
    }

    public void updateInitialLensChoice() {
        this.f3630 = m3729();
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public void setOnZoomStateChanged(Runnable runnable) {
        this.f3593 = runnable;
        if (!this.f3605 || runnable == null) {
            return;
        }
        runnable.run();
    }

    public final void m3794(Camera camera) {
        try {
            Camera2CameraControl.from(camera.getCameraControl()).clearCaptureRequestOptions();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public void bindUseCasesKeepingZoom() {
        this.f3618 = this.f3613 != null ? getZoomRatio() : -1.0f;
        try {
            m3805();
        } finally {
            this.f3618 = -1.0f;
        }
    }

    public void setTorchIntensity(float f) {
        this.f3637 = f;
        if (this.f3613 == null) {
            return;
        }
        if (m3767()) {
            m3745(f);
            return;
        }
        if (Build.VERSION.SDK_INT < 35) {
            m3801(f >= 0.05f);
            return;
        }
        if (f <= 0.05f) {
            m3765();
            m3801(false);
        } else {
            int iMax = Math.max(1, (int) (f * m3817()));
            m3801(true);
            m3738(iMax);
        }
    }

    public final boolean m3797(float f) {
        if (!Float.isNaN(this.f3589)) {
            f = this.f3589;
        }
        if (this.f3630) {
            return f < 0.999f;
        }
        return f < 0.96f;
    }

    public int getCurrentFlashMode() {
        ImageCapture imageCapture = this.f3632;
        if (imageCapture != null) {
            return imageCapture.getFlashMode();
        }
        return 2;
    }

    public void recordVideo(final File file, final boolean z, CameraXView.VideoSavedCallback interfaceC0328) {
        ProcessCameraProvider ur9Var;
        if (this.f3632 == null || this.f3594 == null) {
            return;
        }
        Recording recording = this.f3577;
        if (recording != null) {
            try {
                recording.stop();
            } catch (Exception e) {
                FileLog.e(e);
            }
            this.f3577 = null;
        }
        if (this.f3580 && (ur9Var = this.f3624) != null && this.f3609 != null) {
            try {
                ur9Var.unbindAll();
                this.f3624.bindToLifecycle(this.f3609, this.f3634, new UseCase[]{this.f3599, this.f3594});
            } catch (Exception e2) {
                FileLog.e(e2);
            }
        }
        this.f3628 = interfaceC0328;
        FileOutputOptions fileOutputOptionsBuild = new FileOutputOptions.Builder(file).build();
        if (this.f3632.getFlashMode() == 1 && this.f3613 != null) {
            try {
                m3801(true);
            } catch (Exception e3) {
                FileLog.e(e3);
            }
        }
        try {
            this.f3577 = this.f3594.getOutput().prepareRecording(ApplicationLoader.applicationContext, fileOutputOptionsBuild).withAudioEnabled().start(f3573, new androidx.core.util.Consumer<VideoRecordEvent>() { // from class: 㫓
                public final void accept(VideoRecordEvent obj)  {
                    CameraXController.this.m3725(file, z, (VideoRecordEvent) obj);
                }
            });
        } catch (Exception e4) {
            FileLog.e(e4);
            this.f3577 = null;
        }
    }

    public void takePicture(final File file, final Runnable runnable) {
        if (this.f3619 || this.f3632 == null) {
            return;
        }
        if (!m3767() || this.f3632.getFlashMode() != 1) {
            m3758(file, runnable, null);
        } else {
            m3755(true, 0);
            AndroidUtilities.runOnUIThread(new Runnable() { // from class: ᖢ
                @Override // java.lang.Runnable
                public final void run() {
                    CameraXController.this.m3731(file, runnable);
                }
            }, 600L);
        }
    }

    public void m3801(final boolean z) {
        if (m3767()) {
            m3755(z, 0);
        } else if (hasFlashUnit()) {
            final ListenableFuture listenableFutureEnableTorch = this.f3613.getCameraControl().enableTorch(z);
            listenableFutureEnableTorch.addListener(new Runnable() { // from class: ᾝ
                @Override // java.lang.Runnable
                public final void run() {
                    CameraXController.m3719(listenableFutureEnableTorch, z);
                }
            }, f3573);
        }
    }

    public void m3802(float f) {
        Camera camera = this.f3613;
        if (camera != null) {
            Range rangeM3708 = getZoomRatioRange(camera.getCameraInfo());
            if (rangeM3708 != null) {
                f = Math.max(((Float) rangeM3708.getLower()).floatValue(), Math.min(((Float) rangeM3708.getUpper()).floatValue(), f));
            }
            ListenableFuture zoomRatio = this.f3613.getCameraControl().setZoomRatio(f);
            if (this.f3596) {
                m3786(zoomRatio);
            }
        }
    }

    public final void m3803(File file, Bitmap bitmap, long j) {
        if (this.f3628 != null) {
            String absolutePath = file.getAbsolutePath();
            if (bitmap != null) {
                ImageLoader.getInstance().putImageToCache(new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), bitmap), Utilities.MD5(absolutePath), false);
            }
            this.f3628.onFinishVideoRecording(absolutePath, j);
            this.f3628 = null;
        }
    }

    public boolean isAvailableHdrMode() {
        ExtensionsManager extensionsManager = this.f3627;
        if (extensionsManager != null) {
            try {
                return extensionsManager.isExtensionAvailable(this.f3634, 3);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return false;
    }

    public void m3805() {
        if (this.f3624 == null) {
            return;
        }
        if (this.f3587 != null && (!m3775() || !this.f3630)) {
            m3820();
        }
        if (m3736() && this.f3619) {
            m3749();
        } else {
            m3748();
        }
    }

    public void stopVideoRecording(boolean z) {
        this.f3582 = z;
        Recording recording = this.f3577;
        if (recording != null) {
            recording.stop();
        }
    }

    public boolean isAvailableWideMode() {
        ProcessCameraProvider ur9Var = this.f3624;
        if (ur9Var == null || this.f3576 != null) {
            return false;
        }
        return CameraXUtils.isWideAngleAvailable(ur9Var);
    }

    public void notifyCameraReady() {
        if (this.f3585) {
            m3766();
            return;
        }
        this.f3605 = true;
        Runnable runnable = this.f3593;
        if (runnable != null) {
            runnable.run();
        }
    }

    public boolean isAvailableNightMode() {
        ExtensionsManager extensionsManager = this.f3627;
        if (extensionsManager != null) {
            try {
                return extensionsManager.isExtensionAvailable(this.f3634, 2);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return false;
    }

    public final String m3810() {
        return "Lens settled: ultraWide=" + this.f3630 + ", zoom=" + getZoomRatio();
    }

    public final void m3811(final boolean z) {
        if (z) {
            m3820();
        } else {
            m3760();
        }
        this.f3585 = true;
        int i = 0;
        this.f3584 = false;
        this.f3630 = z;
        AndroidUtilities.cancelRunOnUIThread(this.f3601);
        AndroidUtilities.runOnUIThread(this.f3601, 2500L);
        CherrygramLogger.d("CherryCam", new kotlin.jvm.functions.Function0<String>() { // from class: ఆ
            public final String invoke() {
                return CameraXController.m3689(z);
            }
        });
        Runnable runnable = this.f3592;
        if (runnable != null) {
            runnable.run();
        }
        ArrayList arrayList = new ArrayList(this.f3602);
        int size = arrayList.size();
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ((LensSwitchListener) obj).onLensSwitchStarted(z);
        }
        ExternalLensSwitchDelegate interfaceC0429 = this.f3610;
        if (interfaceC0429 != null) {
            interfaceC0429.switchLens(z);
            return;
        }
        this.f3618 = this.f3578;
        try {
            m3805();
            this.f3618 = -1.0f;
            if (this.f3585) {
                this.f3584 = true;
            }
        } catch (Throwable th) {
            this.f3618 = -1.0f;
            throw th;
        }
    }

    public boolean isAvailableAutoMode() {
        ExtensionsManager extensionsManager = this.f3627;
        if (extensionsManager != null) {
            try {
                return extensionsManager.isExtensionAvailable(this.f3634, 5);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return false;
    }

    public final void m3813() {
        Context context;
        this.f3586 = -1;
        if (this.f3629 == null || (context = this.f3638) == null) {
            return;
        }
        try {
            ((CameraManager) context.getSystemService(DeeplinkHelper.DeepLinksRepo.CG_Camera)).unregisterTorchCallback(this.f3629);
        } catch (Exception e) {
            FileLog.e(e);
        }
        this.f3629 = null;
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public boolean isFrontface() {
        return this.f3640;
    }

    public final VideoCapture m3814() {
        return m3695(CameraXUtils.getVideoQuality());
    }

    public void initCamera(final Context context, boolean z, final Runnable runnable) {
        this.f3638 = context;
        this.f3640 = z;
        final ListenableFuture listenableFuture = ProcessCameraProvider.getInstance(context);
        listenableFuture.addListener(new Runnable() { // from class: ぶ
            @Override // java.lang.Runnable
            public final void run() {
                CameraXController.this.m3739(listenableFuture, context, runnable);
            }
        }, ContextCompat.getMainExecutor(context));
    }

    public final void m3816(float f) {
        if (this.f3584 && this.f3613 != null && !Float.isNaN(f) && m3775() && m3797(f) == this.f3630) {
            m3802(m3823(f));
        }
    }

    public int m3817() {
        if (m3767()) {
            return Math.max(1, this.f3576.mainMaxTorchStrength);
        }
        Camera camera = this.f3613;
        if (camera == null) {
            return 1;
        }
        return m3711(camera.getCameraInfo());
    }

    public final void m3818() {
        this.f3576 = null;
        boolean zM3729 = false;
        try {
            List listFilter = CameraSelector.DEFAULT_BACK_CAMERA.filter(this.f3624.getAvailableCameraInfos());
            if (!listFilter.isEmpty()) {
                CameraInfo cameraInfo = (CameraInfo) listFilter.get(0);
                this.f3576 = CameraXUtils.findSeparateUltraWide(this.f3624, cameraInfo);
                this.f3620 = CameraXUtils.getMaxZoomRatio(cameraInfo);
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        Boolean bool = this.f3600;
        if (bool == null) {
            zM3729 = m3729();
        } else if (bool.booleanValue() && this.f3576 != null) {
            zM3729 = true;
        }
        this.f3630 = zM3729;
        this.f3600 = null;
    }

    public final void m3819(final int i) {
        AndroidUtilities.runOnUIThread(new Runnable() { // from class: 㞤
            @Override // java.lang.Runnable
            public final void run() {
                CameraXController.this.m3784(i);
            }
        }, 120L);
    }

    public final void m3820() {
        this.f3586 = -1;
        if (this.f3587 != null) {
            m3755(false, 0);
        }
    }

    public void closeCamera() {
        m3820();
        m3813();
        ProcessCameraProvider ur9Var = this.f3624;
        if (ur9Var != null) {
            ur9Var.unbindAll();
        }
        CameraXLifecycle r1 = this.f3609;
        if (r1 != null) {
            r1.destroy();
        }
    }

    public final void m3822(File file, boolean z)  {
        long seconds=0;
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
        AndroidUtilities.runOnUIThread(()->m3803(thumbFile,thumb,durationSeconds));
    }

    @Override // defpackage.CherryZoomSliderView.ZoomController
    public float[] getZoomPresets() {
        if (m3775()) {
            return new float[]{this.f3576.factor};
        }
        if (this.f3613 == null || this.f3638 == null) {
            return null;
        }
        boolean zM3489 = CherrygramCameraConfig.INSTANCE.getFixZoomSlider();
        Camera camera = this.f3574;
        Camera camera2 = this.f3613;
        if (camera != camera2 || this.f3623 != zM3489) {
            this.f3574 = camera2;
            this.f3623 = zM3489;
            Range rangeM3708 = getZoomRatioRange(camera2.getCameraInfo());
            this.f3615 = m3681(this.f3638, this.f3613.getCameraInfo(), rangeM3708 != null ? ((Float) rangeM3708.getLower()).floatValue() : getMinZoomRatio(), false);
        }
        return this.f3615;
    }

    public final float m3823(float f) {
        return this.f3630 ? f / this.f3576.factor : Math.max(1.0f, f);
    }

    public void detachExternalCamera() {
        m3820();
        m3813();
        this.f3613 = null;
        m3734();
        this.f3605 = false;
        this.f3621 = false;
    }

    public interface LensSwitchListener {
        void onLensSettled();

        default void onLensSwitchStarted(boolean z) {
        }
    }
}
