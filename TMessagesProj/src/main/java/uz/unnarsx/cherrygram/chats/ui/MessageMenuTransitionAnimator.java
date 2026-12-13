/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of jw5 opening/closing frame timing. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.LinearInterpolator;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongUnaryOperator;
import java.util.function.Supplier;
import org.telegram.messenger.AndroidUtilities;

/** Main-menu spring animator. Host controls visibility, keyboard, layers and final cleanup. */
final class MessageMenuTransitionAnimator {
    private final View preview;
    private final MessageMenuTransitionFrame frame;
    private final LongUnaryOperator duration;
    private final Consumer<Boolean> showSource;
    private final int[] location = new int[2];
    private ValueAnimator animator;

    MessageMenuTransitionAnimator(View preview, MessageMenuTransitionFrame frame,
            LongUnaryOperator duration, Consumer<Boolean> showSource) {
        this.preview=preview;
        this.frame=frame;
        this.duration=duration;
        this.showSource=showSource;
    }

    void cancel() {
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
            animator=null;
        }
    }

    boolean isRunning() { return animator != null; }

    void open(View source, int[] sourceLocation, boolean heldPress, Runnable beforeStart, Runnable ended) {
        cancel();
        MessageMenuTransitionMath.Result geometry=MessageMenuTransitionGeometry.compute(source,preview,sourceLocation,heldPress);
        frame.setGeometry(geometry);
        beforeStart.run();
        frame.apply(geometry.dx,geometry.dy,0,0,0,0,0);
        long millis=MessageMenuSpring.duration(.42f,.82f)+35L;
        float seconds=millis/1000.0f;
        ValueAnimator next=ValueAnimator.ofFloat(0,1);
        animator=next;
        next.setInterpolator(new LinearInterpolator());
        next.setDuration(duration.applyAsLong(millis));
        next.addUpdateListener(value -> {
            float time=value.getAnimatedFraction()*seconds;
            float position=MessageMenuSpring.value(time,.42f,.82f);
            float copy=clamp(time/.06f);
            if (copy>=1.0f) showSource.accept(false);
            frame.apply(geometry.dx*(1-position),geometry.dy*(1-position),position,copy,
                    MessageMenuSpring.value(time-.015f,.42f,.82f),
                    MessageMenuSpring.value(time-.035f,.42f,.82f),smooth(time/.28f));
        });
        next.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator value) {
                if (animator==next) animator=null;
                showSource.accept(false);
                frame.apply(0,0,1,1,1,1,1);
                ended.run();
            }
        });
        next.start();
    }

    void close(Supplier<View> currentSource, BooleanSupplier heldPress, MessageMenuVideoHandoff returningVideo,
            float menuOffset, float reactionsOffset, Runnable beforeStart, Runnable ended) {
        cancel();
        MessageMenuTransitionFrame.State start=frame.snapshot();
        View initialSource=currentSource.get();
        MessageMenuTransitionMath.Result initial=null;
        if (initialSource!=null) {
            initialSource.getLocationOnScreen(location);
            initial=MessageMenuTransitionGeometry.compute(initialSource,preview,location,heldPress.getAsBoolean());
            frame.setGeometry(initial);
        }
        final MessageMenuTransitionMath.Result fallback=initial;
        float springSeconds=MessageMenuSpring.duration(.32f,1.0f)/1000.0f;
        float totalSeconds=.09f+springSeconds;
        float targetReveal=initialSource!=null ? 0.0f : start.reveal;
        float[] sourceShownAt={-1.0f};
        beforeStart.run();
        ValueAnimator next=ValueAnimator.ofFloat(0,1);
        animator=next;
        next.setInterpolator(new LinearInterpolator());
        next.setDuration(duration.applyAsLong((long) (totalSeconds*1000.0f)));
        next.addUpdateListener(value -> {
            float time=value.getAnimatedFraction()*totalSeconds;
            float fraction=Math.min(1.0f,time/springSeconds);
            float position=MessageMenuSpring.value(time,.32f,1.0f);
            View source=currentSource.get();
            MessageMenuTransitionMath.Result geometry=fallback;
            if (source!=null && source.isAttachedToWindow()) {
                source.getLocationOnScreen(location);
                geometry=MessageMenuTransitionGeometry.compute(source,preview,location,heldPress.getAsBoolean());
                frame.setGeometry(geometry);
            }
            float dx=geometry==null ? start.x : geometry.dx;
            float dy=geometry==null ? start.y : geometry.dy;
            float inverse=1.0f-position;
            frame.setOffsets(menuOffset*inverse,reactionsOffset*inverse);
            float copy;
            if (source==null) {
                copy=start.copyAlpha*(1.0f-smooth(time/totalSeconds));
            } else {
                float distance=inverse*Math.max(Math.abs(start.x-dx),Math.abs(start.y-dy));
                if (sourceShownAt[0]<0.0f && (distance<AndroidUtilities.dp(1.0f) || time>=springSeconds)) {
                    sourceShownAt[0]=time;
                    if (returningVideo!=null) returningVideo.returnToChat();
                    showSource.accept(true);
                }
                copy=sourceShownAt[0]>=0.0f ? 1.0f-smooth((time-sourceShownAt[0])/.09f)
                        : lerp(start.copyAlpha,1.0f,fraction);
            }
            float menuFade=smooth(fraction/.45f);
            frame.apply(lerp(start.x,dx,position),lerp(start.y,dy,position),
                    lerp(start.reveal,targetReveal,position),copy,
                    lerp(start.menu,0.0f,menuFade),lerp(start.reactions,0.0f,menuFade),
                    lerp(start.blur,0.0f,smooth(fraction/.55f)));
        });
        next.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator value) {
                if (animator==next) animator=null;
                ended.run();
            }
        });
        next.start();
    }
    private static float clamp(float v) { return MessageMenuTransitionMath.clamp(v); }
    private static float smooth(float v) { return MessageMenuTransitionMath.smooth(v); }
    private static float lerp(float a,float b,float t) { return MessageMenuTransitionMath.lerp(a,b,t); }
}
