/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of main jw5 m485/m509. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.widget.ScrollView;
import java.util.function.DoubleConsumer;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Cells.ChatMessageCell;

/** Applies one main-menu animation frame; timing/lifecycle remain with the main helper. */
final class MessageMenuTransitionFrame {
    static final class State {
        float x, y, reveal, copyAlpha, menu, reactions, blur;
    }
    private static final Rect EMPTY = new Rect();
    private final State state = new State();
    private final View message;
    private final View popup;
    private final View reactions;
    private final MessageMenuCloneOwner owner;
    private final MessageMenuScrollView menuScroll;
    private final ScrollView scroll;
    private final View chatList;
    private final Runnable invalidateChat;
    private final DoubleConsumer applyWindowBlur;
    private final Paint layerPaint = new Paint();
    private final Rect clipRect = new Rect();
    private final RectF clipBounds = new RectF();
    private final Path path = new Path();
    private final float[] radii = new float[8];
    private final int[] screen = new int[2];
    private MessageMenuTransitionMath.Result geometry;
    private MessageMenuVideoHandoff video;
    private View bottomView;
    private float menuOffset, reactionsOffset, chatListPadding;
    private boolean alignRight, animateAvatar, clipActive;
    private int lastBlur = -1;

    MessageMenuTransitionFrame(View message, View popup, View reactions, MessageMenuCloneOwner owner,
            MessageMenuScrollView menuScroll, ScrollView scroll, View chatList,
            Runnable invalidateChat, DoubleConsumer applyWindowBlur) {
        this.message = message;
        this.popup = popup;
        this.reactions = reactions;
        this.owner = owner;
        this.menuScroll = menuScroll;
        this.scroll = scroll;
        this.chatList = chatList;
        this.invalidateChat = invalidateChat;
        this.applyWindowBlur = applyWindowBlur;
    }

    void setGeometry(MessageMenuTransitionMath.Result geometry) { this.geometry = geometry; }
    void setVideo(MessageMenuVideoHandoff video) { this.video = video; }
    void setBottomView(View bottomView) { this.bottomView = bottomView; }
    void setLayout(boolean alignRight, boolean animateAvatar, float chatListPadding) {
        this.alignRight = alignRight;
        this.animateAvatar = animateAvatar;
        this.chatListPadding = chatListPadding;
    }
    void setOffsets(float menuOffset, float reactionsOffset) {
        this.menuOffset = menuOffset;
        this.reactionsOffset = reactionsOffset;
    }
    State snapshot() {
        State copy = new State();
        copy.x=state.x;copy.y=state.y;copy.reveal=state.reveal;copy.copyAlpha=state.copyAlpha;
        copy.menu=state.menu;copy.reactions=state.reactions;copy.blur=state.blur;
        return copy;
    }
    Rect getClipRect() { return clipRect; }
    boolean isClipActive() { return clipActive; }

    void apply(float x, float y, float reveal, float copyAlpha, float menu, float reaction, float blur) {
        state.x=x;state.y=y;state.reveal=reveal;state.copyAlpha=copyAlpha;
        state.menu=menu;state.reactions=reaction;state.blur=blur;
        if (message != null) {
            float closing = 1.0f - clamp(reveal);
            float scale = lerp(1.0f, geometry == null ? 1.0f : geometry.scale, closing);
            message.setTranslationX(x);
            message.setTranslationY(y);
            message.setScaleX(scale);
            message.setScaleY(scale);
            message.setAlpha(clamp(copyAlpha));
            clipActive = geometry != null && geometry.clip && closing > 0.0f;
            if (clipActive) {
                float left = geometry.left * closing;
                float top = geometry.top * closing;
                float right = message.getWidth() + (geometry.right - message.getWidth()) * closing;
                float bottom = message.getHeight() + (geometry.bottom - message.getHeight()) * closing;
                clipRect.set((int) left, (int) top, (int) Math.max(left,right), (int) Math.max(top,bottom));
                for (int i=0;i<4;i++) radii[2*i]=radii[2*i+1]=geometry.radii[i]*closing;
                clipBounds.set(left,top,Math.max(left,right),Math.max(top,bottom));
                path.rewind();
                path.addRoundRect(clipBounds,radii,Path.Direction.CW);
            }
            boolean cellClip = message instanceof ChatMessageCell && owner != null;
            Path ownerPath = clipActive ? path : null;
            if (cellClip && (clipActive || owner.getClipPath() != null)) {
                owner.setClipState(ownerPath,owner.isClippingDisabled(),owner.isAlbumClipped(),
                        owner.getClipTop(),owner.getClipBottom(),owner.getRevealProgress());
                message.invalidate();
            }
            float extraAlpha = clamp(blur / (1.0f/3.0f));
            boolean hardware = message.getLayerType() == View.LAYER_TYPE_HARDWARE;
            boolean hidden;
            if (hardware) {
                layerPaint.setAlpha((int) (255.0f * extraAlpha));
                message.setLayerPaint(layerPaint);
                hidden = extraAlpha <= 0.0f;
            } else hidden = extraAlpha < 0.5f;
            message.setClipBounds(hidden ? EMPTY : clipActive && !cellClip ? clipRect : null);
            if (video != null) {
                video.setProgressAlpha(hidden ? 0.0f : clamp(copyAlpha) * (hardware ? extraAlpha : 1.0f));
                video.updateLayoutIfTracking();
            }
            if (owner != null && animateAvatar) {
                float avatar = clamp(reveal / 0.3f);
                if (avatar != owner.getAvatarAlpha()) {
                    owner.setAvatarState(avatar,owner.getAvatarClipBottom(),owner.getAvatarClipProgress());
                    if (message instanceof ChatMessageCell) {
                        ChatMessageCell cell=(ChatMessageCell) message;
                        if (cell.getAvatarImage()!=null) {
                            cell.getAvatarImage().setVisible(avatar>0.0f,false);
                            cell.getAvatarImage().setAlpha(avatar);
                            cell.invalidate();
                        }
                    }
                }
            }
            if (owner != null && chatList != null) {
                chatList.getLocationOnScreen(screen);
                float bottom=screen[1]+chatList.getMeasuredHeight()-chatList.getPaddingBottom();
                if (bottom!=owner.getAvatarClipBottom() || closing!=owner.getAvatarClipProgress()) {
                    owner.setAvatarState(owner.getAvatarAlpha(),bottom,closing);
                    message.invalidate();
                }
                float previous=owner.getRevealProgress();
                float progress=MessageMenuTransitionMath.smooth((blur-1.0f/3.0f)/(2.0f/3.0f));
                owner.setClipState(owner.getClipPath(),owner.isClippingDisabled(),owner.isAlbumClipped(),
                        screen[1]+chatListPadding,bottom,progress);
                if (progress<1.0f || previous<1.0f) message.invalidate();
            }
        }
        if (popup != null) {
            float scale=lerp(0.45f,1.0f,menu);
            popup.setPivotX(alignRight ? popup.getWidth() : 0.0f);
            popup.setPivotY(0.0f);
            popup.setScaleX(scale);popup.setScaleY(scale);
            popup.setAlpha(clamp(menu*2.2f));
            popup.setTranslationX(x);popup.setTranslationY(y+menuOffset);
        }
        if (reactions != null) {
            float scale=lerp(0.4f,1.0f,reaction);
            reactions.setPivotX(alignRight ? reactions.getWidth() : 0.0f);
            reactions.setPivotY(reactions.getHeight());
            reactions.setScaleX(scale);reactions.setScaleY(scale);
            reactions.setAlpha(clamp(reaction*2.2f));
            reactions.setTranslationX(x);reactions.setTranslationY(y+reactionsOffset);
        }
        if (menuScroll!=null && scroll!=null) {
            menuScroll.setMenuProgress(clamp(menu));
            scroll.invalidate();
        }
        if (bottomView!=null) bottomView.setAlpha(clamp((menu-0.6f)/0.4f));
        invalidateChat.run();
        int quantized=Math.round(clamp(blur)*100.0f);
        if (quantized!=lastBlur) {
            lastBlur=quantized;
            applyWindowBlur.accept(quantized/100.0f);
        }
    }
    private static float clamp(float v) { return MessageMenuTransitionMath.clamp(v); }
    private static float lerp(float a,float b,float t) { return AndroidUtilities.lerp(a,b,t); }
}
