/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * KiraXgram APK reconstruction. GPL-3.0-or-later; see ADDITIONAL_TERMS.md.
 * Controller bindings documented in docs/recovery/dual-camera.md.
 */
package uz.unnarsx.cherrygram.camera;
import androidx.core.content.ContextCompat;
import androidx.camera.lifecycle.ProcessCameraProvider;
import org.telegram.messenger.camera.CameraSessionWrapper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.util.Range;
import android.util.Size;
import android.view.Surface;
import android.view.WindowManager;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ConcurrentCamera;
import androidx.camera.core.ExposureState;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.Preview;
import androidx.camera.core.SurfaceOrientedMeteringPointFactory;
import androidx.camera.core.SurfaceRequest;
import androidx.camera.core.UseCase;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.AndroidUtilities;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;

public class CameraXDualSource {

    public static Boolean f4108;

    public final Runnable f4109;

    public boolean f4110;

    public final Executor f4111;

    public Runnable f4112;

    public Runnable f4113;

    public final CameraXController.CameraLifecycle f4114;

    public final ArrayList f4115;

    public final CameraXController f4116;

    public boolean f4117;

    public boolean f4118;

    public ProcessCameraProvider f4119;

    public final Context f4120;

    public interface SessionCallback {
        void onOpened(Session c0635);
    }

    public CameraXDualSource(Context context, boolean z) {
        CameraXController.CameraLifecycle r0 = new CameraXController.CameraLifecycle();
        this.f4114 = r0;
        this.f4115 = new ArrayList();
        this.f4109 = new Runnable() { // from class: ཞ
            @Override // java.lang.Runnable
            public final void run() {
                CameraXDualSource.this.rebind();
            }
        };
        this.f4120 = context;
        this.f4117 = z;
        Executor executor = ContextCompat.getMainExecutor(context);
        this.f4111 = executor;
        this.f4116 = new CameraXController(r0, new SurfaceOrientedMeteringPointFactory(1.0f, 1.0f), null);
        final ListenableFuture listenableFuture = ProcessCameraProvider.getInstance(context);
        listenableFuture.addListener(new Runnable() { // from class: ᣐ
            @Override // java.lang.Runnable
            public final void run() {
                CameraXDualSource.this.onProviderReady(listenableFuture);
            }
        }, executor);
    }

    public static org.telegram.messenger.camera.Size estimateDisplaySize() {
        return CherrygramCameraConfig.INSTANCE.getCameraAspectRatio() == 0 ? estimateDisplaySize(1920, 1080) : estimateDisplaySize(1440, 1080);
    }

    public static org.telegram.messenger.camera.Size estimateDisplaySize(int i, int i2) {
        float f;
        int iM4815 = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio();
        if (iM4815 == 2) {
            f = 1.0f;
        } else {
            f = iM4815 == 0 ? 1.7777778f : 1.3333334f;
        }
        int iMax = Math.max(i, i2);
        int iMin = Math.min(i, i2);
        float f2 = iMax;
        float f3 = iMin;
        if (f2 / f3 > f) {
            iMax = Math.round(f3 * f);
        } else {
            iMin = Math.round(f2 / f);
        }
        return new org.telegram.messenger.camera.Size(iMax & (-16), iMin & (-16));
    }

    public static boolean isDualSupported(Context context) {
        Boolean boolValueOf = f4108;
        if (boolValueOf == null) {
            boolean z = false;
            if (Build.VERSION.SDK_INT >= 30) {
                try {
                    CameraManager cameraManager = (CameraManager) context.getSystemService(DeeplinkHelper.DeepLinksRepo.CG_Camera);
                    Iterator<Set<String>> it = cameraManager.getConcurrentCameraIds().iterator();
                    while (it.hasNext()) {
                        Iterator<String> it2 = it.next().iterator();
                        boolean z2 = false;
                        boolean z3 = false;
                        while (it2.hasNext()) {
                            Integer num = (Integer) cameraManager.getCameraCharacteristics(it2.next()).get(CameraCharacteristics.LENS_FACING);
                            if (num != null) {
                                if (num.intValue() == 0) {
                                    z2 = true;
                                } else if (num.intValue() == 1) {
                                    z3 = true;
                                }
                            }
                        }
                        if (z2 && z3) {
                            z = true;
                            break;
                        }
                    }
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
            boolValueOf = Boolean.valueOf(z);
            f4108 = boolValueOf;
        }
        return boolValueOf.booleanValue();
    }

    public Session open(boolean z, SurfaceTexture surfaceTexture, SessionCallback interfaceC0634) {
        if (this.f4118) {
            return null;
        }
        Session c0635M4422 = findSession(z);
        if (c0635M4422 != null) {
            c0635M4422.f4128 = true;
            this.f4115.remove(c0635M4422);
        }
        Session c0635 = new Session(this, z, surfaceTexture, interfaceC0634);
        this.f4115.add(c0635);
        scheduleRebind();
        return c0635;
    }

    public final void onZoomReady(Session c0635, Camera camera) {
        if (c0635.f4129 == camera && c0635.f4124 == this.f4117) {
            this.f4116.notifyCameraReady();
        }
    }

    public void setOnError(Runnable runnable) {
        this.f4112 = runnable;
    }

    public final Session findSession(boolean z) {
        ArrayList arrayList = this.f4115;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            Session c0635 = (Session) obj;
            if (c0635.f4124 == z) {
                return c0635;
            }
        }
        return null;
    }

    public final void onProviderReady(ListenableFuture listenableFuture) {
        try {
            this.f4119 = (ProcessCameraProvider) listenableFuture.get();
            if (this.f4115.isEmpty()) {
                return;
            }
            scheduleRebind();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public final Preview createPreview(final Session c0635) {
        int i = CherrygramCameraConfig.INSTANCE.getCameraAspectRatio() == 0 ? 1 : 0;
        Preview previewBuild = new Preview.Builder().setResolutionSelector(new ResolutionSelector.Builder().setAspectRatioStrategy(new AspectRatioStrategy(i, 1)).setResolutionStrategy(new ResolutionStrategy(i != 0 ? new Size(1920, 1080) : new Size(1440, 1080), 3)).build()).build();
        previewBuild.setSurfaceProvider(this.f4111, new Preview.SurfaceProvider() { // from class: ᬕ
            public final void onSurfaceRequested(SurfaceRequest surfaceRequest) {
                CameraXDualSource.this.onSurfaceRequested(c0635, surfaceRequest);
            }
        });
        return previewBuild;
    }

    public final CameraInfo[] findConcurrentPair() {
        Iterator it = this.f4119.getAvailableConcurrentCameraInfos().iterator();
        while (true) {
            CameraInfo cameraInfo = null;
            if (!it.hasNext()) {
                return null;
            }
            CameraInfo cameraInfo2 = null;
            for (CameraInfo cameraInfo3 : (List<CameraInfo>) it.next()) {
                if (cameraInfo3.getLensFacing() == 0) {
                    if (cameraInfo == null) {
                        cameraInfo = cameraInfo3;
                    }
                } else if (cameraInfo3.getLensFacing() == 1 && cameraInfo2 == null) {
                    cameraInfo2 = cameraInfo3;
                }
            }
            if (cameraInfo != null && cameraInfo2 != null) {
                return new CameraInfo[]{cameraInfo, cameraInfo2};
            }
        }
    }

    public void setMainFront(boolean z) {
        if (this.f4117 != z) {
            this.f4117 = z;
            Runnable runnable = this.f4113;
            if (runnable != null) {
                runnable.run();
            }
            Session c0635M4422 = findSession(z);
            if (c0635M4422 == null || c0635M4422.f4129 == null) {
                return;
            }
            this.f4116.attachExternalCamera(this.f4120, c0635M4422.f4129, z);
            this.f4116.notifyCameraReady();
        }
    }

    public final void closeSession(Session c0635) {
        c0635.f4128 = true;
        if (!this.f4115.remove(c0635) || this.f4118) {
            return;
        }
        if (this.f4115.isEmpty()) {
            unbind();
        } else {
            scheduleRebind();
        }
    }

    public void release() {
        if (this.f4118) {
            return;
        }
        this.f4118 = true;
        AndroidUtilities.cancelRunOnUIThread(this.f4109);
        ArrayList arrayList = this.f4115;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ((Session) obj).f4128 = true;
        }
        this.f4115.clear();
        unbind();
        this.f4114.destroy();
    }

    public final void onSurfaceRequested(Session c0635, SurfaceRequest surfaceRequest) {
        if (this.f4118 || c0635.f4128) {
            surfaceRequest.willNotProvideSurface();
            return;
        }
        Size resolution = surfaceRequest.getResolution();
        try {
            c0635.f4126.setDefaultBufferSize(resolution.getWidth(), resolution.getHeight());
            final Surface surface = new Surface(c0635.f4126);
            surfaceRequest.provideSurface(surface, this.f4111, new androidx.core.util.Consumer<SurfaceRequest.Result>() { // from class: 㯰
                public final void accept(SurfaceRequest.Result obj) {
                    surface.release();
                }
            });
            c0635.f4127 = resolution;
            c0635.f4121 = true;
            c0635.f4125.onOpened(c0635);
        } catch (Exception e) {
            FileLog.e(e);
            surfaceRequest.willNotProvideSurface();
        }
    }

    public final void unbind() {
        this.f4116.detachExternalCamera();
        ProcessCameraProvider ProcessCameraProviderVar = this.f4119;
        if (ProcessCameraProviderVar != null) {
            try {
                ProcessCameraProviderVar.unbindAll();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }

    public float getMainExposureValue() {
        Session c0635M4422 = findSession(this.f4117);
        if (c0635M4422 != null && c0635M4422.f4129 != null) {
            ExposureState exposureState = c0635M4422.f4129.getCameraInfo().getExposureState();
            Range exposureCompensationRange = exposureState.getExposureCompensationRange();
            if (exposureState.isExposureCompensationSupported() && ((Integer) exposureCompensationRange.getUpper()).intValue() > ((Integer) exposureCompensationRange.getLower()).intValue()) {
                return (exposureState.getExposureCompensationIndex() - ((Integer) exposureCompensationRange.getLower()).intValue()) / (((Integer) exposureCompensationRange.getUpper()).intValue() - ((Integer) exposureCompensationRange.getLower()).intValue());
            }
        }
        return 0.5f;
    }

    public void setOnMainCameraChanged(Runnable runnable) {
        this.f4113 = runnable;
    }

    public CameraXController getController() {
        return this.f4116;
    }

    public final void rebind() {
        int i = 0;
        this.f4110 = false;
        if (this.f4118 || this.f4119 == null || this.f4115.isEmpty()) {
            return;
        }
        try {
            unbind();
            ArrayList arrayList = this.f4115;
            int size = arrayList.size();
            int i2 = 0;
            while (i2 < size) {
                Object obj = arrayList.get(i2);
                i2++;
                ((Session) obj).f4129 = null;
            }
            this.f4114.start();
            if (this.f4115.size() > 1) {
                CameraInfo[] cameraInfoArrM4425 = findConcurrentPair();
                if (cameraInfoArrM4425 == null) {
                    throw new UnsupportedOperationException("No concurrent front + back camera pair");
                }
                ArrayList arrayList2 = new ArrayList();
                ArrayList arrayList3 = this.f4115;
                int size2 = arrayList3.size();
                int i3 = 0;
                while (i3 < size2) {
                    Object obj2 = arrayList3.get(i3);
                    i3++;
                    Session c0635 = (Session) obj2;
                    arrayList2.add(new ConcurrentCamera.SingleCameraConfig(cameraInfoArrM4425[!c0635.f4124 ? 1 : 0].getCameraSelector(), new UseCaseGroup.Builder().addUseCase(createPreview(c0635)).build(), this.f4114));
                }
                for (Camera camera : this.f4119.bindToLifecycle(arrayList2).getCameras()) {
                    Session c0635M4422 = findSession(camera.getCameraInfo().getLensFacing() == 0);
                    if (c0635M4422 != null) {
                        c0635M4422.f4129 = camera;
                    }
                }
            } else {
                Session c0636 = (Session) this.f4115.get(0);
                c0636.f4129 = this.f4119.bindToLifecycle(this.f4114, c0636.f4124 ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA, new UseCase[]{createPreview(c0636)});
            }
            ArrayList arrayList4 = this.f4115;
            int size3 = arrayList4.size();
            while (i < size3) {
                Object obj3 = arrayList4.get(i);
                i++;
                configureCamera((Session) obj3);
            }
        } catch (Exception e) {
            FileLog.e(e);
            unbind();
            Runnable runnable = this.f4112;
            if (runnable != null) {
                runnable.run();
            }
        }
    }

    public final void scheduleRebind() {
        if (this.f4110) {
            return;
        }
        this.f4110 = true;
        AndroidUtilities.runOnUIThread(this.f4109, 50L);
    }

    public final void configureCamera(final Session c0635) {
        final Camera camera = c0635.f4129;
        if (camera != null) {
            try {
                Integer num = (Integer) Camera2CameraInfo.from(camera.getCameraInfo()).getCameraCharacteristic(CameraCharacteristics.SENSOR_ORIENTATION);
                if (num != null) {
                    c0635.f4123 = num.intValue();
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
            boolean z = c0635.f4124 == this.f4117;
            if (!z && this.f4116.usesCaptureRequestOptions()) {
                try {
                    this.f4116.applyCaptureRequestOptions(camera, c0635.f4124, 0);
                } catch (Exception e2) {
                    FileLog.e(e2);
                }
            }
            ListenableFuture zoomRatio = camera.getCameraControl().setZoomRatio(CameraXController.getInitialZoomRatio(camera.getCameraInfo(), c0635.f4124));
            if (z) {
                this.f4116.attachExternalCamera(this.f4120, camera, c0635.f4124);
                zoomRatio.addListener(new Runnable() { // from class: ᴕ
                    @Override // java.lang.Runnable
                    public final void run() {
                        CameraXDualSource.this.onZoomReady(c0635, camera);
                    }
                }, this.f4111);
            }
        }
    }

    public static class Session extends CameraSessionWrapper {

        public volatile boolean f4121;

        public final CameraXDualSource f4122;

        public int f4123;

        public final boolean f4124;

        public final SessionCallback f4125;

        public final SurfaceTexture f4126;

        public volatile Size f4127;

        public boolean f4128;

        public Camera f4129;

        public Session(CameraXDualSource c0633, boolean z, SurfaceTexture surfaceTexture, SessionCallback interfaceC0634) {
            this.f4122 = c0633;
            this.f4124 = z;
            this.f4126 = surfaceTexture;
            this.f4125 = interfaceC0634;
            this.f4123 = z ? 270 : 90;
        }

        public boolean equals(Object obj) {
            return obj == this;
        }

        public int hashCode() {
            return System.identityHashCode(this);
        }

        public int getWorldAngle() {
            return 0;
        }

        public void focusToRect(Rect rect, Rect rect2) {
            if (this.f4129 == null) {
                return;
            }
            this.f4129.getCameraControl().startFocusAndMetering(new FocusMeteringAction.Builder(new SurfaceOrientedMeteringPointFactory(1.0f, 1.0f).createPoint(Math.max(0.0f, Math.min(1.0f, (rect.centerX() + 1000) / 2000.0f)), Math.max(0.0f, Math.min(1.0f, (rect.centerY() + 1000) / 2000.0f))), 7).build());
        }

        public boolean isSameTakePictureOrientation() {
            return true;
        }

        public boolean isInitiated() {
            return this.f4121 && !this.f4128;
        }

        public Size getResolution() {
            return this.f4127;
        }

        public int getCameraId() {
            return this.f4124 ? 1 : 0;
        }

        public int getCurrentOrientation() {
            int i = 0;
            try {
                int rotation = ((WindowManager) this.f4122.f4120.getSystemService("window")).getDefaultDisplay().getRotation();
                if (rotation == 1) {
                    i = 90;
                } else if (rotation == 2) {
                    i = 180;
                } else if (rotation == 3) {
                    i = 270;
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
            boolean z = this.f4124;
            int i2 = this.f4123;
            return z ? (360 - ((i2 + i) % 360)) % 360 : ((i2 - i) + 360) % 360;
        }

        public void setZoom(float f) {
            Camera camera = this.f4129;
            if (camera != null) {
                camera.getCameraControl().setLinearZoom(f);
            }
        }

        public String getCurrentFlashMode() {
            return "off";
        }

        public boolean hasFlashModes() {
            return false;
        }

        public String getNextFlashMode() {
            return "off";
        }

        public org.telegram.messenger.camera.Size getDisplaySize() {
            Size size = this.f4127;
            return size == null ? CameraXDualSource.estimateDisplaySize() : CameraXDualSource.estimateDisplaySize(size.getWidth(), size.getHeight());
        }

        public void destroy(boolean z, Runnable runnable, Runnable runnable2) {
            if (runnable != null) {
                runnable.run();
            }
            this.f4122.closeSession(this);
            if (runnable2 != null) {
                AndroidUtilities.runOnUIThread(runnable2);
            }
        }

        public void stopVideoRecording() {
        }

        public void updateRotation() {
        }

        public Object getObject() {
            return this;
        }

        public void setOptimizeForBarcode(boolean z) {
        }

        public void setCurrentFlashMode(String str) {
        }

        public void setFlipFront(boolean z) {
        }
    }
}
