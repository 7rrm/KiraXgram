/* Cherrygram 2022-2026 — github.com/arsLan4k1390 and contributors.
 * KiraXgram APK reconstruction, GPL-3.0-or-later. See ADDITIONAL_TERMS.md.
 * Source/repair limits: docs/recovery/round-camerax.md.
 */
package org.telegram.utils.recorder.round;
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


import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCharacteristics;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Range;
import android.util.Size;
import android.view.Display;
import android.view.Surface;
import android.view.TextureView;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.CameraState;
import androidx.camera.core.ConcurrentCamera;
import androidx.camera.core.DisplayOrientedMeteringPointFactory;
import androidx.camera.core.Preview;
import androidx.camera.core.SurfaceOrientedMeteringPointFactory;
import androidx.camera.core.SurfaceRequest;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.core.ZoomState;
import androidx.camera.extensions.ExtensionsManager;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.Executor;
import uz.unnarsx.cherrygram.core.firebase.crashlytics.FirebaseCrashlyticsHelper;

public final class RoundVideoCameraXController extends RoundVideoCameraSource {

    public volatile int f7625;

    public CameraXUtils.UltraWideInfo f7626;

    public volatile boolean f7627;

    public int f7628;

    public boolean f7629;

    public HandlerThread f7630;

    public boolean f7631;

    public long f7632;

    public boolean f7633;

    public boolean f7634;

    public C1285 f7635;

    public final RoundVideoCameraController.Callback f7636;

    public final TextureView f7637;

    public volatile int f7638;

    public boolean f7639;

    public final CherryZoomSliderView.ZoomController f7640;

    public C1287 f7641;

    public volatile RoundVideoSession.CameraFacing f7642;

    public volatile long f7643;

    public boolean f7645;

    public Observer<CameraState> f7646;

    public boolean f7647;

    public boolean f7648;

    public Camera f7649;

    public final CameraXController f7650;

    public volatile Handler f7651;

    public volatile boolean f7652;

    public Camera f7653;

    public boolean f7654;

    public volatile RoundVideoMp4Writer f7656;

    public Surface f7657;

    public C1287 f7659;

    public volatile boolean f7660;

    public volatile boolean f7661;

    public volatile float f7662;

    public Camera f7663;

    public boolean f7664;

    public boolean f7665;

    public volatile boolean f7666;

    public boolean f7667;

    public final int f7668;

    public int f7669;

    public boolean f7670;

    public final CameraXController.ExternalLensSwitchDelegate f7671;

    public RoundVideoSession.CameraFacing f7672;

    public final boolean f7673;

    public boolean f7674;

    public volatile boolean f7676;

    public ExtensionsManager f7677;

    public C1285 f7678;

    public boolean f7679;

    public int f7680;

    public Observer<CameraState> f7681;

    public Range f7683;

    public boolean f7684;

    public final int f7685;

    public volatile RoundVideoSession.CameraResolution f7687;

    public ProcessCameraProvider f7689;

    public final RoundVideoDiagnostics f7690;

    public volatile RoundVideoSession.FrameRate f7691;

    public long f7692;

    public C1285 f7693;

    public boolean f7695;

    public final boolean f7696;

    public volatile boolean f7697;

    public volatile RoundVideoGlProcessor f7698;

    public boolean f7700;

    public RoundVideoCodecRecorder f7701;

    public volatile Size f7702;

    public long f7703;

    public final Context f7704;

    public final TextureView.SurfaceTextureListener f7705;

    public volatile RoundVideoCodecRecorder f7706;

    public final Handler f7694 = new Handler(Looper.getMainLooper());

    public final CameraXLifecycle f7655 = new CameraXLifecycle();

    public final Executor f7644 = new Executor() { // from class: frb
        @Override // java.util.concurrent.Executor
        public final void execute(Runnable runnable) {
            RoundVideoCameraXController.this.m9365(runnable);
        }
    };

    public float f7675 = 1.0f;

    public final Runnable f7699 = new Runnable() { // from class: grb
        @Override // java.lang.Runnable
        public final void run() {
            RoundVideoCameraXController.this.m9409();
        }
    };

    public float f7686 = -1.0f;

    public final Runnable f7658 = new Runnable() { // from class: irb
        @Override // java.lang.Runnable
        public final void run() {
            RoundVideoCameraXController.this.m9369();
        }
    };

    public final Runnable f7682 = new Runnable() { // from class: jrb
        @Override // java.lang.Runnable
        public final void run() {
            RoundVideoCameraXController.this.m9325();
        }
    };

    public final Observer<CameraState> f7688 = new Observer<CameraState>() { // from class: krb
        @Override // defpackage.Observer<CameraState>
        public final void onChanged(CameraState obj) {
            RoundVideoCameraXController.this.m9433((CameraState) obj);
        }
    };

    public class C1282 implements CameraXController.ExternalLensSwitchDelegate {
        public C1282() {
        }

        public boolean canSwitchLens() {
            C1285 c1285 = RoundVideoCameraXController.this.f7635;
            return (!RoundVideoCameraXController.this.f7627 || RoundVideoCameraXController.this.f7660 || RoundVideoCameraXController.this.f7695 || RoundVideoCameraXController.this.f7676 || RoundVideoCameraXController.this.f7626 == null || RoundVideoCameraXController.this.f7653 == null || c1285 == null || c1285.f7712 != RoundVideoSession.CameraFacing.BACK) ? false : true;
        }

        public final void m9439() {
            RoundVideoCameraXController.this.f7690.log("CameraX lens switch first preview frame");
        }

        public void switchLens(boolean z) {
            C1285 c1285 = RoundVideoCameraXController.this.f7635;
            if (c1285 == null) {
                return;
            }
            RoundVideoCameraXController.this.f7695 = true;
            RoundVideoCameraXController.this.f7645 = true;
            RoundVideoCameraXController.this.f7694.removeCallbacks(RoundVideoCameraXController.this.f7658);
            RoundVideoDiagnostics osbVar = RoundVideoCameraXController.this.f7690;
            StringBuilder sb = new StringBuilder("CameraX lens switch started: ultraWide=");
            sb.append(z);
            sb.append(", recording=");
            sb.append(RoundVideoCameraXController.this.f7706 != null);
            osbVar.log(sb.toString());
            if (RoundVideoCameraXController.this.f7698 != null) {
                RoundVideoCameraXController.this.f7698.setSwitchHold(true);
                RoundVideoGlProcessor btbVar = RoundVideoCameraXController.this.f7698;
                RoundVideoSession.CameraFacing enumC1645 = c1285.f7712;
                btbVar.beginCameraSwitch(enumC1645, enumC1645, new Runnable() { // from class: jsb
                    @Override // java.lang.Runnable
                    public final void run() {
                        C1282.this.m9439();
                    }
                });
            }
            RoundVideoCameraXController.this.m9391(c1285.f7712, true);
        }
    }

    public class C1284 implements CherryZoomSliderView.ZoomController {
        public C1284() {
        }

        public float getMaxZoomRatio() {
            return RoundVideoCameraXController.this.f7650.getMaxZoomRatio();
        }

        public float getMinZoomRatio() {
            return RoundVideoCameraXController.this.f7650.getMinZoomRatio();
        }

        public float getZoomRatio() {
            return RoundVideoCameraXController.this.f7650.getZoomRatio();
        }

        public void setZoomRatio(float f) {
            if (!RoundVideoCameraXController.this.f7627 || RoundVideoCameraXController.this.f7653 == null) {
                return;
            }
            RoundVideoCameraXController.this.f7694.removeCallbacks(RoundVideoCameraXController.this.f7658);
            RoundVideoCameraXController.this.f7686 = f;
            RoundVideoCameraXController.this.f7650.setZoomRatio(f);
        }

        public float[] getLensRatios() {
            return RoundVideoCameraXController.this.f7650.getLensRatios();
        }

        public void setSelectedPreset(float f) {
            RoundVideoCameraXController.this.f7650.setSelectedPreset(f);
        }

        public boolean isLensSwitching() {
            return RoundVideoCameraXController.this.f7627 && !RoundVideoCameraXController.this.f7660 && RoundVideoCameraXController.this.f7635 != null && RoundVideoCameraXController.this.f7650.isLensSwitching();
        }

        public void setOnZoomStateChanged(Runnable runnable) {
            RoundVideoCameraXController.this.f7650.setOnZoomStateChanged(runnable);
        }

        public boolean isFrontface() {
            return RoundVideoCameraXController.this.f7650.isFrontface();
        }

        public float[] getZoomPresets() {
            return RoundVideoCameraXController.this.f7650.getZoomPresets();
        }
    }

    public static final class C1285 {

        public volatile boolean f7710;

        public final int f7711;

        public final RoundVideoSession.CameraFacing f7712;

        public final boolean f7713;

        public final String f7714;

        public final boolean f7715;

        public final float f7716;

        public final float f7717;

        public boolean f7718;

        public final boolean f7719;

        public final float f7720;

        public final int f7721;

        public C1285(int i, RoundVideoSession.CameraFacing enumC1645, boolean z, CameraInfo cameraInfo, boolean z2) {
            float fFloatValue;
            this.f7721 = i;
            this.f7713 = z2;
            this.f7712 = enumC1645;
            this.f7715 = z;
            Camera2CameraInfo camera2CameraInfoFrom = Camera2CameraInfo.from(cameraInfo);
            this.f7714 = camera2CameraInfoFrom.getCameraId();
            if (Build.VERSION.SDK_INT >= 30) {
                Range range = CameraXController.getZoomRatioRange(cameraInfo);
                if (range != null) {
                    fFloatValue = ((Float) range.getUpper()).floatValue();
                } else {
                    fFloatValue = 1.0f;
                }
            } else {
                Float f = (Float) camera2CameraInfoFrom.getCameraCharacteristic(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
                if (f != null) {
                    fFloatValue = f.floatValue();
                } else {
                    fFloatValue = 1.0f;
                }
            }
            RoundVideoSession.CameraFacing enumC1646 = RoundVideoSession.CameraFacing.BACK;
            float fM9319 = RoundVideoCameraXController.m9319(fFloatValue, 1.0f, enumC1645 == enumC1646 ? 10.0f : 4.0f);
            this.f7717 = fM9319;
            boolean z3 = false;
            float f2 = CameraXController.getInitialZoomRatio(cameraInfo, enumC1645 == RoundVideoSession.CameraFacing.FRONT);
            this.f7716 = f2;
            this.f7720 = fM9319 / f2;
            this.f7718 = enumC1645 == enumC1646 && cameraInfo.hasFlashUnit();
            Integer num = (Integer) camera2CameraInfoFrom.getCameraCharacteristic(CameraCharacteristics.SENSOR_ORIENTATION);
            this.f7711 = num == null ? -1 : num.intValue();
            Integer num2 = (Integer) camera2CameraInfoFrom.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_TIMESTAMP_SOURCE);
            if (num2 != null && num2.intValue() == 1) {
                z3 = true;
            }
            this.f7719 = z3;
        }
    }

    public class C1286 implements CameraXController.LensSwitchListener {

        public final RoundVideoCameraXController f7722;

        public final RoundVideoDiagnostics f7723;

        public C1286(RoundVideoCameraXController ksbVar, RoundVideoDiagnostics osbVar) {
            this.f7723 = osbVar;
            this.f7722 = ksbVar;
        }

        public void onLensSettled() {
            RoundVideoGlProcessor btbVar = this.f7722.f7698;
            if (btbVar != null) {
                btbVar.setSwitchHold(false);
            }
            this.f7723.log("CameraX lens settled");
        }
    }

    public static final class C1287 {

        public final C1285 f7724;

        public final SurfaceRequest f7725;

        public C1287(SurfaceRequest surfaceRequest, C1285 c1285) {
            this.f7725 = surfaceRequest;
            this.f7724 = c1285;
        }
    }

    public RoundVideoCameraXController(Context context, TextureView textureView, RoundVideoSession.OutputResolution r4, int i, RoundVideoSession.CameraResolution r6, RoundVideoSession.FrameRate enumC1646, boolean z, RoundVideoDiagnostics osbVar, RoundVideoCameraController.Callback interfaceC1890) {
        C1282 c1282 = new C1282();
        this.f7671 = c1282;
        this.f7705 = new TextureViewSurfaceTextureListenerC1283();
        this.f7640 = new C1284();
        this.f7704 = context.getApplicationContext();
        this.f7637 = textureView;
        this.f7668 = r4.getSize();
        this.f7685 = i;
        this.f7691 = enumC1646;
        this.f7673 = z;
        this.f7690 = osbVar;
        this.f7636 = interfaceC1890;
        this.f7696 = CherrygramCameraConfig.INSTANCE.getBokehEffect();
        CameraXController r2 = m9431();
        this.f7650 = r2;
        r2.setExternalLensSwitchDelegate(c1282);
        r2.addLensSwitchListener(new C1286(this, osbVar));
    }

    public void m9290() {
        m9307();
        m9363();
        this.f7694.post(new Runnable() { // from class: urb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9376();
            }
        });
        m9419(SystemClock.elapsedRealtime(), new Runnable() { // from class: vrb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9430();
            }
        });
    }

    public static String m9291() {
        CherrygramCameraConfig r0 = CherrygramCameraConfig.INSTANCE;
        return String.format(Locale.US, "v2, fps60=%b, quality=%d, aspect=%d, ultraWideStart=%b, enhancements=%b%b%b%b%b", Boolean.valueOf(VideoMessagesHelper.isCamera60Fps()), Integer.valueOf(CameraXUtils.getRoundVideoQualityShortSide()), Integer.valueOf(r0.getCameraAspectRatio()), Boolean.valueOf(r0.getStartFromUltraWideCam()), Boolean.valueOf(r0.getOpticalStabilisation()), Boolean.valueOf(r0.getVideoStabilisation()), Boolean.valueOf(r0.getContinuousAutofocus()), Boolean.valueOf(r0.getNoiceReduction()), Boolean.valueOf(r0.getFaceDetection()));
    }

    private void m9307() {
        m9357(this.f7651);
    }

    public void m9373(RoundVideoCodecRecorder nsbVar) {
        if (this.f7627 && !this.f7660 && this.f7706 == nsbVar) {
            m9307();
            this.f7661 = true;
            this.f7690.log("CameraX common A/V start completed: segmentElapsedMs=" + m9332(this.f7703));
            this.f7636.onRecordingStarted();
        }
    }

    public static float m9319(float f, float f2, float f3) {
        return Math.max(f2, Math.min(f3, f));
    }

    public void m9321(Exception exc) {
        this.f7690.error("CameraX error", exc);
        this.f7636.onError(exc);
    }

    public void m9325() {
        RoundVideoCodecRecorder nsbVar = this.f7701;
        if (!this.f7627 || this.f7660 || nsbVar == null || this.f7706 != nsbVar) {
            return;
        }
        this.f7701 = null;
        m9321(new IllegalStateException("Timed out waiting for synchronized audio and video start"));
    }

    private boolean m9327(RoundVideoSession.CameraFacing enumC1645) {
        C1285 c1285 = this.f7635;
        boolean z = this.f7670;
        Camera camera = z ? this.f7649 : this.f7663;
        final C1285 c1286 = z ? this.f7693 : this.f7678;
        if (!this.f7676 || this.f7698 == null || !this.f7697 || !this.f7666 || this.f7653 == null || c1285 == null || camera == null || c1286 == null || c1286.f7712 != enumC1645) {
            return false;
        }
        final long jElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos();
        this.f7694.removeCallbacks(this.f7658);
        try {
            this.f7650.setTorchIntensity(0.0f);
            this.f7650.setZoomRatio(c1285.f7716);
        } catch (Exception e) {
            this.f7690.error("CameraX outgoing camera reset failed", e);
        }
        this.f7670 = !this.f7670;
        m9404(camera, c1286);
        m9390();
        this.f7698.setSecondaryInputActive(this.f7670, new Runnable() { // from class: rrb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9356(c1286, jElapsedRealtimeNanos);
            }
        });
        this.f7695 = false;
        this.f7690.log("CameraX switch path: DUAL_ACTIVE, activeId=" + c1286.f7714 + ", standbyId=" + c1285.f7714 + ", input=" + (this.f7670 ? 1 : 0) + ", elapsedMs=" + m9332(jElapsedRealtimeNanos));
        this.f7636.onConfigured(m9378(c1286, this.f7702), true);
        this.f7694.post(new Runnable() { // from class: trb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9407(c1286);
            }
        });
        return true;
    }

    private void m9329() {
        if (this.f7630 != null) {
            return;
        }
        HandlerThread handlerThread = new HandlerThread("RoundVideoCameraX");
        this.f7630 = handlerThread;
        handlerThread.start();
        this.f7651 = new Handler(this.f7630.getLooper());
    }

    private static long m9332(long j) {
        if (j == 0) {
            return -1L;
        }
        return (SystemClock.elapsedRealtimeNanos() - j) / 1000000;
    }

    private void m9337(Runnable runnable) {
        Handler handler = this.f7651;
        if (handler != null) {
            handler.post(runnable);
        }
    }

    private void m9338(RoundVideoSession.CameraFacing enumC1645) {
        C1285 c1285 = this.f7635;
        if (!this.f7627 || this.f7660 || this.f7695 || c1285 == null || enumC1645 == c1285.f7712) {
            return;
        }
        if (this.f7676 && this.f7665) {
            this.f7690.log("CameraX dual-active switch skipped: standby camera is unavailable");
            return;
        }
        this.f7695 = true;
        this.f7662 = 0.0f;
        this.f7636.onCameraSwitchStarted(enumC1645);
        this.f7690.log("CameraX switch started: from=" + c1285.f7712 + ", to=" + enumC1645 + ", dualActive=" + this.f7676);
        if (!this.f7676) {
            if (this.f7698 != null) {
                this.f7698.beginCameraSwitch(c1285.f7712, enumC1645, new Runnable() { // from class: drb
                    @Override // java.lang.Runnable
                    public final void run() {
                        RoundVideoCameraXController.this.m9405();
                    }
                });
            }
            m9391(enumC1645, true);
        } else {
            if (m9327(enumC1645)) {
                return;
            }
            this.f7672 = enumC1645;
            this.f7690.log("CameraX switch path: waiting for DUAL_ACTIVE standby camera");
        }
    }

    public static int m9340() {
        CherrygramCameraConfig r0 = CherrygramCameraConfig.INSTANCE;
        if (r0.getRearCamFallbackSettings() == m9291().hashCode()) {
            return r0.getRearCamFallbackLevel();
        }
        return 0;
    }

    public static void m9346(int i) {
        CherrygramCameraConfig r0 = CherrygramCameraConfig.INSTANCE;
        if (i > 1) {
            r0.setCameraXFpsRange(0);
            r0.setVideoStabilisation(false);
            r0.setOpticalStabilisation(false);
            r0.setContinuousAutofocus(false);
            r0.setNoiceReduction(false);
            r0.setFaceDetection(false);
            if (i == 3 && r0.getCameraResolution() > 720) {
                r0.setCameraResolution(720);
            }
        }
        r0.setRearCamFallbackLevel(i);
        r0.setRearCamFallbackSettings(m9291().hashCode());
    }

    public void m9375(RoundVideoCodecRecorder nsbVar) {
        if (!this.f7627 || this.f7660 || this.f7706 != nsbVar || this.f7698 == null) {
            return;
        }
        try {
            this.f7698.startRecording(nsbVar.getTimeOriginNs());
            this.f7690.log("CameraX common A/V start armed: segmentElapsedMs=" + m9332(this.f7703));
        } catch (RuntimeException e) {
            m9307();
            m9321(e);
        }
    }

    public void m9352() {
        final RoundVideoCodecRecorder nsbVar = this.f7706;
        if (!this.f7627 || this.f7660 || nsbVar == null || nsbVar.isStarted()) {
            return;
        }
        try {
            this.f7701 = nsbVar;
            Handler handler = this.f7651;
            if (handler != null) {
                handler.removeCallbacks(this.f7682);
                handler.postDelayed(this.f7682, 3000L);
            }
            nsbVar.startRecording(new Runnable() { // from class: zqb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9374(nsbVar);
                }
            }, new Runnable() { // from class: arb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9384(nsbVar);
                }
            });
            this.f7690.log("CameraX first frame received; audio startup requested: segmentElapsedMs=" + m9332(this.f7703));
        } catch (RuntimeException e) {
            m9307();
            m9321(e);
        }
    }

    private static int m9354(Size size) {
        return Math.min(size.getWidth(), size.getHeight());
    }

    public void m9355() {
        RoundVideoSession.CameraFacing enumC1645 = this.f7672;
        if (enumC1645 != null && this.f7676 && this.f7697 && this.f7666) {
            this.f7672 = null;
            if (m9327(enumC1645)) {
                return;
            }
            this.f7695 = false;
        }
    }

    public final void m9356(final C1285 c1285, final long j) {
        this.f7637.post(new Runnable() { // from class: asb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9394(c1285, j);
            }
        });
    }

    public final void m9357(Handler handler) {
        if (handler != null) {
            handler.removeCallbacks(this.f7682);
        }
        this.f7701 = null;
    }

    public final void m9358(ListenableFuture listenableFuture) {
        try {
            this.f7689 = (ProcessCameraProvider) listenableFuture.get();
            this.f7690.log("CameraX provider ready");
            m9383();
            if (this.f7696) {
                final ListenableFuture instanceAsync = ExtensionsManager.getInstanceAsync(this.f7704, this.f7689);
                instanceAsync.addListener(new Runnable() { // from class: prb
                    @Override // java.lang.Runnable
                    public final void run() {
                        RoundVideoCameraXController.this.m9406(instanceAsync);
                    }
                }, ContextCompat.getMainExecutor(this.f7704));
            } else {
                this.f7674 = true;
                m9362();
            }
        } catch (Exception e) {
            m9321(e);
        }
    }

    public final void m9359() {
        RoundVideoSession.CameraFacing enumC1645;
        if (!this.f7627 || this.f7660 || (enumC1645 = this.f7642) == null) {
            return;
        }
        m9391(enumC1645, false);
    }

    public final Camera m9360(CameraSelector cameraSelector, Preview preview) {
        try {
            Camera cameraM14851 = this.f7689.bindToLifecycle(this.f7655, cameraSelector, preview, CameraXController.m3695(CameraXUtils.getVideoQuality()));
            this.f7690.log("CameraX bound with idle VideoCapture");
            return cameraM14851;
        } catch (IllegalArgumentException e) {
            this.f7690.log("CameraX Preview+VideoCapture rejected, using Preview only: " + e);
            return this.f7689.bindToLifecycle(this.f7655, cameraSelector, preview);
        }
    }

    public final void m9361(Camera camera, CameraState cameraState) {
        CameraState.StateError error = cameraState.getError();
        if (error == null || !this.f7627 || this.f7660 || error.getType() != CameraState.ErrorType.CRITICAL) {
            return;
        }
        if (camera == this.f7653) {
            m9321(new IllegalStateException("CameraX critical error: " + error.getCode(), error.getCause()));
        } else {
            this.f7665 = true;
            this.f7690.log("CameraX standby camera error: code=" + error.getCode());
        }
    }

    public final void m9362() {
        if (!this.f7627 || this.f7660 || this.f7634 || this.f7689 == null || !this.f7674 || !this.f7637.isAvailable()) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this.f7704, "android.permission.CAMERA") != 0) {
            m9321(new SecurityException("Camera permission is not granted"));
        } else if (ContextCompat.checkSelfPermission(this.f7704, "android.permission.RECORD_AUDIO") != 0) {
            m9321(new SecurityException("Audio recording permission is not granted"));
        } else {
            this.f7634 = true;
            m9391(this.f7642, false);
        }
    }

    public final void m9363() {
        RoundVideoCodecRecorder nsbVar = this.f7706;
        if (nsbVar != null) {
            long jM10735 = nsbVar.requestStop();
            if (this.f7698 == null || jM10735 == Long.MAX_VALUE) {
                return;
            }
            this.f7698.stopRecordingAt(jM10735);
        }
    }

    public final CameraSelector m9364() {
        return this.f7628 >= 1 ? CameraSelector.DEFAULT_BACK_CAMERA : CameraXUtils.getRoundVideoCameraSelector(this.f7689, false);
    }

    public final void m9365(Runnable runnable) {
        Handler handler = this.f7651;
        if (handler == null || !handler.post(runnable)) {
            runnable.run();
        }
    }

    public final void m9382(C1285 c1285) {
        if (c1285.f7721 == this.f7638 && this.f7627) {
            this.f7695 = false;
            this.f7645 = false;
            m9390();
            this.f7650.notifyCameraReady();
            RoundVideoSession.CameraFacing enumC1645 = this.f7642;
            if (enumC1645 == null || enumC1645 == c1285.f7712) {
                return;
            }
            m9338(enumC1645);
        }
    }

    public final void m9367() {
        Handler handler = this.f7651;
        if (handler == null || this.f7701 == null) {
            return;
        }
        handler.removeCallbacks(this.f7682);
        handler.postDelayed(this.f7682, 5500L);
    }

    public final void m9368(String str) {
        this.f7694.removeCallbacks(this.f7699);
        if (!this.f7627 || this.f7660) {
            return;
        }
        Camera camera = this.f7653;
        CameraState cameraState = camera == null ? null : (CameraState) camera.getCameraInfo().getCameraState().getValue();
        CameraState.StateError error = cameraState == null ? null : cameraState.getError();
        if (error != null && error.getCode() == 2) {
            int i = this.f7669;
            this.f7669 = i + 1;
            if (i < 3) {
                m9390();
                return;
            }
        }
        if (this.f7676) {
            this.f7690.log("CameraX rear camera recovery: leaving dual-active, reason=" + str);
            this.f7700 = true;
            this.f7676 = false;
            this.f7670 = false;
            this.f7672 = null;
            if (this.f7698 != null) {
                this.f7698.setSecondaryInputActive(false);
            }
        } else if (!m9429(str)) {
            m9408(new IllegalStateException("Rear camera delivers no frames: " + str));
            return;
        }
        this.f7695 = true;
        this.f7645 = false;
        m9337(new Runnable() { // from class: orb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9367();
            }
        });
        if (this.f7698 != null) {
            this.f7698.setSwitchHold(false);
            RoundVideoGlProcessor btbVar = this.f7698;
            RoundVideoSession.CameraFacing enumC1645 = RoundVideoSession.CameraFacing.BACK;
            btbVar.beginCameraSwitch(enumC1645, enumC1645, null);
        }
        m9391(RoundVideoSession.CameraFacing.BACK, true);
    }

    public final void m9369() {
        C1285 c1285 = this.f7635;
        if (this.f7653 == null || c1285 == null) {
            return;
        }
        float fPow = c1285.f7716 * ((float) Math.pow(c1285.f7720, this.f7662));
        ZoomState zoomState = (ZoomState) this.f7653.getCameraInfo().getZoomState().getValue();
        if (zoomState != null) {
            fPow = m9319(fPow, zoomState.getMinZoomRatio(), zoomState.getMaxZoomRatio());
        }
        float f = this.f7686;
        if (f <= 0.0f) {
            f = fPow;
        }
        double dLog = Math.log(fPow / f);
        float fExp = Math.abs(dLog) < 0.01d ? fPow : (float) (((double) f) * Math.exp(0.30000001192092896d * dLog));
        this.f7686 = fExp;
        this.f7650.m3802(fExp);
        if (fExp != fPow) {
            this.f7694.postDelayed(this.f7658, 16L);
        }
    }

    public final void m9370(Size size, int i, boolean z) throws java.io.IOException {
        Surface surface = null;
        RoundVideoMp4Writer ctbVar = this.f7656;
        long j = this.f7643;
        int i2 = this.f7668;
        int i3 = this.f7685;
        int iM12474 = this.f7691.getValue();
        RoundVideoDiagnostics osbVar = this.f7690;
        RoundVideoCameraController.Callback interfaceC1890 = this.f7636;
        Objects.requireNonNull(interfaceC1890);
        RoundVideoCodecRecorder.ErrorListener bqbVar = interfaceC1890::onError;
        RoundVideoCameraController.Callback interfaceC1891 = this.f7636;
        Objects.requireNonNull(interfaceC1891);
        RoundVideoCodecRecorder nsbVar = new RoundVideoCodecRecorder(ctbVar, j, i2, i3, iM12474, osbVar, bqbVar, interfaceC1891::onSegmentInterrupted);
        RoundVideoCameraController.Callback interfaceC1892 = this.f7636;
        Objects.requireNonNull(interfaceC1892);
        nsbVar.setAmplitudeListener(interfaceC1892::onAmplitude);
        Surface surfaceM10752 = nsbVar.prepare();
        try {
            SurfaceTexture surfaceTexture = this.f7637.getSurfaceTexture();
            if (surfaceTexture == null) {
                throw new IllegalStateException("Preview SurfaceTexture is not available");
            }
            int iMax = Math.max(1, Math.min(1080, Math.min(this.f7637.getWidth(), this.f7637.getHeight())));
            surfaceTexture.setDefaultBufferSize(iMax, iMax);
            Surface surface2 = new Surface(surfaceTexture);
            surface = surface2;
            {
                boolean z2 = this.f7676;
                int i4 = this.f7668;
                boolean z3 = this.f7673;
                RoundVideoDiagnostics osbVar2 = this.f7690;
                RoundVideoCameraController.Callback interfaceC1893 = this.f7636;
                Objects.requireNonNull(interfaceC1893);
                this.f7698 = new RoundVideoGlProcessor(size, surfaceM10752, surface2, z2, i4, i, z, z3, osbVar2, 0L, nsbVar, interfaceC1893::onError);
                this.f7698.setDisplayRotation(this.f7625);
                this.f7698.setFirstFrameListener(new Runnable() { // from class: gsb
                    @Override // java.lang.Runnable
                    public final void run() {
                        RoundVideoCameraXController.this.m9380();
                    }
                });
                this.f7698.start();
                this.f7657 = surface2;
                this.f7706 = nsbVar;
            }
        } catch (RuntimeException error) {
            if (this.f7698 != null) { this.f7698.stop(); this.f7698 = null; }
            if (surface != null) surface.release();
            nsbVar.stop();
            throw error;
        }
    }

    public final void m9371() {
        C1287 c1287 = this.f7641;
        if (this.f7629 || c1287 == null || this.f7698 == null || !this.f7676) {
            return;
        }
        this.f7641 = null;
        if (!this.f7627 || this.f7660 || c1287.f7724.f7721 != this.f7638) {
            c1287.f7725.willNotProvideSurface();
            return;
        }
        Size resolution = c1287.f7725.getResolution();
        int iM9354 = m9354(resolution);
        try {
            this.f7698.configureSecondaryInput(resolution, iM9354, c1287.f7724.f7719);
            Surface surfaceM4228 = this.f7698.getSecondaryCameraSurface();
            if (surfaceM4228 == null) {
                throw new IllegalStateException("Secondary camera surface is unavailable");
            }
            this.f7629 = true;
            c1287.f7725.provideSurface(surfaceM4228, this.f7644, new Consumer<SurfaceRequest.Result>() { // from class: isb
                @Override // defpackage.Consumer<SurfaceRequest.Result>
                public final void accept(SurfaceRequest.Result obj) {
                    RoundVideoCameraXController.this.m9395((SurfaceRequest.Result) obj);
                }
            });
            this.f7666 = true;
            this.f7690.log("CameraX dual secondary input configured: size=" + resolution + ", crop=" + iM9354 + ", segmentElapsedMs=" + m9332(this.f7703));
            this.f7694.post(this::m9355);
        } catch (Exception e) {
            c1287.f7725.willNotProvideSurface();
            this.f7694.post(new Runnable() { // from class: hsb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9424(e);
                }
            });
        }
    }

    public final void m9374(final RoundVideoCodecRecorder nsbVar) {
        m9337(new Runnable() { // from class: brb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9375(nsbVar);
            }
        });
    }

    public final void m9376() {
        this.f7694.removeCallbacks(this.f7699);
        this.f7694.removeCallbacks(this.f7658);
        this.f7686 = -1.0f;
        this.f7635 = null;
        Camera camera = this.f7649;
        if (camera != null && this.f7681 != null) {
            camera.getCameraInfo().getCameraState().removeObserver(this.f7681);
        }
        Camera camera2 = this.f7663;
        if (camera2 != null && this.f7646 != null) {
            camera2.getCameraInfo().getCameraState().removeObserver(this.f7646);
        }
        this.f7649 = null;
        this.f7663 = null;
        this.f7693 = null;
        this.f7678 = null;
        this.f7681 = null;
        this.f7646 = null;
        Camera camera3 = this.f7653;
        if (camera3 != null) {
            camera3.getCameraInfo().getCameraState().removeObserver(this.f7688);
            this.f7653 = null;
        }
        this.f7650.detachExternalCamera();
        ProcessCameraProvider ur9Var = this.f7689;
        if (ur9Var != null) {
            try {
                ur9Var.unbindAll();
            } catch (Exception e) {
                this.f7690.error("CameraX unbind failed", e);
            }
        }
    }

    @Override // defpackage.RoundVideoCameraSource
    public boolean setCameraFacing(RoundVideoSession.CameraFacing enumC1645) {
        this.f7642 = enumC1645;
        if (!this.f7627 || this.f7660 || this.f7653 == null) {
            return false;
        }
        m9338(enumC1645);
        return this.f7695;
    }

    public final RoundVideoCameraController.CameraInfo m9378(C1285 c1285, Size size) {
        return new RoundVideoCameraController.CameraInfo(c1285.f7712, this.f7687, this.f7691, size, c1285.f7720, c1285.f7718);
    }

    public final void m9379(Handler handler, HandlerThread handlerThread) {
        m9357(handler);
        m9363();
        m9388();
        m9393();
        handlerThread.quitSafely();
    }

    public final void m9380() {
        m9337(new Runnable() { // from class: yqb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9352();
            }
        });
    }

    public final boolean m9381(RoundVideoSession.CameraFacing enumC1645) {
        if (!this.f7700 && CherrygramCameraConfig.INSTANCE.getUseDualCamera()) {
            try {
                ProcessCameraProvider ur9Var = this.f7689;
                String cameraId = Camera2CameraInfo.from(ur9Var.getCameraInfo(CameraXUtils.getRoundVideoCameraSelector(ur9Var, true))).getCameraId();
                ProcessCameraProvider ur9Var2 = this.f7689;
                String cameraId2 = Camera2CameraInfo.from(ur9Var2.getCameraInfo(CameraXUtils.getRoundVideoCameraSelector(ur9Var2, false))).getCameraId();
                Iterator it = this.f7689.getAvailableConcurrentCameraInfos().iterator();
                while (it.hasNext()) {
                    Iterator it2 = ((List) it.next()).iterator();
                    boolean z = false;
                    boolean z2 = false;
                    while (it2.hasNext()) {
                        String cameraId3 = Camera2CameraInfo.from((CameraInfo) it2.next()).getCameraId();
                        if (cameraId3.equals(cameraId)) {
                            z = true;
                        }
                        if (cameraId3.equals(cameraId2)) {
                            z2 = true;
                        }
                    }
                    if (z && z2) {
                        this.f7690.log("CameraX dual-active capability: supported=true, pair=" + cameraId + "+" + cameraId2);
                        return true;
                    }
                }
                this.f7690.log("CameraX dual-active capability: supported=false, reason=pair not advertised");
            } catch (Exception e) {
                this.f7690.log("CameraX dual-active capability unavailable: " + e);
            }
            this.f7700 = true;
        }
        return false;
    }

    public final void m9383() {
        String str;
        boolean z = this.f7628 >= 1;
        ProcessCameraProvider ur9Var = this.f7689;
        if (ur9Var != null) {
            if (this.f7654 && this.f7684 == z) {
                return;
            }
            this.f7654 = true;
            this.f7684 = z;
            try {
                CameraInfo cameraInfo = ur9Var.getCameraInfo(m9364());
                this.f7626 = CameraXUtils.findSeparateUltraWide(this.f7689, cameraInfo);
                this.f7675 = Math.min(10.0f, CameraXUtils.getMaxZoomRatio(cameraInfo));
            } catch (Exception e) {
                this.f7690.log("CameraX virtual ultra-wide unavailable: " + e);
                this.f7626 = null;
            }
            this.f7650.m3771(this.f7626, this.f7675);
            this.f7650.updateInitialLensChoice();
            RoundVideoDiagnostics osbVar = this.f7690;
            if (this.f7626 == null) {
                str = "none";
            } else {
                str = "id=" + this.f7626.cameraId + ", factor=" + this.f7626.factor + ", startOnUltraWide=" + this.f7650.m3751();
            }
            osbVar.log("CameraX virtual ultra-wide: ".concat(str));
        }
    }

    public final void m9384(final RoundVideoCodecRecorder nsbVar) {
        m9337(new Runnable() { // from class: crb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9373(nsbVar);
            }
        });
    }

    public final void m9385(int i, CameraState.StateError stateError) {
        if (this.f7627 && !this.f7660 && i == this.f7638) {
            m9368("critical error " + stateError.getCode());
        }
    }

    public final void m9386(C1285 c1285, SurfaceRequest.TransformationInfo transformationInfo) {
        this.f7690.log("CameraX dual transform: input=" + (c1285.f7713 ? 1 : 0) + ", rotation=" + transformationInfo.getRotationDegrees() + ", hasCameraTransform=" + transformationInfo.hasCameraTransform() + ", mirroring=" + transformationInfo.isMirroring() + ", crop=" + transformationInfo.getCropRect());
    }

    public final boolean m9387(CameraSelector cameraSelector) {
        try {
            return this.f7689.hasCamera(cameraSelector);
        } catch (Exception unused) {
            return false;
        }
    }

    public final void m9388() {
        C1287 c1287 = this.f7659;
        if (c1287 != null) {
            c1287.f7725.willNotProvideSurface();
            this.f7659 = null;
        }
        C1287 c1288 = this.f7641;
        if (c1288 != null) {
            c1288.f7725.willNotProvideSurface();
            this.f7641 = null;
        }
    }

    public final Preview m9389(Range range, int i, int i2) {
        Preview.Builder resolutionSelector = new Preview.Builder().setResolutionSelector(CameraXUtils.createRoundVideoResolutionSelector(i, this.f7668, i2));
        if (range != null) {
            resolutionSelector.setTargetFrameRate(range);
        }
        return resolutionSelector.build();
    }

    public final void m9390() {
        this.f7694.removeCallbacks(this.f7699);
        RoundVideoGlProcessor btbVar = this.f7698;
        this.f7680 = btbVar == null ? 0 : btbVar.getUsableFrameCount();
        this.f7639 = false;
        this.f7648 = false;
        this.f7692 = SystemClock.elapsedRealtime();
        this.f7694.postDelayed(this.f7699, 250L);
    }

    public final void m9391(RoundVideoSession.CameraFacing enumC1645, boolean z) {
        Exception bindFailure;
        CameraSelector cameraSelector;
        Preview previewM9389;
        long j;
        Camera cameraM9360;
        if (!this.f7627 || this.f7660 || this.f7689 == null) {
            return;
        }
        this.f7634 = false;
        this.f7625 = m9420();
        boolean zM9397 = m9397();
        boolean z2 = zM9397 && enumC1645 == RoundVideoSession.CameraFacing.FRONT;
        if (!z && this.f7706 == null && Build.VERSION.SDK_INT >= 30 && this.f7628 == 0 && !zM9397 && m9381(enumC1645) && m9434(enumC1645)) {
            return;
        }
        this.f7676 = false;
        RoundVideoSession.CameraFacing enumC1646 = RoundVideoSession.CameraFacing.BACK;
        int i = enumC1645 == enumC1646 ? this.f7628 : 0;
        this.f7650.m3771(this.f7626, this.f7675);
        boolean z3 = enumC1645 == enumC1646 && this.f7626 != null && this.f7650.m3751();
        if (z3) {
            cameraSelector = CameraXUtils.selectorForId(this.f7626.cameraId);
        } else {
            cameraSelector = enumC1645 == RoundVideoSession.CameraFacing.FRONT ? CameraXUtils.getRoundVideoCameraSelector(this.f7689, true) : m9364();
        }
        long jElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos();
        try {
            try {
                if (!m9387(cameraSelector)) {
                    throw new IllegalStateException("Requested camera is not available: " + enumC1645);
                }
                m9421();
                CameraInfo cameraInfo = this.f7689.getCameraInfo(cameraSelector);
                int i2 = this.f7638 + 1;
                this.f7638 = i2;
                final C1285 c1285 = new C1285(i2, enumC1645, z, cameraInfo, false);
                c1285.f7710 = this.f7645;
                if (z3 && this.f7626.mainHasFlash) {
                    c1285.f7718 = true;
                }
                int iMin = i >= 3 ? Math.min(720, CameraXUtils.getRoundVideoQualityShortSide()) : CameraXUtils.getRoundVideoQualityShortSide();
                Range<Integer> range = i <= 1 ? this.f7683 : new Range<>(30, 30);
                this.f7650.setRoundVideoConfig(i > 1, range);
                if (i == 4) {
                    previewM9389 = new Preview.Builder().build();
                } else if (i > 1) {
                    Preview.Builder builder = new Preview.Builder();
                    int i3 = this.f7668;
                    Preview.Builder resolutionSelector = builder.setResolutionSelector(CameraXUtils.createRoundVideoResolutionSelector(iMin, i3, i3 << 1, 1.3333334f));
                    resolutionSelector.setTargetFrameRate(range);
                    previewM9389 = resolutionSelector.build();
                } else {
                    previewM9389 = m9389(z2 ? null : range, iMin, this.f7668 << 1);
                }
                previewM9389.setSurfaceProvider(this.f7644, new Preview.SurfaceProvider() { // from class: wrb
                    @Override // androidx.camera.core.Preview.SurfaceProvider
                    public final void onSurfaceRequested(SurfaceRequest surfaceRequest) {
                        RoundVideoCameraXController.this.m9426(surfaceRequest, c1285);
                    }
                });
                m9376();
                this.f7655.start();
                if (z2) {
                    j = jElapsedRealtimeNanos;
                    cameraM9360 = this.f7689.bindToLifecycle(this.f7655, this.f7677.getExtensionEnabledCameraSelector(cameraSelector, 1), previewM9389);
                } else {
                    j = jElapsedRealtimeNanos;
                    cameraM9360 = i <= 1 ? m9360(cameraSelector, previewM9389) : this.f7689.bindToLifecycle(this.f7655, cameraSelector, previewM9389);
                }
                cameraM9360.getCameraInfo().getCameraState().observeForever(this.f7688);
                m9404(cameraM9360, c1285);
                RoundVideoDiagnostics osbVar = this.f7690;
                StringBuilder sb = new StringBuilder("CameraX bound: facing=");
                sb.append(enumC1645);
                sb.append(", switch=");
                sb.append(z);
                sb.append(", vendorBokeh=");
                sb.append(z2);
                sb.append(", ultraWide=");
                sb.append(z3);
                sb.append(", lensSwitch=");
                sb.append(c1285.f7710);
                sb.append(", cameraId=");
                sb.append(c1285.f7714);
                sb.append(", fallbackLevel=");
                sb.append(i);
                sb.append(", fps=");
                sb.append(this.f7691.getValue());
                sb.append(", fpsRange=");
                sb.append(range);
                sb.append(", quality=");
                sb.append(iMin);
                sb.append("p, aspect=");
                sb.append(CherrygramCameraConfig.INSTANCE.getCameraAspectRatio());
                sb.append(", captureOptions=");
                sb.append(this.f7650.usesCaptureRequestOptions());
                sb.append(", maxZoom=");
                sb.append(c1285.f7717);
                sb.append(", baseZoom=");
                sb.append(c1285.f7716);
                sb.append(", torch=");
                sb.append(c1285.f7718);
                sb.append(", sensorOrientation=");
                sb.append(c1285.f7711);
                sb.append(", displayRotation=");
                sb.append(this.f7625);
                sb.append(", timestampSource=");
                sb.append(c1285.f7719 ? "REALTIME" : "UNKNOWN");
                sb.append(", elapsedMs=");
                sb.append(m9332(j));
                osbVar.log(sb.toString());
                m9390();
                return;
            } catch (Exception e) {
                bindFailure = e;
            }
        } catch (Exception e2) {
            bindFailure = e2;
        }
        if (z2) {
            this.f7647 = true;
            this.f7690.log("CameraX vendor bokeh bind rejected, binding without it: " + bindFailure);
            m9391(enumC1645, z);
            return;
        }
        if (z3) {
            this.f7690.log("CameraX ultra-wide bind rejected, using the main camera: " + bindFailure);
            this.f7626 = null;
            this.f7650.m3771((CameraXUtils.UltraWideInfo) null, this.f7675);
            this.f7645 = false;
            m9391(enumC1645, z);
            return;
        }
        if (this.f7706 == null && m9410("CameraX 60 fps bind rejected, falling back to 30 fps", bindFailure)) {
            this.f7664 |= enumC1645 == RoundVideoSession.CameraFacing.BACK;
            m9391(enumC1645, z);
            return;
        }
        RoundVideoSession.CameraFacing enumC1647 = RoundVideoSession.CameraFacing.BACK;
        if (enumC1645 == enumC1647) {
            if (m9429("bind failed: " + bindFailure)) {
                m9391(enumC1645, z);
                return;
            }
        }
        this.f7695 = false;
        if (enumC1645 == enumC1647) {
            m9408(bindFailure);
        } else {
            m9321(bindFailure);
        }
    }

    public final void m9392(final CameraState.StateError stateError) {
        IllegalStateException illegalStateException = new IllegalStateException("CameraX critical error: " + stateError.getCode(), stateError.getCause());
        C1285 c1285 = this.f7635;
        if (c1285 == null || c1285.f7712 != RoundVideoSession.CameraFacing.BACK || stateError.getCode() == 5 || stateError.getCode() == 7) {
            m9321(illegalStateException);
        } else {
            final int i = c1285.f7721;
            this.f7694.post(new Runnable() { // from class: nrb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9385(i, stateError);
                }
            });
        }
    }

    public final void m9393() {
        if (this.f7698 != null) {
            this.f7698.stop();
            this.f7698 = null;
        }
        Surface surface = this.f7657;
        this.f7657 = null;
        if (surface != null) {
            surface.release();
        }
        this.f7676 = false;
        this.f7697 = false;
        this.f7666 = false;
        RoundVideoCodecRecorder nsbVar = this.f7706;
        this.f7706 = null;
        if (nsbVar != null) {
            nsbVar.stop();
        }
    }

    public final void m9394(C1285 c1285, long j) {
        if (this.f7627 && this.f7635 == c1285) {
            this.f7690.log("CameraX switch first preview frame: path=DUAL_ACTIVE, totalElapsedMs=" + m9332(j));
            this.f7636.onCameraSwitchFirstFrame();
        }
    }

    public final void m9395(SurfaceRequest.Result result) {
        this.f7629 = false;
        m9371();
    }

    public final void m9396(SurfaceRequest.TransformationInfo transformationInfo) {
        this.f7690.log("CameraX encoder transform: rotation=" + transformationInfo.getRotationDegrees() + ", hasCameraTransform=" + transformationInfo.hasCameraTransform() + ", mirroring=" + transformationInfo.isMirroring() + ", crop=" + transformationInfo.getCropRect());
    }

    public final boolean m9397() {
        ExtensionsManager extensionsManager;
        if (this.f7696 && !this.f7647 && (extensionsManager = this.f7677) != null) {
            try {
                return extensionsManager.isExtensionAvailable(CameraXUtils.getRoundVideoCameraSelector(this.f7689, true), 1);
            } catch (Exception e) {
                this.f7690.log("CameraX vendor bokeh availability check failed: " + e);
            }
        }
        return false;
    }

    @Override // defpackage.RoundVideoCameraSource
    public boolean setTorchEnabled(boolean z) {
        C1285 c1285 = this.f7635;
        if (!this.f7627 || this.f7653 == null || c1285 == null) {
            return false;
        }
        this.f7690.log("CameraX torch requested: enabled=" + z + ", available=" + c1285.f7718 + ", facing=" + c1285.f7712);
        if (!c1285.f7718) {
            return true;
        }
        this.f7650.setTorchIntensity(z ? CherrygramCameraConfig.INSTANCE.getVideoMessagesRearFlashIntensity() : 0.0f);
        return true;
    }

    public final void m9399() {
        m9388();
        m9393();
        this.f7694.post(new Runnable() { // from class: xqb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9359();
            }
        });
    }

    public final void m9424(Exception exc) {
        if (this.f7627 && !this.f7660 && this.f7676) {
            this.f7690.log("CameraX dual-active fallback: reason=GL pipeline initialization failed, error=" + exc);
            this.f7700 = true;
            m9337(new Runnable() { // from class: fsb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9399();
                }
            });
        }
    }

    @Override // defpackage.RoundVideoCameraSource
    public void startSegment(RoundVideoMp4Writer ctbVar, long j, RoundVideoSession.CameraFacing enumC1645) {
        if (this.f7652) {
            return;
        }
        m9329();
        this.f7656 = ctbVar;
        this.f7643 = j;
        this.f7642 = enumC1645;
        this.f7627 = true;
        this.f7660 = false;
        this.f7634 = false;
        this.f7695 = false;
        this.f7676 = false;
        this.f7665 = false;
        this.f7697 = false;
        this.f7666 = false;
        this.f7670 = false;
        this.f7672 = null;
        this.f7645 = false;
        this.f7661 = false;
        this.f7669 = 0;
        this.f7628 = m9340();
        this.f7703 = SystemClock.elapsedRealtimeNanos();
        this.f7690.log("CameraX segment start: facing=" + enumC1645 + ", timelineOffsetUs=" + j + ", textureAvailable=" + this.f7637.isAvailable());
        this.f7637.setTransform(new Matrix());
        this.f7637.setSurfaceTextureListener(this.f7705);
        m9423();
    }

    public final void m9426(SurfaceRequest surfaceRequest, C1285 c1285) {
        if (!this.f7627 || this.f7660 || c1285.f7721 != this.f7638) {
            surfaceRequest.willNotProvideSurface();
            return;
        }
        this.f7690.log("CameraX encoder surface requested: size=" + surfaceRequest.getResolution() + ", expectedFps=" + surfaceRequest.getExpectedFrameRate() + ", segmentElapsedMs=" + m9332(this.f7703));
        surfaceRequest.setTransformationInfoListener(this.f7644, new SurfaceRequest.TransformationInfoListener() { // from class: bsb
            @Override // androidx.camera.core.SurfaceRequest.TransformationInfoListener
            public final void onTransformationInfoUpdate(SurfaceRequest.TransformationInfo transformationInfo) {
                RoundVideoCameraXController.this.m9396(transformationInfo);
            }
        });
        C1287 c1287 = this.f7659;
        if (c1287 != null) {
            c1287.f7725.willNotProvideSurface();
        }
        this.f7659 = new C1287(surfaceRequest, c1285);
        m9417();
    }

    public final void m9404(Camera camera, C1285 c1285) {
        this.f7653 = camera;
        this.f7635 = c1285;
        this.f7686 = -1.0f;
        this.f7650.attachExternalCamera(this.f7704, camera, c1285.f7712 == RoundVideoSession.CameraFacing.FRONT);
        if (c1285.f7710) {
            this.f7694.removeCallbacks(this.f7658);
        } else {
            m9436();
        }
    }

    public final void m9405() {
        this.f7690.log("CameraX switch first preview frame");
        this.f7636.onCameraSwitchFirstFrame();
    }

    public final void m9406(ListenableFuture listenableFuture) {
        try {
            this.f7677 = (ExtensionsManager) listenableFuture.get();
        } catch (Exception e) {
            this.f7690.log("CameraX extensions unavailable: " + e);
        }
        this.f7674 = true;
        m9362();
    }

    public final void m9407(C1285 c1285) {
        if (this.f7627 && this.f7635 == c1285) {
            this.f7650.notifyCameraReady();
        }
    }

    public final void m9408(Exception exc) {
        this.f7694.removeCallbacks(this.f7699);
        this.f7695 = false;
        CherrygramCameraConfig.INSTANCE.setRearCamFallbackLevel(0);
        if (!this.f7661) {
            m9321(exc);
        } else {
            this.f7690.error("CameraX rear camera unavailable", exc);
            this.f7636.onSegmentInterrupted(exc);
        }
    }

    public final void m9409() {
        C1285 c1285 = this.f7635;
        Camera camera = this.f7653;
        if (!this.f7627 || this.f7660 || c1285 == null || camera == null) {
            return;
        }
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        RoundVideoGlProcessor btbVar = this.f7698;
        int iM4257 = btbVar == null ? 0 : btbVar.getUsableFrameCount();
        boolean z = this.f7695;
        if (iM4257 == this.f7680 || z) {
            long j = jElapsedRealtime - this.f7692;
            boolean z2 = this.f7639;
            if (j >= (z2 ? 2000L : 2500L)) {
                if (c1285.f7712 == RoundVideoSession.CameraFacing.BACK) {
                    m9368(z2 ? "frames stalled" : "no frames after bind");
                    return;
                }
                this.f7692 = jElapsedRealtime;
            }
        } else {
            if (!this.f7639) {
                this.f7632 = jElapsedRealtime;
            }
            if (!this.f7648 && jElapsedRealtime - this.f7632 >= 1500 && c1285.f7712 == RoundVideoSession.CameraFacing.BACK && !this.f7676) {
                this.f7648 = true;
                if (this.f7664) {
                    CherrygramCameraConfig.INSTANCE.setCameraXFpsRange(0);
                }
                m9346(this.f7628);
            }
            this.f7680 = iM4257;
            this.f7639 = true;
            this.f7692 = jElapsedRealtime;
            this.f7669 = 0;
        }
        this.f7694.postDelayed(this.f7699, 250L);
    }

    public final boolean m9410(String str, Exception exc) {
        if (this.f7691 != RoundVideoSession.FrameRate.FPS_60 || this.f7667) {
            return false;
        }
        this.f7667 = true;
        this.f7691 = RoundVideoSession.FrameRate.FPS_30;
        this.f7683 = new Range(30, 30);
        this.f7690.log(str + ": " + exc);
        return true;
    }

    public final boolean m9411() {
        try {
            ProcessCameraProvider ur9Var = this.f7689;
            return Camera2CameraInfo.from(ur9Var.getCameraInfo(CameraXUtils.getRoundVideoCameraSelector(ur9Var, false))).getCameraId().equals(Camera2CameraInfo.from(this.f7689.getCameraInfo(CameraSelector.DEFAULT_BACK_CAMERA)).getCameraId());
        } catch (Exception e) {
            this.f7690.log("CameraX default camera check failed: " + e);
            return false;
        }
    }

    @Override // defpackage.RoundVideoCameraSource
    public boolean setZoom(float f) {
        this.f7662 = m9319(f, 0.0f, 1.0f);
        if (!this.f7627 || this.f7653 == null) {
            return false;
        }
        m9436();
        return true;
    }

    public final int m9414(Size size) {
        RoundVideoSession.CameraResolution r0;
        int iM9354 = m9354(size);
        int i = this.f7668;
        if (iM9354 >= (i << 1)) {
            r0 = RoundVideoSession.CameraResolution.MEDIUM;
        } else {
            r0 = iM9354 > i ? RoundVideoSession.CameraResolution.HIGH : RoundVideoSession.CameraResolution.LOW;
        }
        this.f7687 = r0;
        return iM9354;
    }

    public final void m9415(SurfaceRequest.Result result) {
        this.f7631 = false;
        m9417();
    }

    public final Observer<CameraState> m9416(final Camera camera) {
        return new Observer<CameraState>() { // from class: esb
            @Override // defpackage.Observer<CameraState>
            public final void onChanged(CameraState obj) {
                RoundVideoCameraXController.this.m9361(camera, (CameraState) obj);
            }
        };
    }

    public final void m9417() {
        C1287 c1287 = this.f7659;
        if (this.f7631 || c1287 == null) {
            return;
        }
        this.f7659 = null;
        if (!this.f7627 || this.f7660 || c1287.f7724.f7721 != this.f7638) {
            c1287.f7725.willNotProvideSurface();
            return;
        }
        Size resolution = c1287.f7725.getResolution();
        int iM9414 = m9414(resolution);
        try {
            if (this.f7698 == null) {
                m9370(resolution, iM9414, c1287.f7724.f7719);
            } else {
                this.f7698.updateInputConfiguration(resolution, iM9414, c1287.f7724.f7719);
                this.f7698.setDisplayRotation(this.f7625);
            }
            this.f7702 = resolution;
            this.f7631 = true;
            c1287.f7725.provideSurface(this.f7698.getCameraSurface(), this.f7644, new Consumer<SurfaceRequest.Result>() { // from class: srb
                @Override // defpackage.Consumer<SurfaceRequest.Result>
                public final void accept(SurfaceRequest.Result obj) {
                    RoundVideoCameraXController.this.m9415((SurfaceRequest.Result) obj);
                }
            });
            if (this.f7676) {
                this.f7697 = true;
                this.f7694.post(this::m9355);
                m9371();
            }
            this.f7698.onCameraSessionConfigured();
            if (!c1287.f7724.f7710) {
                this.f7636.onConfigured(m9378(c1287.f7724, resolution), c1287.f7724.f7715);
            }
            this.f7690.log("CameraX encoder input configured: size=" + resolution + ", crop=" + iM9414 + ", cameraMode=" + this.f7687 + ", displayRotation=" + this.f7625 + ", segmentElapsedMs=" + m9332(this.f7703));
            final C1285 c1285 = c1287.f7724;
            this.f7694.post(new Runnable() { // from class: dsb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9382(c1285);
                }
            });
        } catch (Exception e) {
            c1287.f7725.willNotProvideSurface();
            if (this.f7676 && this.f7698 == null) {
                this.f7694.post(new Runnable() { // from class: hrb
                    @Override // java.lang.Runnable
                    public final void run() {
                        RoundVideoCameraXController.this.m9424(e);
                    }
                });
            } else {
                m9321(e);
            }
        }
    }

    public final void m9403(SurfaceRequest surfaceRequest, final C1285 c1285) {
        if (!this.f7627 || this.f7660 || c1285.f7721 != this.f7638) {
            surfaceRequest.willNotProvideSurface();
            return;
        }
        this.f7690.log("CameraX dual surface requested: input=" + (c1285.f7713 ? 1 : 0) + ", facing=" + c1285.f7712 + ", size=" + surfaceRequest.getResolution() + ", expectedFps=" + surfaceRequest.getExpectedFrameRate() + ", segmentElapsedMs=" + m9332(this.f7703));
        surfaceRequest.setTransformationInfoListener(this.f7644, new SurfaceRequest.TransformationInfoListener() { // from class: wqb
            @Override // androidx.camera.core.SurfaceRequest.TransformationInfoListener
            public final void onTransformationInfoUpdate(SurfaceRequest.TransformationInfo transformationInfo) {
                RoundVideoCameraXController.this.m9386(c1285, transformationInfo);
            }
        });
        if (c1285.f7713) {
            C1287 c1287 = this.f7641;
            if (c1287 != null) {
                c1287.f7725.willNotProvideSurface();
            }
            this.f7641 = new C1287(surfaceRequest, c1285);
            m9371();
            return;
        }
        C1287 c1288 = this.f7659;
        if (c1288 != null) {
            c1288.f7725.willNotProvideSurface();
        }
        this.f7659 = new C1287(surfaceRequest, c1285);
        m9417();
    }

    public final int m9420() {
        Display display = this.f7637.getDisplay();
        if (display == null) {
            return 0;
        }
        return display.getRotation() * 90;
    }

    public final void m9421() {
        if (this.f7633) {
            return;
        }
        this.f7633 = true;
        this.f7683 = VideoMessagesHelper.getFpsRange();
        this.f7691 = VideoMessagesHelper.isCamera60Fps() ? RoundVideoSession.FrameRate.FPS_60 : RoundVideoSession.FrameRate.FPS_30;
        this.f7690.log("CameraX fps: " + this.f7683 + ", encoderFps=" + this.f7691.getValue());
    }

    public CherryZoomSliderView.ZoomController getZoomController() {
        return this.f7640;
    }

    public final void m9423() {
        if (this.f7689 != null) {
            m9362();
        } else {
            if (this.f7679) {
                return;
            }
            this.f7679 = true;
            final ListenableFuture listenableFutureM14849 = ProcessCameraProvider.getInstance(this.f7704);
            listenableFutureM14849.addListener(new Runnable() { // from class: erb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9358(listenableFutureM14849);
                }
            }, ContextCompat.getMainExecutor(this.f7704));
        }
    }

    public CameraXController getCameraXController() {
        return this.f7650;
    }

    public boolean focusToPoint(float f, float f2) {
        float width;
        int height;
        C1285 c1285 = this.f7635;
        Size size = this.f7702;
        if (!this.f7627 || this.f7653 == null || c1285 == null || size == null || this.f7637.getDisplay() == null || this.f7637.getWidth() == 0 || this.f7637.getHeight() == 0) {
            return false;
        }
        int rotation = ((c1285.f7711 - (this.f7637.getDisplay().getRotation() * 90)) + 360) % 360;
        if (rotation == 90 || rotation == 270) {
            width = size.getHeight();
            height = size.getWidth();
        } else {
            width = size.getWidth();
            height = size.getHeight();
        }
        float f3 = height;
        float fMin = Math.min(width, f3);
        float width2 = this.f7637.getWidth() * 0.5f;
        float height2 = this.f7637.getHeight() * 0.5f;
        this.f7650.setMeteringPointFactory(new DisplayOrientedMeteringPointFactory(this.f7637.getDisplay(), this.f7653.getCameraInfo(), this.f7637.getWidth(), this.f7637.getHeight()));
        this.f7650.focusToPoint(width2 + (((f - width2) * fMin) / width), height2 + (((f2 - height2) * fMin) / f3), true);
        return true;
    }

    @Override // defpackage.RoundVideoCameraSource
    public boolean stopSegment() {
        Handler handler = this.f7651;
        if (!this.f7627 || this.f7660 || handler == null) {
            return false;
        }
        this.f7660 = true;
        this.f7627 = false;
        this.f7690.log("CameraX segment stop requested");
        handler.post(new Runnable() { // from class: mrb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9290();
            }
        });
        return true;
    }

    public final boolean m9429(String str) {
        while (true) {
            int i = this.f7628;
            if (i >= 4) {
                return false;
            }
            int i2 = i + 1;
            this.f7628 = i2;
            if (i2 != 3 || CameraXUtils.getRoundVideoQualityShortSide() > 720) {
                if (this.f7628 == 1) {
                    if (!m9411()) {
                        if (this.f7706 == null) {
                            this.f7633 = false;
                            this.f7667 = false;
                            this.f7664 = false;
                        }
                    }
                }
                m9383();
                String str2 = "CameraX rear camera fallback: level=" + this.f7628 + ", reason=" + str + ", " + m9291() + ", output=" + this.f7668 + ", device=" + Build.MANUFACTURER + " " + Build.MODEL;
                this.f7690.log(str2);
                FirebaseCrashlyticsHelper.INSTANCE.logAsNonFatal(new IllegalStateException(str2));
                return true;
            }
        }
    }

    public final void m9430() {
        m9388();
        m9393();
        this.f7660 = false;
        this.f7690.log("CameraX segment stopped");
        this.f7636.onRecordingStopped();
    }

    public final CameraXController m9431() {
        return new CameraXController(this.f7655, new SurfaceOrientedMeteringPointFactory(Math.max(1, this.f7637.getWidth()), Math.max(1, this.f7637.getHeight())), new Preview.SurfaceProvider() { // from class: qrb
            @Override // androidx.camera.core.Preview.SurfaceProvider
            public final void onSurfaceRequested(SurfaceRequest surfaceRequest) {
                surfaceRequest.willNotProvideSurface();
            }
        });
    }

    public final void m9419(final long j, final Runnable runnable) {
        Handler handler = this.f7651;
        boolean z = this.f7631 || this.f7629;
        boolean z2 = SystemClock.elapsedRealtime() - j >= 1500;
        if (z && !z2 && !this.f7652 && handler != null) {
            handler.postDelayed(new Runnable() { // from class: xrb
                @Override // java.lang.Runnable
                public final void run() {
                    RoundVideoCameraXController.this.m9419(j, runnable);
                }
            }, 10L);
            return;
        }
        if (z) {
            this.f7690.log("CameraX surfaces still attached after stop: encoder=" + this.f7631 + ", secondary=" + this.f7629 + ", timedOut=" + z2);
        }
        runnable.run();
    }

    public final void m9433(CameraState cameraState) {
        CameraState.StateError error = cameraState.getError();
        if (error == null || !this.f7627 || this.f7660 || error.getType() != CameraState.ErrorType.CRITICAL) {
            return;
        }
        m9392(error);
    }

    public final boolean m9434(RoundVideoSession.CameraFacing enumC1645) {
        this.f7625 = m9420();
        RoundVideoSession.CameraFacing enumC1646 = RoundVideoSession.CameraFacing.FRONT;
        boolean z = enumC1645 == enumC1646;
        if (z) {
            enumC1646 = RoundVideoSession.CameraFacing.BACK;
        }
        CameraSelector cameraSelector = CameraXUtils.getRoundVideoCameraSelector(this.f7689, z);
        CameraSelector cameraSelector2 = CameraXUtils.getRoundVideoCameraSelector(this.f7689, !z);
        long jElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos();
        try {
            m9421();
            CameraInfo cameraInfo = this.f7689.getCameraInfo(cameraSelector);
            CameraInfo cameraInfo2 = this.f7689.getCameraInfo(cameraSelector2);
            int i = this.f7638 + 1;
            this.f7638 = i;
            final C1285 c1285 = new C1285(i, enumC1645, false, cameraInfo, false);
            {
                {
                    final C1285 c1286 = new C1285(i, enumC1646, false, cameraInfo2, true);
                    int i2 = CameraXUtils.getRoundVideoQualityShortSide();
                    int i3 = this.f7668 << 1;
                    Preview previewM9389 = m9389(this.f7683, i2, i3);
                    Preview previewM93810 = m9389(this.f7683, i2, i3);
                    this.f7650.setRoundVideoConfig(false, this.f7683);
                    previewM9389.setSurfaceProvider(this.f7644, new Preview.SurfaceProvider() { // from class: yrb
                        @Override // androidx.camera.core.Preview.SurfaceProvider
                        public final void onSurfaceRequested(SurfaceRequest surfaceRequest) {
                            RoundVideoCameraXController.this.m9403(surfaceRequest, c1285);
                        }
                    });
                    previewM93810.setSurfaceProvider(this.f7644, new Preview.SurfaceProvider() { // from class: zrb
                        @Override // androidx.camera.core.Preview.SurfaceProvider
                        public final void onSurfaceRequested(SurfaceRequest surfaceRequest) {
                            RoundVideoCameraXController.this.m9403(surfaceRequest, c1286);
                        }
                    });
                    m9376();
                    this.f7655.start();
                    this.f7676 = true;
                    Camera camera = null;
                    Camera camera2 = null;
                    for (Camera camera3 : this.f7689.bindToLifecycle(Arrays.asList(new ConcurrentCamera.SingleCameraConfig(cameraSelector, new UseCaseGroup.Builder().addUseCase(previewM9389).build(), this.f7655), new ConcurrentCamera.SingleCameraConfig(cameraSelector2, new UseCaseGroup.Builder().addUseCase(previewM93810).build(), this.f7655))).getCameras()) {
                        Integer num = (Integer) Camera2CameraInfo.from(camera3.getCameraInfo()).getCameraCharacteristic(CameraCharacteristics.LENS_FACING);
                        if (num == null || num.intValue() != 0) {
                            camera2 = camera3;
                        } else {
                            camera = camera3;
                        }
                    }
                    if (camera == null || camera2 == null) {
                        throw new UnsupportedOperationException("Could not resolve front/back cameras of the ConcurrentCamera");
                    }
                    Camera camera4 = z ? camera : camera2;
                    this.f7649 = camera4;
                    if (z) {
                        camera = camera2;
                    }
                    this.f7663 = camera;
                    this.f7693 = c1285;
                    this.f7678 = c1286;
                    this.f7681 = m9416(camera4);
                    this.f7646 = m9416(this.f7663);
                    this.f7649.getCameraInfo().getCameraState().observeForever(this.f7681);
                    this.f7663.getCameraInfo().getCameraState().observeForever(this.f7646);
                    this.f7670 = false;
                    this.f7665 = false;
                    this.f7650.m3771((CameraXUtils.UltraWideInfo) null, this.f7675);
                    m9404(this.f7649, c1285);
                    try {
                        if (this.f7650.usesCaptureRequestOptions()) {
                            this.f7650.applyCaptureRequestOptions(this.f7663, !z, 0);
                        }
                        this.f7663.getCameraControl().setZoomRatio(c1286.f7716);
                    } catch (Exception e) {
                        this.f7690.error("CameraX standby camera setup failed", e);
                    }
                    this.f7690.log("CameraX bound DUAL_ACTIVE: active=" + enumC1645 + ", activeId=" + c1285.f7714 + ", standbyId=" + c1286.f7714 + ", fps=" + this.f7691.getValue() + ", fpsRange=" + this.f7683 + ", quality=" + i2 + "p, captureOptions=" + this.f7650.usesCaptureRequestOptions() + ", maxZoom=" + c1285.f7717 + ", baseZoom=" + c1285.f7716 + ", torch=" + c1285.f7718 + ", displayRotation=" + this.f7625 + ", elapsedMs=" + m9332(jElapsedRealtimeNanos));
                    m9390();
                    return true;
                }
            }
        } catch (Exception error) {
            m9376();
            if (m9410("CameraX dual-active 60 fps bind rejected, retrying at 30 fps", error)) return m9434(enumC1645);
            this.f7700 = true;
            this.f7676 = false;
            this.f7690.log("CameraX dual-active fallback: reason=bind rejected, error=" + error);
            return false;
        }
    }

    @Override // defpackage.RoundVideoCameraSource
    public void release() {
        this.f7627 = false;
        this.f7652 = true;
        this.f7637.setSurfaceTextureListener(null);
        m9376();
        this.f7655.destroy();
        final Handler handler = this.f7651;
        final HandlerThread handlerThread = this.f7630;
        this.f7651 = null;
        this.f7630 = null;
        if (handler == null || handlerThread == null) {
            return;
        }
        handler.post(new Runnable() { // from class: lrb
            @Override // java.lang.Runnable
            public final void run() {
                RoundVideoCameraXController.this.m9379(handler, handlerThread);
            }
        });
    }

    public final void m9436() {
        this.f7694.removeCallbacks(this.f7658);
        m9369();
    }

    public class TextureViewSurfaceTextureListenerC1283 implements TextureView.SurfaceTextureListener {
        public TextureViewSurfaceTextureListenerC1283() {
        }

        @Override // android.view.TextureView.SurfaceTextureListener
        public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int i, int i2) {
            RoundVideoCameraXController.this.f7690.log("CameraX preview surface available: view=" + i + "x" + i2);
            RoundVideoCameraXController.this.m9362();
        }

        @Override // android.view.TextureView.SurfaceTextureListener
        public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
            RoundVideoCameraXController.this.f7690.log("CameraX preview surface destroyed: active=" + RoundVideoCameraXController.this.f7627);
            if (!RoundVideoCameraXController.this.f7627) {
                return true;
            }
            RoundVideoCameraXController.this.m9321(new IllegalStateException("Preview SurfaceTexture was destroyed"));
            return true;
        }

        @Override // android.view.TextureView.SurfaceTextureListener
        public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
        }

        @Override // android.view.TextureView.SurfaceTextureListener
        public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int i, int i2) {
        }
    }
}
