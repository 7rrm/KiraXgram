/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * APK reconstruction for KiraXgram. GPL-3.0-or-later; see ADDITIONAL_TERMS.md.
 * Original class: ዶ, classes6.dex. Dependency bindings: docs/recovery/profile-effects.md.
 */
package uz.unnarsx.cherrygram.profile;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.Stars.ProfileGiftsView;

public abstract class CGProfileAvatarEffectsLayout extends FrameLayout implements CGProfileMusicBeat.Listener, NotificationCenter.NotificationCenterDelegate {
    private static final int[] PLAYER_EVENTS = {NotificationCenter.messagePlayingDidStart, NotificationCenter.messagePlayingPlayStateChanged, NotificationCenter.messagePlayingDidReset};
    private boolean active;
    private float amplitude;
    private final RectF avatarBounds;
    private View avatarContainer;
    private View avatarView;
    private boolean cancellingProfileTouch;
    private int currentAccount;
    private View foregroundAnchor;
    private CGProfileGiftsView giftsView;
    private final Paint haloPaint;
    private float heldPeak;
    private float holdTime;
    private long lastFrameTime;
    private long lastSampleTime;
    private float level;
    private Utilities.Callback<Boolean> onPlayingChanged;
    private View patternView;
    private boolean playing;
    private float presence;
    private final Paint storyDimPaint;
    private float storyRingDim;
    private View storyView;
    private int touchMode;

    public CGProfileAvatarEffectsLayout(Context context) {
        super(context);
        this.touchMode = 0;
        Paint paint = new Paint(1);
        this.haloPaint = paint;
        this.storyDimPaint = new Paint();
        this.avatarBounds = new RectF();
        paint.setShader(new RadialGradient(0.0f, 0.0f, 1.0f, new int[]{1977807103, 1172500735, 383379967, 14281215}, new float[]{0.0f, 0.45f, 0.72f, 1.0f}, Shader.TileMode.CLAMP));
    }

    private void setActive(boolean z) {
        boolean z2 = z & (this.giftsView != null);
        if (this.active == z2) {
            return;
        }
        this.active = z2;
        NotificationCenter r0 = NotificationCenter.getInstance(this.currentAccount);
        for (int i : PLAYER_EVENTS) {
            if (z2) {
                r0.addObserver(this, i);
            } else {
                r0.removeObserver(this, i);
            }
        }
        if (!z2) {
            this.amplitude = 0.0f;
            this.presence = 0.0f;
            this.holdTime = 0.0f;
            this.heldPeak = 0.0f;
            this.level = 0.0f;
            this.lastFrameTime = 0L;
            this.lastSampleTime = 0L;
            this.giftsView.setMusicState(0.0f, 0.0f);
        }
        updatePlaying();
        if (z2) {
            this.onPlayingChanged.run(Boolean.valueOf(this.playing));
        }
        invalidate();
    }

    public void didReceivedNotification(int i, int i2, Object... objArr) {
        updatePlaying();
        postInvalidateOnAnimation();
    }

    @Override // android.view.ViewGroup, android.view.View
    protected void dispatchDraw(Canvas canvas) {
        if (this.giftsView != null) {
            if (this.active) {
                updateMusicAnimation();
            }
            float x = this.avatarView.getX() + this.avatarContainer.getX();
            float y = this.avatarView.getY() + this.avatarContainer.getY();
            float width = this.avatarContainer.getWidth() * this.avatarContainer.getScaleX();
            float height = this.avatarContainer.getHeight() * this.avatarContainer.getScaleY();
            this.avatarBounds.set(x, y, x + width, y + height);
            View view = this.storyView;
            this.foregroundAnchor = (view == null || indexOfChild(view) <= indexOfChild(this.avatarView)) ? this.avatarView : this.storyView;
            float musicVisibility = this.presence * this.giftsView.getMusicVisibility() * this.avatarView.getAlpha() * ((this.level * 0.88f) + 0.12f);
            float fMin = Math.min(width, height) / 2.0f;
            if (musicVisibility > 0.001f && fMin > 0.0f) {
                float f = fMin * ((this.level * 0.95f) + 1.35f);
                this.haloPaint.setAlpha(Math.round(musicVisibility * 255.0f));
                canvas.save();
                canvas.translate(this.avatarBounds.centerX(), this.avatarBounds.centerY());
                canvas.scale(f, f);
                canvas.drawCircle(0.0f, 0.0f, 1.0f, this.haloPaint);
                canvas.restore();
            }
        }
        super.dispatchDraw(canvas);
    }

    @Override // android.view.ViewGroup
    public boolean drawChild(Canvas canvas, View view, long j) {
        Canvas canvas2;
        CGProfileGiftsView c0772 = this.giftsView;
        if (c0772 == null || !(view == this.avatarView || view == this.storyView)) {
            return super.drawChild(canvas, view, j);
        }
        float musicVisibility = (this.level * 0.09f * c0772.getMusicVisibility()) + 1.0f;
        int iSave = canvas.save();
        canvas.scale(musicVisibility, musicVisibility, this.avatarBounds.centerX(), this.avatarBounds.centerY());
        if (view != this.storyView || this.storyRingDim <= 0.0f || ((ProfileGiftsView) this.giftsView).expandProgress > 0.0f) {
            canvas2 = canvas;
        } else {
            float f = AndroidUtilities.dp(12.0f);
            RectF rectF = this.avatarBounds;
            canvas2 = canvas;
            canvas2.saveLayer(rectF.left - f, rectF.top - f, rectF.right + f, rectF.bottom + f, this.storyDimPaint);
        }
        boolean zDrawChild = super.drawChild(canvas2, view, j);
        canvas2.restoreToCount(iSave);
        if (view == this.foregroundAnchor) {
            this.giftsView.drawForeground(canvas2, musicVisibility);
        }
        return zDrawChild;
    }

    @Override // android.view.ViewGroup, android.view.View
    public void onDetachedFromWindow() {
        this.touchMode = 0;
        super.onDetachedFromWindow();
    }

    @Override // android.view.View
    public void onWindowVisibilityChanged(int i) {
        super.onWindowVisibilityChanged(i);
        setActive(i == 0);
    }

    public void setStoryRingDim(float f) {
        if (this.storyRingDim == f) {
            return;
        }
        this.storyRingDim = f;
        int iRound = Math.round((1.0f - f) * 255.0f);
        this.storyDimPaint.setColorFilter(f > 0.0f ? new LightingColorFilter(Color.rgb(iRound, iRound, iRound), 0) : null);
        invalidate();
    }

    public void applyPatternPulse(Canvas canvas, View view) {
        if (this.giftsView != null) {
            float f = this.level;
            if (f > 0.0f) {
                float f2 = this.presence;
                if (f2 > 0.0f) {
                    float f3 = (f * 0.08f * f2) + 1.0f;
                    canvas.scale(f3, f3, (getX() + this.avatarBounds.centerX()) - view.getX(), (getY() + this.avatarBounds.centerY()) - view.getY());
                }
            }
        }
    }

    public final void cancelProfileTouch(MotionEvent motionEvent) {
        MotionEvent motionEventObtain = MotionEvent.obtain(motionEvent);
        motionEventObtain.setAction(3);
        this.cancellingProfileTouch = true;
        ((View) getParent()).dispatchTouchEvent(motionEventObtain);
        this.cancellingProfileTouch = false;
        motionEventObtain.recycle();
    }

    public void setGiftsView(int i, CGProfileGiftsView c0772, View view, View view2, View view3, View view4, Utilities.Callback<Boolean> r7) {
        this.currentAccount = i;
        this.giftsView = c0772;
        this.avatarView = view;
        this.avatarContainer = view2;
        this.storyView = view3;
        this.patternView = view4;
        this.onPlayingChanged = r7;
        setActive(isAttachedToWindow() && getWindowVisibility() == 0);
    }

    public boolean dispatchGiftTouch(MotionEvent motionEvent) {
        boolean z;
        if (this.giftsView == null || this.cancellingProfileTouch) {
            return false;
        }
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked != 0 && this.touchMode == 0) {
            return false;
        }
        float scrollX = getScrollX() - getX();
        float scrollY = getScrollY() - getY();
        motionEvent.offsetLocation(scrollX, scrollY);
        if (actionMasked != 0) {
            int i = this.touchMode;
            if (i == 1) {
                this.giftsView.onTouchEvent(motionEvent);
            } else {
                if (i == 2 && actionMasked == 2) {
                    int iM4765 = this.giftsView.checkCarouselDrag(motionEvent);
                    if (iM4765 > 0) {
                        this.touchMode = 3;
                        motionEvent.offsetLocation(-scrollX, -scrollY);
                        cancelProfileTouch(motionEvent);
                        motionEvent.offsetLocation(scrollX, scrollY);
                    } else if (iM4765 < 0) {
                        this.touchMode = 0;
                    }
                }
                if (this.touchMode == 3) {
                    this.giftsView.dispatchCarouselTouch(motionEvent);
                } else {
                    motionEvent.offsetLocation(-scrollX, -scrollY);
                    if (actionMasked == MotionEvent.ACTION_UP || actionMasked == MotionEvent.ACTION_CANCEL) touchMode = 0;
                    return false;
                }
            }
            z = true;
        } else if (this.giftsView.onTouchEvent(motionEvent)) {
            this.touchMode = 1;
            z = true;
        } else {
            this.touchMode = this.giftsView.beginCarouselTouch(motionEvent) ? 2 : 0;
            z = false;
        }
        if (actionMasked == 1 || actionMasked == 3) {
            this.touchMode = 0;
        }
        motionEvent.offsetLocation(-scrollX, -scrollY);
        return z;
    }

    public final void updatePlaying() {
        MediaController mediaController = MediaController.getInstance();
        MessageObject r1 = mediaController.getPlayingMessageObject();
        boolean z = this.active && r1 != null && r1.currentAccount == this.currentAccount && r1.isMusic() && !mediaController.isMessagePaused() && !mediaController.isDownloadingCurrentMessage();
        if (this.playing != z) {
            this.playing = z;
            if (z) {
                CGProfileMusicBeat.addListener(this);
            } else {
                CGProfileMusicBeat.removeListener(this);
                this.amplitude = 0.0f;
                this.lastSampleTime = 0L;
            }
            if (this.active) {
                this.onPlayingChanged.run(Boolean.valueOf(z));
            }
        }
    }

    public final void updateMusicAnimation() {
        updatePlaying();
        long jUptimeMillis = SystemClock.uptimeMillis();
        long j = this.lastFrameTime;
        float fMin = j == 0 ? 0.016666668f : Math.min((jUptimeMillis - j) / 1000.0f, 0.05f);
        this.lastFrameTime = jUptimeMillis;
        boolean z = this.playing;
        float f = z ? 1.0f : 0.0f;
        float f2 = this.presence;
        float f3 = -fMin;
        float fExp = f2 + ((f - f2) * (1.0f - ((float) Math.exp(f3 / (z ? 0.22f : 0.28f)))));
        this.presence = fExp;
        if (Math.abs(f - fExp) < 0.001f) {
            this.presence = f;
        }
        boolean z2 = this.playing;
        float f4 = (!z2 || jUptimeMillis - this.lastSampleTime >= 350) ? 0.0f : this.amplitude;
        if (!z2) {
            this.holdTime = 0.0f;
            this.heldPeak = 0.0f;
        } else if (f4 > this.heldPeak) {
            this.heldPeak = f4;
            this.holdTime = 0.07f;
        } else {
            float fMax = Math.max(0.0f, this.holdTime - fMin);
            this.holdTime = fMax;
            if (fMax == 0.0f) {
                this.heldPeak = f4;
            }
        }
        float f5 = this.level;
        float f6 = this.heldPeak;
        float fExp2 = ((f6 - f5) * (1.0f - ((float) Math.exp(f3 / (f6 > f5 ? 0.045f : 0.2f))))) + f5;
        this.level = fExp2;
        if (this.heldPeak == 0.0f && fExp2 < 0.001f) {
            this.level = 0.0f;
            fExp2 = 0.0f;
        }
        if (fExp2 != f5) {
            this.patternView.invalidate();
        }
        this.giftsView.setMusicState(this.level, this.presence);
        if (this.presence != f || this.level > 0.0f || this.playing) {
            postInvalidateOnAnimation();
        }
    }

    public void onBeat(float f) {
        if (this.playing) {
            if (f > this.amplitude + 0.25f) {
                this.giftsView.pulseMusic(f);
            }
            this.amplitude = f;
            this.lastSampleTime = SystemClock.uptimeMillis();
            postInvalidateOnAnimation();
        }
    }
}
