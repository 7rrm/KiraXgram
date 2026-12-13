/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of APK MessageMenuScrollView. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageReceiver;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.ReactionsContainerLayout;

/** Scroll container, outside-tap dismissal and top fade used by the main menu. */
public final class MessageMenuScrollView {
    private ReactionsContainerLayout reactions;
    private ActionBarPopupWindow.ActionBarPopupWindowLayout popup;
    private MessageMenuAlbumView album;
    private ChatMessageCell cell;
    private boolean freezeGradient;
    private float menuProgress = 1.0f;
    private final Rect hitRect = new Rect();
    private final int[] location = new int[2];

    public void setReactions(ReactionsContainerLayout reactions) { this.reactions = reactions; }
    public void setPopup(ActionBarPopupWindow.ActionBarPopupWindowLayout popup) { this.popup = popup; }
    public void setAlbum(MessageMenuAlbumView album) { this.album = album; }
    public void setCell(ChatMessageCell cell) { this.cell = cell; }
    public void setFreezeGradient(boolean freeze) { freezeGradient = freeze; }
    public void setMenuProgress(float progress) { menuProgress = progress; }

    private static void closeMenu(ChatActivity chat) {
        if (chat.scrimPopupWindow != null) chat.closeMenu();
    }

    private boolean containsAlbum(float x, float y) {
        return album != null && album.getGlobalVisibleRect(hitRect) && hitRect.contains((int) x, (int) y)
                && album.containsScreenPoint(x, y);
    }

    private boolean containsReactions(float x, float y) {
        if (reactions == null) return false;
        reactions.getLocationOnScreen(location);
        return x >= location[0] && x <= location[0] + reactions.getWidth()
                && y >= location[1] && y <= location[1] + reactions.getHeight();
    }

    private boolean containsMessage(float x, float y) {
        if (containsAlbum(x, y)) return true;
        if (cell == null || cell.getMessageObject() == null) return false;
        cell.getLocationOnScreen(location);
        ImageReceiver image = cell.getPhotoImage();
        float left, right;
        if (cell.getMessageObject().shouldDrawWithoutBackground() && image != null && image.getImageWidth() > 0.0f) {
            left = image.getImageX();
            right = image.getImageX2();
        } else {
            left = cell.getBackgroundDrawableLeft();
            right = cell.getBackgroundDrawableRight();
        }
        int pad = AndroidUtilities.dp(3.0f);
        return x >= location[0] + left - pad && x <= location[0] + right + pad
                && y >= location[1] + pad && y <= location[1] + cell.getHeight();
    }

    private boolean containsPopup(float x, float y) {
        if (popup == null) return false;
        if (popup.getLinearLayout().getGlobalVisibleRect(hitRect) && hitRect.contains((int) x, (int) y)) return true;
        return popup.getSwipeBack() != null && popup.getSwipeBack().getGlobalVisibleRect(hitRect)
                && hitRect.contains((int) x, (int) y);
    }

    public void scrollToMessage(ScrollView scroll, View message) {
        scroll.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                // getTop() is relative to the immediate stack, not to the scroll
                // content. Text-selection wraps that stack in another FrameLayout.
                // Resolve the full descendant rectangle before choosing the viewport.
                Rect bounds = new Rect();
                message.getDrawingRect(bounds);
                scroll.offsetDescendantRectToMyCoords(message, bounds);
                View content = scroll.getChildAt(0);
                int contentHeight = content == null ? 0 : content.getHeight();
                int target = MessageMenuScrollMath.initialScroll(bounds.top, bounds.height(),
                        scroll.getHeight(), contentHeight, AndroidUtilities.dp(12));
                scroll.scrollTo(0, target);
                scroll.getViewTreeObserver().removeOnGlobalLayoutListener(this);
            }
        });
    }

    public ScrollView create(ChatActivity chat) { return new MenuScroll(chat.getContext(), chat); }

    private final class MenuScroll extends ScrollView {
        private final ChatActivity chat;
        private final Paint fade = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int fadeHeight = AndroidUtilities.dp(150.0f);
        private final int slop = AndroidUtilities.dp(8.0f);
        private final GestureDetector detector;
        private float alpha, downX, downY;
        private boolean moved, downInside;

        MenuScroll(Context context, ChatActivity chat) {
            super(context);
            this.chat = chat;
            fade.setShader(new LinearGradient(0.0f, 0.0f, 0.0f, fadeHeight,
                    new int[]{-587202560, -2013265920, 855638016, 285212672, 0},
                    new float[]{0.0f, 0.25f, 0.55f, 0.8f, 1.0f}, Shader.TileMode.CLAMP));
            detector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onSingleTapUp(MotionEvent event) {
                    if (!containsPopup(event.getRawX(), event.getRawY()) && !containsMessage(event.getRawX(), event.getRawY()))
                        closeMenu(MenuScroll.this.chat);
                    return super.onSingleTapUp(event);
                }
            });
        }

        @Override public void draw(Canvas canvas) {
            super.draw(canvas);
            canvas.save();
            canvas.translate(0.0f, getScrollY());
            float target = freezeGradient ? alpha : MessageMenuScrollMath.targetAlpha(getScrollY(),
                    AndroidUtilities.dp(125.0f), AndroidUtilities.dp(200.0f));
            alpha = MessageMenuScrollMath.approach(alpha, target);
            fade.setAlpha(MessageMenuScrollMath.paintAlpha(alpha, menuProgress));
            canvas.drawRect(0.0f, 0.0f, getWidth(), fadeHeight, fade);
            canvas.restore();
            if (Math.abs(target - alpha) > 1.0f) invalidate();
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            float x = event.getRawX(), y = event.getRawY();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = x;
                    downY = y;
                    moved = false;
                    if (containsReactions(x, y)) { downInside = true; return false; }
                    downInside = containsPopup(x, y) || containsMessage(x, y);
                    break;
                case MotionEvent.ACTION_UP:
                    if (!moved && !downInside) closeMenu(chat);
                    downInside = false;
                    moved = false;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(x - downX) > slop || Math.abs(y - downY) > slop) moved = true;
                    break;
                case MotionEvent.ACTION_CANCEL:
                    downInside = false;
                    moved = false;
                    break;
            }
            return super.onInterceptTouchEvent(event);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            detector.onTouchEvent(event);
            return super.onTouchEvent(event);
        }
    }
}
