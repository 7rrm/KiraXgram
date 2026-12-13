/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (ay5).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 * Main-menu integration and Android device validation remain outstanding.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.util.ArrayList;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.FileLog;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.AspectRatioFrameLayout;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.ChatActivity;

final class MessageMenuVideoHandoff implements NotificationCenter.NotificationCenterDelegate {

    interface Host {
        float getRevealProgress();
        float getClipTop();
        float getClipBottom();
        void refreshCell(ChatMessageCell cell);
    }

    public float lastRevealProgress;

    public boolean refreshPending;

    public final VideoHostView container;

    public boolean active;

    public final int videoSize;

    public final Host host;

    public boolean returnedToChat;

    public ImageView placeholder;

    public float progressAlpha;

    public boolean wasStarted;

    public AspectRatioFrameLayout aspectRatioLayout;

    public boolean disposed;

    public final FrameLayout videoContainer;

    public boolean returnRequested;

    public boolean trackingLayout;

    public final ChatMessageCell cell;

    public boolean textureAttached;

    public final ChatActivity chat;

    public boolean pendingCellPlaybackUpdate;

    public final ViewTreeObserver.OnPreDrawListener preDrawListener = new ViewTreeObserver.OnPreDrawListener() {
        @Override // android.view.ViewTreeObserver.OnPreDrawListener
        public final boolean onPreDraw() {
            return MessageMenuVideoHandoff.this.onPreDraw();
        }
    };

    public MessageObject playingMessage;

    public boolean cellPlaybackUpdated;

    public TextureView textureView;

    public boolean observing;

    public class RoundOutline extends ViewOutlineProvider {
        public RoundOutline() {
        }

        @Override // android.view.ViewOutlineProvider
        public void getOutline(View view, Outline outline) {
            outline.setOval(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        }
    }

    public interface CanvasOperation {
        void draw(Canvas canvas);
    }

    public final class VideoHostView extends FrameLayout {

        public final int[] screenLocation;

        public VideoHostView(Context context) {
            super(context);
            this.screenLocation = new int[2];
        }

        @Override // android.view.ViewGroup, android.view.View
        public void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            MessageMenuVideoHandoff.this.drawProgressOverlay(canvas);
        }

        @Override // android.view.ViewGroup
        public boolean drawChild(Canvas canvas, final View view, final long j) {
            if (view != MessageMenuVideoHandoff.this.videoContainer) {
                return super.drawChild(canvas, view, j);
            }
            final boolean[] zArr = {false};
            drawWithClip(canvas, 1.0f, new CanvasOperation() {
                @Override
                public final void draw(Canvas canvas2) {
                    VideoHostView.this.drawVideoChild(zArr, view, j, canvas2);
                }
            });
            return zArr[0];
        }

        @Override // android.widget.FrameLayout, android.view.View
        public void onMeasure(int i, int i2) {
            super.onMeasure(i, i2);
            setMeasuredDimension(MessageMenuVideoHandoff.this.cell.getMeasuredWidth() + getPaddingLeft() + getPaddingRight(), MessageMenuVideoHandoff.this.cell.getMeasuredHeight() + getPaddingTop() + getPaddingBottom());
        }

        public void drawWithClip(Canvas canvas, float f, CanvasOperation interfaceC0005) {
            float f2;
            float f3;
            int iSave;
            float f4;
            float f5;
            Host nw5Var = MessageMenuVideoHandoff.this.host;
            if (nw5Var.getRevealProgress() >= 1.0f || Float.isNaN(nw5Var.getClipTop()) || Float.isNaN(nw5Var.getClipBottom())) {
                int iSaveLayerAlpha = f < 1.0f ? canvas.saveLayerAlpha(-getWidth(), -getHeight(), getWidth() * 2.0f, getHeight() * 2.0f, (int) (f * 255.0f)) : canvas.save();
                interfaceC0005.draw(canvas);
                canvas.restoreToCount(iSaveLayerAlpha);
                return;
            }
            getLocationOnScreen(this.screenLocation);
            float f6 = nw5Var.getClipTop();
            int i = this.screenLocation[1];
            float f7 = f6 - i;
            float fMax = Math.max(f7, nw5Var.getClipBottom() - i);
            int i2 = this.screenLocation[1];
            float f8 = -i2;
            float f9 = ((AndroidUtilities.displaySize.y + AndroidUtilities.statusBarHeight) + AndroidUtilities.navigationBarHeight) - i2;
            float f10 = -getWidth();
            float width = 2.0f * getWidth();
            if (f < 1.0f) {
                f2 = f7;
                f3 = f10;
                iSave = canvas.saveLayerAlpha(f3, f2, width, fMax, (int) (f * 255.0f));
            } else {
                f2 = f7;
                f3 = f10;
                iSave = canvas.save();
            }
            canvas.clipRect(f3, f2, width, fMax);
            interfaceC0005.draw(canvas);
            canvas.restoreToCount(iSave);
            int i3 = (int) (f * 255.0f * nw5Var.getRevealProgress());
            if (i3 > 0) {
                if (f2 > f8) {
                    float f11 = f2;
                    int iSaveLayerAlpha2 = canvas.saveLayerAlpha(f3, f8, width, f11, i3);
                    f5 = f3;
                    f4 = width;
                    canvas.clipRect(f5, f8, f4, f11);
                    interfaceC0005.draw(canvas);
                    canvas.restoreToCount(iSaveLayerAlpha2);
                } else {
                    f4 = width;
                    f5 = f3;
                }
                if (fMax < f9) {
                    float f12 = f5;
                    float f13 = f4;
                    int iSaveLayerAlpha3 = canvas.saveLayerAlpha(f12, fMax, f13, f9, i3);
                    canvas.clipRect(f12, fMax, f13, f9);
                    interfaceC0005.draw(canvas);
                    canvas.restoreToCount(iSaveLayerAlpha3);
                }
            }
        }

        public final void drawVideoChild(boolean[] zArr, View view, long j, Canvas canvas) {
            zArr[0] = super.drawChild(canvas, view, j);
        }
    }

    public MessageMenuVideoHandoff(ChatActivity chatActivity, ChatMessageCell r7, Host nw5Var) {
        int i = AndroidUtilities.roundPlayingMessageSize(false, false);
        this.videoSize = i;
        this.lastRevealProgress = -1.0f;
        this.textureAttached = true;
        this.progressAlpha = 1.0f;
        this.chat = chatActivity;
        this.cell = r7;
        this.host = nw5Var;
        Context context = chatActivity.getContext();
        VideoHostView c0006 = new VideoHostView(context);
        this.container = c0006;
        c0006.setClipChildren(false);
        c0006.setClipToPadding(false);
        c0006.addView((View) r7, (ViewGroup.LayoutParams) new FrameLayout.LayoutParams(-2, -2));
        FrameLayout frameLayout = new FrameLayout(context);
        this.videoContainer = frameLayout;
        frameLayout.setOutlineProvider(new RoundOutline());
        frameLayout.setClipToOutline(true);
        frameLayout.setWillNotDraw(false);
        frameLayout.setPivotX(0.0f);
        frameLayout.setPivotY(0.0f);
        frameLayout.setVisibility(8);
        c0006.addView(frameLayout, 0, new FrameLayout.LayoutParams(i, i, 51));
        c0006.addOnAttachStateChangeListener(new DetachListener());
    }

    private void addObservers() {
        if (this.observing) {
            return;
        }
        this.observing = true;
        NotificationCenter r0 = NotificationCenter.getInstance(this.chat.getCurrentAccount());
        r0.addObserver(this, NotificationCenter.messagePlayingDidStart);
        r0.addObserver(this, NotificationCenter.messagePlayingPlayStateChanged);
        r0.addObserver(this, NotificationCenter.messagePlayingDidReset);
        r0.addObserver(this, NotificationCenter.messagePlayingProgressDidChanged);
    }

    public static void restorePausedPosition(MessageObject r2) {
        MessageObject r3;
        if (r2 == null || !MediaController.getInstance().isPlayingMessage(r2) || !MediaController.getInstance().isMessagePaused() || (r3 = MediaController.getInstance().getPlayingMessageObject()) == null) {
            return;
        }
        MediaController.getInstance().seekToProgress(r3, r3.audioProgress);
    }

    public boolean onPreDraw() {
        updateVideoLayout();
        return true;
    }

    private void removeObservers() {
        if (this.observing) {
            this.observing = false;
            NotificationCenter r0 = NotificationCenter.getInstance(this.chat.getCurrentAccount());
            r0.removeObserver(this, NotificationCenter.messagePlayingDidStart);
            r0.removeObserver(this, NotificationCenter.messagePlayingPlayStateChanged);
            r0.removeObserver(this, NotificationCenter.messagePlayingDidReset);
            r0.removeObserver(this, NotificationCenter.messagePlayingProgressDidChanged);
        }
    }

    private void stopAndRestoreCell() {
        removeObservers();
        if (!this.active) {
            hideVideoViews();
            return;
        }
        this.active = false;
        MessageObject r0 = this.playingMessage;
        Bitmap bitmapM143 = captureFrame();
        if (r0 != null && MediaController.getInstance().isPlayingMessage(r0)) {
            MediaController.getInstance().cleanup();
        }
        checkCellPlayback(true, bitmapM143);
        this.cell.invalidate();
        hideVideoViews();
        MediaController.getInstance().tryResumePausedAudio();
    }

    private void updateCellPlayback() {
        AspectRatioFrameLayout r0 = this.aspectRatioLayout;
        if (r0 != null) {
            r0.setDrawingReady(true);
        }
        if (!this.cellPlaybackUpdated) {
            boolean zM133 = checkCellPlayback(false, null);
            this.cellPlaybackUpdated = zM133;
            if (!zM133) {
                this.pendingCellPlaybackUpdate = true;
            }
        }
        this.cell.invalidate();
        this.videoContainer.invalidate();
    }

    public void didReceivedNotification(int i, int i2, Object... objArr) {
        Object obj = (objArr == null || objArr.length <= 0) ? null : objArr[0];
        if (!this.active || this.playingMessage == null) {
            return;
        }
        if (i == NotificationCenter.messagePlayingDidStart) {
            if (matchesMessage(obj)) {
                if (this.textureAttached) {
                    MediaController.getInstance().setTextureView(this.textureView, this.aspectRatioLayout, this.videoContainer, true);
                    return;
                }
                return;
            } else {
                Bitmap bitmapM143 = captureFrame();
                removeObservers();
                deactivate();
                checkCellPlayback(true, bitmapM143);
                hideVideoViews();
                refreshCellIfPending();
                return;
            }
        }
        if (i == NotificationCenter.messagePlayingDidReset) {
            if (!matchesMessage(obj) || MediaController.getInstance().isPlayingMessage(this.playingMessage)) {
                return;
            }
            Bitmap bitmapM144 = captureFrame();
            removeObservers();
            deactivate();
            this.playingMessage.resetPlayingProgress();
            checkCellPlayback(true, bitmapM144);
            this.cell.invalidate();
            hideVideoViews();
            refreshCellIfPending();
            return;
        }
        if (i == NotificationCenter.messagePlayingPlayStateChanged) {
            if (matchesMessage(obj)) {
                this.cell.updateButtonState(false, true, false);
                this.cell.invalidate();
                return;
            }
            return;
        }
        if (i == NotificationCenter.messagePlayingProgressDidChanged && matchesMessage(obj)) {
            if (!this.cellPlaybackUpdated) {
                updateCellPlayback();
            }
            syncPlayingProgress();
        }
    }

    public boolean wasStarted() {
        return this.wasStarted;
    }

    public final void stopTrackingLayout() {
        if (this.trackingLayout) {
            this.trackingLayout = false;
            if (this.container.getViewTreeObserver().isAlive()) {
                this.container.getViewTreeObserver().removeOnPreDrawListener(this.preDrawListener);
            }
        }
    }

    public final void drawCellProgress(Canvas canvas) {
        canvas.translate(this.cell.getX(), this.cell.getY());
        canvas.scale(this.cell.getScaleX(), this.cell.getScaleY(), this.cell.getPivotX(), this.cell.getPivotY());
        this.cell.drawRoundProgress(canvas);
    }

    public final boolean matchesMessage(Object obj) {
        if (this.playingMessage == null) {
            return false;
        }
        if (!(obj instanceof MessageObject)) {
            return (obj instanceof Integer) && ((Integer) obj).intValue() == this.playingMessage.getId();
        }
        MessageObject r6 = (MessageObject) obj;
        return r6.getId() == this.playingMessage.getId() && r6.getDialogId() == this.playingMessage.getDialogId();
    }

    public final void createVideoViews(Bitmap bitmap) {
        this.videoContainer.removeAllViews();
        this.placeholder = null;
        if (bitmap != null) {
            ImageView imageView = new ImageView(this.chat.getContext());
            this.placeholder = imageView;
            imageView.setScaleType(ImageView.ScaleType.FIT_XY);
            this.placeholder.setImageBitmap(bitmap);
            this.videoContainer.addView(this.placeholder, LayoutHelper.createFrame(-1, -1.0f));
        }
        AspectRatioFrameLayout r6 = new AspectRatioFrameLayout(this.chat.getContext());
        this.aspectRatioLayout = r6;
        r6.setBackgroundColor(0);
        this.aspectRatioLayout.setResizeMode(0);
        this.aspectRatioLayout.setAspectRatio(1.0f, 0);
        this.videoContainer.addView((View) this.aspectRatioLayout, (ViewGroup.LayoutParams) LayoutHelper.createFrame(-1, -1, 17));
        TextureView textureView = new TextureView(this.chat.getContext());
        this.textureView = textureView;
        textureView.setOpaque(false);
        this.aspectRatioLayout.addView(this.textureView, LayoutHelper.createFrame(-1, -1.0f));
    }

    public ChatMessageCell getCell() {
        return this.cell;
    }

    public final void syncPlayingProgress() {
        MessageObject r0 = MediaController.getInstance().getPlayingMessageObject();
        MessageObject messageObject = this.cell.getMessageObject();
        if (r0 != null && messageObject != null && r0 != messageObject && r0.getId() == messageObject.getId()) {
            messageObject.audioProgress = r0.audioProgress;
            messageObject.audioProgressSec = r0.audioProgressSec;
            messageObject.audioPlayerDuration = r0.audioPlayerDuration;
        }
        if (messageObject != null) {
            this.cell.updatePlayingMessageProgress();
            this.cell.invalidate();
        }
    }

    public boolean isPlaying(MessageObject r2) {
        MessageObject r1;
        return this.active && !this.disposed && r2 != null && (r1 = this.playingMessage) != null && r1.getId() == r2.getId() && MediaController.getInstance().isPlayingMessage(r2);
    }

    public final boolean checkCellPlayback(boolean z, Bitmap bitmap) {
        if (this.cell.getMessageObject() == null || this.cell.getMeasuredWidth() == 0) {
            return false;
        }
        this.cell.checkVideoPlayback(z, bitmap);
        return true;
    }

    public final void drawProgressOverlay(Canvas canvas) {
        float f = 1.0f - this.progressAlpha;
        if (f > 0.0f && this.active && this.videoContainer.getVisibility() == 0) {
            this.container.drawWithClip(canvas, f, new CanvasOperation() {
                @Override
                public final void draw(Canvas canvas2) {
                    MessageMenuVideoHandoff.this.drawCellProgress(canvas2);
                }
            });
        }
    }

    public boolean requestReturnToChat() {
        if (!this.active || this.disposed || this.returnRequested) {
            return false;
        }
        this.returnRequested = true;
        return true;
    }

    public final void startTrackingLayout() {
        if (this.trackingLayout) {
            return;
        }
        this.trackingLayout = true;
        this.container.getViewTreeObserver().addOnPreDrawListener(this.preDrawListener);
    }

    public void setProgressAlpha(float f) {
        float fMax = MessageMenuVideoMath.clampProgress(f);
        if (fMax == this.progressAlpha) {
            return;
        }
        this.progressAlpha = fMax;
        this.container.invalidate();
    }

    public void updateLayoutIfTracking() {
        if (this.active && this.trackingLayout) {
            updateVideoLayout();
        }
    }

    public final void deactivate() {
        this.active = false;
    }

    public void attachTexture() {
        if (!this.active || this.disposed || this.textureAttached || this.returnRequested) {
            return;
        }
        this.textureAttached = true;
        MediaController.getInstance().setTextureView(this.textureView, this.aspectRatioLayout, this.videoContainer, true);
        this.chat.detachRoundVideoContainer();
        restorePausedPosition(this.playingMessage);
    }

    public final void hideVideoViews() {
        this.pendingCellPlaybackUpdate = false;
        stopTrackingLayout();
        this.videoContainer.setVisibility(8);
    }

    public void returnToChat() {
        if (!this.returnRequested || this.returnedToChat) {
            return;
        }
        this.returnedToChat = true;
        if (this.textureAttached) {
            MessageObject r0 = this.playingMessage;
            this.chat.attachRoundVideoContainer(captureFrame());
            restorePausedPosition(r0);
        }
    }

    public final Bitmap captureFrame() {
        TextureView textureView = this.textureView;
        if (textureView != null && textureView.isAvailable()) {
            try {
                Bitmap bitmap = this.textureView.getBitmap();
                if (bitmap != null && bitmap.getPixel(0, 0) == 0 && bitmap.getPixel(bitmap.getWidth() / 2, bitmap.getHeight() / 2) == 0) {
                    return null;
                }
                return bitmap;
            } catch (Throwable th) {
                FileLog.e(th);
            }
        }
        return null;
    }

    public final void updateVideoLayout() {
        if (this.pendingCellPlaybackUpdate && this.active && this.cell.getMeasuredWidth() > 0 && this.cell.getMessageObject() != null) {
            this.pendingCellPlaybackUpdate = false;
            updateCellPlayback();
        }
        ImageReceiver photoImage = this.cell.getPhotoImage();
        if (photoImage != null) {
            float f = photoImage.getImageWidth();
            float f2 = photoImage.getImageHeight();
            if (f <= 0.0f || f2 <= 0.0f) {
                return;
            }
            float scaleX = this.cell.getScaleX();
            float scaleY = this.cell.getScaleY();
            float pivotX = this.cell.getPivotX();
            float pivotY = this.cell.getPivotY();
            float f3 = photoImage.getImageX();
            float paddingTop = this.cell.getPaddingTop() + photoImage.getImageY();
            float left = this.cell.getLeft() + this.cell.getTranslationX() + pivotX + ((f3 - pivotX) * scaleX);
            float top = this.cell.getTop() + this.cell.getTranslationY() + pivotY + ((paddingTop - pivotY) * scaleY);
            this.videoContainer.setTranslationX(left);
            this.videoContainer.setTranslationY(top);
            this.videoContainer.setScaleX((f * scaleX) / this.videoSize);
            this.videoContainer.setScaleY((f2 * scaleY) / this.videoSize);
            MessageObject r0 = this.playingMessage;
            this.videoContainer.setVisibility(r0 != null && r0.isVoiceTranscriptionOpen() ? 4 : 0);
            TextureView textureView = this.textureView;
            if (textureView != null) {
                int i = this.videoSize;
                float f4 = MessageMenuVideoMath.textureScale(i, AndroidUtilities.roundMessageInset);
                textureView.setScaleX(f4);
                this.textureView.setScaleY(f4);
                ImageView imageView = this.placeholder;
                if (imageView != null) {
                    imageView.setScaleX(f4);
                    this.placeholder.setScaleY(f4);
                }
            }
            float f5 = this.host.getRevealProgress();
            if (f5 < 1.0f || f5 != this.lastRevealProgress) {
                this.lastRevealProgress = f5;
                this.container.invalidate();
            }
        }
    }

    public final void refreshCell() {
        if (this.cell.getMessageObject() == null) {
            return;
        }
        this.host.refreshCell(this.cell);
    }

    public FrameLayout getContainer() {
        return this.container;
    }

    public final void refreshCellIfPending() {
        if (!this.refreshPending || this.disposed) {
            return;
        }
        this.refreshPending = false;
        refreshCell();
    }

    public void start(MessageObject r3) {
        if (this.disposed || this.active || r3 == null || !MediaController.getInstance().isPlayingMessage(r3)) {
            return;
        }
        this.playingMessage = r3;
        createVideoViews(this.chat.getRoundVideoFrame());
        addObservers();
        MediaController.getInstance().setVoiceMessagesPlaylist(null, false);
        this.textureAttached = false;
        this.active = true;
        this.wasStarted = true;
        this.refreshPending = true;
        this.cellPlaybackUpdated = false;
        this.pendingCellPlaybackUpdate = true;
        this.aspectRatioLayout.setDrawingReady(true);
        this.videoContainer.setVisibility(4);
        startTrackingLayout();
        updateVideoLayout();
    }

    public boolean dispose() {
        if (this.disposed) {
            return false;
        }
        if (!this.returnRequested) {
            stopAndRestoreCell();
            this.disposed = true;
            boolean z = this.refreshPending;
            this.refreshPending = false;
            return z;
        }
        returnToChat();
        this.disposed = true;
        removeObservers();
        this.active = false;
        this.refreshPending = false;
        hideVideoViews();
        return false;
    }

    public class DetachListener implements View.OnAttachStateChangeListener {
        public DetachListener() {
        }

        @Override // android.view.View.OnAttachStateChangeListener
        public void onViewDetachedFromWindow(View view) {
            MessageMenuVideoHandoff.this.container.removeOnAttachStateChangeListener(this);
            MessageMenuVideoHandoff.this.dispose();
        }

        @Override // android.view.View.OnAttachStateChangeListener
        public void onViewAttachedToWindow(View view) {
        }
    }
}
