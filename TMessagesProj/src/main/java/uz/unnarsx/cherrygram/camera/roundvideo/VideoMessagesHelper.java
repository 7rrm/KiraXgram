/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * Copyright 2022-2026. KiraXgram reconstruction/adaptation from the 11.7.0 APK.
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.camera.roundvideo;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.util.Range;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.InstantCameraViewBase;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.SliderView;
import uz.unnarsx.cherrygram.camera.CameraXController;
import uz.unnarsx.cherrygram.chats.ui.WindowBlurHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;

/** APK n8h; layout constants independently verified at inlined v53 callsites. */
public final class VideoMessagesHelper {
    public static final float CIRCLE_MIN_TOP_MARGIN_DP = 8f;
    public static final float ZOOM_SLIDER_MIN_GAP_DP = 8f;
    public static final float CIRCLE_MIN_FIT_SCALE = 0.6f;
    public CameraXController cameraXController;
    public static boolean isCamera60Fps() { return CherrygramCameraConfig.INSTANCE.getCameraXFpsRange() == 1; }
    public static Range<Integer> getFpsRange() { return isCamera60Fps() ? new Range<>(60,60) : new Range<>(30,30); }
    public void checkFlash(InstantCameraViewBase view) {
        view.getFlashViews().setWarmth(CherrygramCameraConfig.INSTANCE.getVideoMessagesFlashWarmthIntensity());
    }
    public void applyFlashState(InstantCameraViewBase view) { view.applyFlashState(); }
    public void prepareCameraSwitch(InstantCameraViewBase view) {
        if (view.zoomControlView != null) { view.zoomControlView.collapse(); view.zoomControlView.prepareForCameraChange(); }
        applyFlashState(view);
        if (view.evControlView != null) view.evControlView.setValue(0.5f);
    }
    private void hideExposure(InstantCameraViewBase view) {
        showExposureControls(view,false);
        view.evControlHideRunnable=null;
        view.evControlView.setVisibility(View.INVISIBLE);
    }
    public void showExposureControls(InstantCameraViewBase view, boolean show) {
        if(view.evControlView==null)return;
        if(view.evControlView.getTag()!=null && show) {
            if(view.evControlHideRunnable!=null)AndroidUtilities.cancelRunOnUIThread(view.evControlHideRunnable);
            view.evControlHideRunnable=()->hideExposure(view);
            AndroidUtilities.runOnUIThread(view.evControlHideRunnable,3000L);
            return;
        }
        if(view.evControlView.getTag()==null && !show)return;
        if(view.evControlAnimation!=null)view.evControlAnimation.cancel();
        view.evControlView.setTag(show?1:null);
        view.evControlAnimation=new AnimatorSet();
        view.evControlAnimation.setDuration(500L);
        view.evControlAnimation.playTogether(ObjectAnimator.ofFloat(view.evControlView,View.ALPHA,show?1f:0f));
        view.evControlAnimation.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator animator){view.evControlAnimation=null;}
        });
        view.evControlAnimation.start();
        if(show){view.evControlHideRunnable=()->hideExposure(view);AndroidUtilities.runOnUIThread(view.evControlHideRunnable,3000L);}
    }
    private void setScreenBrightness(InstantCameraViewBase view,float brightness) {
        AndroidUtilities.runOnUIThread(()->{
            Activity activity=view.getParentActivity();
            if(activity==null)activity=LaunchActivity.instance;
            if(activity==null || activity.isFinishing())return;
            Window window=activity.getWindow();if(window==null)return;
            WindowManager.LayoutParams params=new WindowManager.LayoutParams();
            params.copyFrom(window.getAttributes());params.screenBrightness=brightness;window.setAttributes(params);
        });
    }
    public boolean createFlashConfigurator(InstantCameraViewBase view) {
        boolean front=view.isFrontFaceCamera(),rear=view.isRearFlashConfigurable();
        if(!front && !rear)return false;
        if(!view.isFlashOn()){view.setFlashOn(true);applyFlashState(view);}
        checkFlash(view);
        WindowBlurHelper.setWindowBlurProgress(view.getParentActivity(),1f,2f,rear?0.25f:0.15f);
        CherrygramCameraConfig config=CherrygramCameraConfig.INSTANCE;
        ItemOptions options=ItemOptions.makeOptions(view.getButtonsContainer(),view.getCameraResourcesProvider(),view.getFlashButton(),false,false,false,true);
        options.addViewIf(front,new SliderView(view.getContext(),SliderView.TYPE_WARMTH_CG)
            .setValue(config.getVideoMessagesFlashWarmthIntensity()).setOnValueChange(value->{
                view.getFlashViews().setWarmth(value);config.setVideoMessagesFlashWarmthIntensity(value);
            })).addSpaceGapCGIf(front,50)
            .addViewIf(front || rear,new SliderView(view.getContext(),SliderView.TYPE_BRIGHTNESS_CG)
                .setMinMax(rear?0.1f:0.5f,1f).setValue(front?config.getVideoMessagesFlashIntensity():config.getVideoMessagesRearFlashIntensity())
                .setOnValueChange(value->{
                    if(front){setScreenBrightness(view,value);config.setVideoMessagesFlashIntensity(value);}
                    else {
                        if(cameraXController!=null)cameraXController.setTorchIntensity(value);
                        config.setVideoMessagesRearFlashIntensity(value);
                    }
                }))
            .setOnDismiss(()->WindowBlurHelper.setWindowBlurProgress(view.getParentActivity(),0f))
            .setDimAlpha(0).setGravity(Gravity.RIGHT).translate(AndroidUtilities.dp(46),-AndroidUtilities.dp(rear?130:170))
            .setBackgroundColor(-1155851493).show();
        return true;
    }
}
