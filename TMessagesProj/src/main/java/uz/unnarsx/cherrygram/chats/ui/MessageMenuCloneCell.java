/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (nw5$ந).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 * Owner/delegate integration and Android device validation remain outstanding.
 */
package uz.unnarsx.cherrygram.chats.ui;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.MotionEvent;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatMessageSharedResources;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.AnimatedColor;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.CubicBezierInterpolator;
final class MessageMenuCloneCell extends ChatMessageCell {

    interface Host extends MessageMenuVideoHandoff.Host {
        void setCancelTouch(Runnable runnable);
        MessageMenuSelectionController getSelectionController();
        boolean isSelectionEnabled();
        boolean isClippingDisabled();
        boolean isAlbumClipped();
        float getAvatarAlpha();
        float getAvatarClipBottom();
        float getAvatarClipProgress();
        Path getClipPath();
    }

        public final int[] avatarLocation;

        public final AnimatedColor secondColor;

        public final AnimatedColor firstColor;

        public final ChatActivity chat;

        public final int[] clipLocation;

        public final NotificationCenter.NotificationCenterDelegate transcriptionObserver;

        public boolean touchCancelled;

        public final Host host;

        MessageMenuCloneCell(Host nw5Var, Context context, int i, boolean z, ChatMessageSharedResources c3421, Theme.ResourcesProvider r12, final ChatActivity chatActivity) {
            super(context, i, z, c3421, r12);
            this.chat = chatActivity;
            this.host = nw5Var;
            nw5Var.setCancelTouch(this::cancelTouch);
            this.transcriptionObserver = new NotificationCenter.NotificationCenterDelegate() {
                @Override
                public final void didReceivedNotification(int i2, int i3, Object[] objArr) {
                    MessageMenuCloneCell.this.onTranscriptionUpdated(chatActivity, i2, i3, objArr);
                }
            };
            CubicBezierInterpolator r13 = CubicBezierInterpolator.DEFAULT;
            this.firstColor = new AnimatedColor(this, 0L, 180L, r13);
            this.secondColor = new AnimatedColor(this, 0L, 180L, r13);
            this.avatarLocation = new int[2];
            this.clipLocation = new int[2];
        }

        private boolean dispatchInteractiveTouch(MotionEvent motionEvent) {
            if (getDelegate() != null && getDelegate().canPerformActions()) {
                return super.onTouchEvent(motionEvent);
            }
            if (checkTextBlockMotionEvent(motionEvent) || checkReactionsTouchEvent(motionEvent) || checkSpoilersMotionEvent(motionEvent, 0) || checkNameMotionEvent(motionEvent) || checkPhotoImageMotionEvent(motionEvent) || checkBotButtonMotionEvent(motionEvent) || checkPollButtonMotionEvent(motionEvent)) {
                return true;
            }
            return super.onTouchEvent(motionEvent);
        }

        public void cancelTouch() {
            if (this.touchCancelled) {
                return;
            }
            this.touchCancelled = true;
            MotionEvent motionEventObtain = MotionEvent.obtain(0L, 0L, 3, 0.0f, 0.0f, 0);
            dispatchInteractiveTouch(motionEventObtain);
            motionEventObtain.recycle();
        }

        @Override // android.view.ViewGroup, android.view.View
        public void dispatchDraw(Canvas canvas) {
            int iM29161;
            int iM29162;
            if (getMessageObject() == null || getMessageObject().overrideLinkColor < 0) {
                this.firstColor.set(this.avatarDrawable.getColor());
                this.secondColor.set(this.avatarDrawable.getColor2());
            } else {
                int i = getMessageObject().overrideLinkColor;
                if (i >= 14) {
                    MessagesController c0658M9942 = MessagesController.getInstance(this.chat.getCurrentAccount());
                    MessagesController.PeerColors c0660 = c0658M9942 != null ? c0658M9942.peerColors : null;
                    MessagesController.PeerColor c0688M11283 = c0660 != null ? c0660.getColor(i) : null;
                    if (c0688M11283 != null) {
                        int iM11380 = c0688M11283.getColor1();
                        iM29161 = getThemedColor(Theme.keys_avatar_background[AvatarDrawable.getPeerColorIndex(iM11380)]);
                        iM29162 = getThemedColor(Theme.keys_avatar_background2[AvatarDrawable.getPeerColorIndex(iM11380)]);
                    } else {
                        long j = i;
                        iM29161 = getThemedColor(Theme.keys_avatar_background[AvatarDrawable.getColorIndex(j)]);
                        iM29162 = getThemedColor(Theme.keys_avatar_background2[AvatarDrawable.getColorIndex(j)]);
                    }
                } else {
                    long j2 = i;
                    iM29161 = getThemedColor(Theme.keys_avatar_background[AvatarDrawable.getColorIndex(j2)]);
                    iM29162 = getThemedColor(Theme.keys_avatar_background2[AvatarDrawable.getColorIndex(j2)]);
                }
                this.avatarDrawable.setColor(this.firstColor.set(iM29161), this.secondColor.set(iM29162));
            }
            if (getAvatarImage() != null && getAvatarImage().getImageHeight() != 0.0f) {
                float paddingTopAnimated = getPaddingTopAnimated() + getLayoutHeight() + getTransitionParams().deltaBottom;
                if (!drawPinnedBottom()) {
                    paddingTopAnimated = Math.min(paddingTopAnimated, getMeasuredHeight() + getTransitionParams().deltaBottom);
                }
                if (!Float.isNaN(this.host.getAvatarClipBottom()) && this.host.getAvatarClipProgress() > 0.0f && getScaleY() > 0.0f) {
                    getLocationOnScreen(this.avatarLocation);
                    paddingTopAnimated = AndroidUtilities.lerp(paddingTopAnimated, Math.max(getPaddingTopAnimated() + AndroidUtilities.dp(48.0f), Math.min(paddingTopAnimated, (this.host.getAvatarClipBottom() - this.avatarLocation[1]) / getScaleY())), this.host.getAvatarClipProgress());
                }
                getAvatarImage().setImageCoords(getAvatarImage().getImageX(), paddingTopAnimated - AndroidUtilities.dp(44.0f), getAvatarImage().getImageWidth(), getAvatarImage().getImageHeight());
                getAvatarImage().setRoundRadius((int) (getAvatarImage().getImageHeight() / 2.0f));
                getAvatarImage().setVisible(this.host.getAvatarAlpha() > 0.0f, false);
                getAvatarImage().setAlpha(this.host.getAvatarAlpha());
                if (this.host.getAvatarAlpha() > 0.0f) {
                    getAvatarImage().draw(canvas);
                }
            }
            super.dispatchDraw(canvas);
        }

        @Override // android.view.View
        public void draw(Canvas canvas) {
            int i;
            float f;
            float f2;
            Host nw5Var = this.host;
            if (nw5Var.isClippingDisabled() || nw5Var.getRevealProgress() >= 1.0f || Float.isNaN(nw5Var.getClipTop()) || Float.isNaN(nw5Var.getClipBottom()) || getScaleY() <= 0.0f) {
                drawCellContent(canvas);
                return;
            }
            getLocationOnScreen(this.clipLocation);
            float scaleY = getScaleY();
            float f3 = nw5Var.getClipTop();
            int i2 = this.clipLocation[1];
            float f4 = (f3 - i2) / scaleY;
            float fMax = Math.max(f4, (nw5Var.getClipBottom() - i2) / scaleY);
            int i3 = this.clipLocation[1];
            float f5 = (-i3) / scaleY;
            float f6 = (((AndroidUtilities.displaySize.y + AndroidUtilities.statusBarHeight) + AndroidUtilities.navigationBarHeight) - i3) / scaleY;
            float f7 = -getWidth();
            float width = getWidth() * 2.0f;
            int iSave = canvas.save();
            canvas.clipRect(f7, f4, width, fMax);
            drawCellContent(canvas);
            canvas.restoreToCount(iSave);
            int i4 = (int) (nw5Var.getRevealProgress() * 255.0f);
            if (i4 > 0) {
                if (f4 > f5) {
                    i = i4;
                    f = f7;
                    f2 = width;
                    int iSaveLayerAlpha = canvas.saveLayerAlpha(f, f5, f2, f4, i);
                    canvas.clipRect(f, f5, f2, f4);
                    drawCellContent(canvas);
                    canvas.restoreToCount(iSaveLayerAlpha);
                } else {
                    i = i4;
                    f = f7;
                    f2 = width;
                }
                if (fMax < f6) {
                    int iSaveLayerAlpha2 = canvas.saveLayerAlpha(f, fMax, f2, f6, i);
                    canvas.clipRect(f, fMax, f2, f6);
                    drawCellContent(canvas);
                    canvas.restoreToCount(iSaveLayerAlpha2);
                }
            }
        }

        @Override
        public void onAttachedToWindow() {
            super.onAttachedToWindow();
            NotificationCenter.getInstance(this.chat.getCurrentAccount()).addObserver(this.transcriptionObserver, NotificationCenter.voiceTranscriptionUpdate);
        }

        @Override
        public void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            NotificationCenter.getInstance(this.chat.getCurrentAccount()).removeObserver(this.transcriptionObserver, NotificationCenter.voiceTranscriptionUpdate);
        }

        @Override
        public boolean onTouchEvent(MotionEvent motionEvent) {
            MessageMenuSelectionController cy5Var = this.host.getSelectionController();
            int actionMasked = motionEvent.getActionMasked();
            if (actionMasked == 0) {
                this.touchCancelled = false;
            }
            if (this.touchCancelled) {
                if (cy5Var != null) {
                    cy5Var.forwardTouch(motionEvent);
                }
                if (actionMasked == 1 || actionMasked == 3) {
                    this.touchCancelled = false;
                }
                return true;
            }
            boolean z = cy5Var != null && this.host.isSelectionEnabled() && checkTextSelectionAlways(motionEvent);
            boolean zM3460 = dispatchInteractiveTouch(motionEvent);
            if (!z || actionMasked != 0 || !hasOwnLongPressAction()) {
                return zM3460 || z;
            }
            cy5Var.cancelPendingSelection();
            return zM3460;
        }

        public final void drawAlbumCell(Canvas canvas, MessageObject.GroupedMessagePosition c0803) {
            int i = c0803.flags;
            boolean z = (i & 4) != 0;
            boolean z2 = (i & 8) != 0;
            if (this.host.isAlbumClipped()) {
                int paddingTop = (getPaddingTop() + getBackgroundDrawableTop()) - (z ? 0 : AndroidUtilities.dp(10.0f));
                int paddingTop2 = getPaddingTop() + getBackgroundDrawableBottom() + (z2 ? 0 : AndroidUtilities.dp(10.0f));
                canvas.save();
                canvas.clipRect(0, 0, getWidth(), getHeight());
                drawBackground(canvas, getBackgroundDrawableLeft(), paddingTop, getBackgroundDrawableRight(), paddingTop2, isPinnedTop(), isPinnedBottom(), false, 0);
                canvas.restore();
            } else {
                drawBackground(canvas, getBackgroundDrawableLeft(), getPaddingTop() + getBackgroundDrawableTop(), getBackgroundDrawableRight(), getBackgroundDrawableBottom() + getPaddingTop(), !z || isPinnedTop(), !z2 || isPinnedBottom(), false, 0);
            }
            super.draw(canvas);
            canvas.save();
            canvas.translate(0.0f, getPaddingTop());
            if (c0803.last) {
                drawTime(canvas, 1.0f, true);
            }
            if (c0803.minX == 0 && c0803.minY == 0 && isDrawNameLayout()) {
                drawNamesLayout(canvas, 1.0f);
            }
            if ((c0803.flags & captionFlag()) != 0 && getTransitionParams().wasDraw) {
                drawCaptionLayout(canvas, (c0803.flags & 1) == 0, 1.0f);
            }
            if (z2 && (c0803.flags & 1) != 0 && getTransitionParams().wasDraw) {
                drawReactionsLayout(canvas, 1.0f, null);
                drawCommentLayout(canvas, 1.0f);
            }
            canvas.restore();
        }

        public final void onTranscriptionUpdated(ChatActivity chatActivity, int i, int i2, Object[] objArr) {
            MessageObject messageObject = getMessageObject();
            if (i != NotificationCenter.voiceTranscriptionUpdate || messageObject == null || messageObject.messageOwner == null || objArr.length == 0) {
                return;
            }
            Object obj = objArr[0];
            if (obj instanceof MessageObject) {
                MessageObject c0799 = (MessageObject) obj;
                if (c0799.getId() == messageObject.getId() && c0799.getDialogId() == messageObject.getDialogId()) {
                    TLRPC.Message message = messageObject.messageOwner;
                    if (objArr.length > 2) {
                        Object obj2 = objArr[2];
                        if (obj2 instanceof String) {
                            message.voiceTranscription = (String) obj2;
                        }
                    }
                    if (objArr.length > 3) {
                        Object obj3 = objArr[3];
                        if (obj3 instanceof Boolean) {
                            message.voiceTranscriptionOpen = ((Boolean) obj3).booleanValue();
                        }
                    }
                    if (objArr.length > 4) {
                        Object obj4 = objArr[4];
                        if (obj4 instanceof Boolean) {
                            message.voiceTranscriptionFinal = ((Boolean) obj4).booleanValue();
                        }
                    }
                    this.host.refreshCell(this);
                }
            }
        }

        public final void drawCellContent(Canvas canvas) {
            Path path = this.host.getClipPath();
            int iSave = canvas.save();
            if (path != null) {
                canvas.clipPath(path);
            }
            MessageObject.GroupedMessagePosition currentPosition = getCurrentPosition();
            if (currentPosition == null) {
                super.draw(canvas);
            } else {
                drawAlbumCell(canvas, currentPosition);
            }
            canvas.restoreToCount(iSave);
        }
    }

