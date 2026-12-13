/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of jw5 press/scale animation. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.os.Build;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.CubicBezierInterpolator;

/** Press animator extracted from the real owner's methods; policy remains with that owner. */
final class MessageMenuPressAnimator {
    private final BooleanSupplier enabled;
    private final ArrayList<ChatMessageCell> cells = new ArrayList<>();
    private ChatMessageCell selected;
    private ValueAnimator animator;
    private float progress;
    private float targetScale = 1.0f;
    private boolean heldForMenu;

    MessageMenuPressAnimator(BooleanSupplier enabled) { this.enabled = enabled; }

    private void animate(float target, long duration, Interpolator interpolator) {
        if (animator != null) animator.cancel();
        ArrayList<ChatMessageCell> snapshot = new ArrayList<>(cells);
        ChatMessageCell source = selected;
        ValueAnimator next = ValueAnimator.ofFloat(progress, target);
        animator = next;
        next.setDuration(duration);
        next.setInterpolator(interpolator);
        next.addUpdateListener(value -> {
            progress = (Float) value.getAnimatedValue();
            float scale = AndroidUtilities.lerp(1.0f, targetScale, progress);
            for (ChatMessageCell cell : snapshot) {
                cell.setScaleX(scale);
                cell.setScaleY(scale);
            }
            if (source != null && source.getParent() instanceof View) ((View) source.getParent()).invalidate();
        });
        next.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;
            @Override public void onAnimationCancel(Animator value) { cancelled = true; }
            @Override public void onAnimationEnd(Animator value) {
                if (cancelled) return;
                if (animator == value) animator = null;
                if (target == 0.0f && selected == source && !heldForMenu) reset();
            }
        });
        next.start();
    }

    void reset() {
        if (animator != null) { animator.cancel(); animator = null; }
        for (ChatMessageCell cell : cells) {
            cell.setScaleX(1.0f);
            cell.setScaleY(1.0f);
            if (Build.VERSION.SDK_INT >= 28) cell.resetPivot();
            else {
                cell.setPivotX(cell.getWidth() / 2.0f);
                cell.setPivotY(cell.getHeight() / 2.0f);
            }
        }
        if (selected != null && selected.getParent() instanceof View) ((View) selected.getParent()).invalidate();
        cells.clear();
        selected = null;
        progress = 0.0f;
        heldForMenu = false;
    }

    void activate(View view) {
        if (selected == null || !(view instanceof ChatMessageCell) || !cells.contains(view)) return;
        if (cells.size() > 1 || selected.getCurrentMessagesGroup() != null) {
            animate(0.0f, 200L, CubicBezierInterpolator.EASE_OUT);
        } else {
            heldForMenu = true;
            if (animator != null) { animator.cancel(); animator = null; }
        }
    }

    void release(View view) {
        if (selected != null && view instanceof ChatMessageCell && cells.contains(view)) {
            heldForMenu = false;
            animate(0.0f, 200L, CubicBezierInterpolator.EASE_OUT);
        }
    }

    void setPressed(View view, boolean pressed) {
        if (!pressed) {
            if (view instanceof ChatMessageCell && cells.contains(view) && !heldForMenu)
                animate(0.0f, 200L, CubicBezierInterpolator.EASE_OUT);
            return;
        }
        if (!enabled.getAsBoolean() || !(view instanceof ChatMessageCell)) return;
        ChatMessageCell cell = (ChatMessageCell) view;
        if (cell.getMessageObject() == null) return;
        MessageObject.GroupedMessages group = cell.getCurrentMessagesGroup();
        if (selected != cell) {
            reset();
            selected = cell;
            float left;
            float right;
            ViewParent parent = cell.getParent();
            if (group != null && parent instanceof ViewGroup) {
                ViewGroup container = (ViewGroup) parent;
                left = Float.MAX_VALUE;
                right = -Float.MAX_VALUE;
                float top = Float.MAX_VALUE;
                float bottom = -Float.MAX_VALUE;
                for (int i = 0; i < container.getChildCount(); i++) {
                    View child = container.getChildAt(i);
                    if (!(child instanceof ChatMessageCell)) continue;
                    ChatMessageCell other = (ChatMessageCell) child;
                    if (other.getCurrentMessagesGroup() != group || other.getCurrentPosition() == null) continue;
                    cells.add(other);
                    left = Math.min(left, other.getLeft() + other.getBackgroundDrawableLeft());
                    right = Math.max(right, other.getLeft() + other.getBackgroundDrawableRight());
                    int flags = other.getCurrentPosition().flags;
                    top = Math.min(top, other.getTop() + other.getPaddingTop() + other.getBackgroundDrawableTop()
                            - ((flags & 4) == 0 ? AndroidUtilities.dp(10.0f) : 0));
                    bottom = Math.max(bottom, other.getTop() + other.getPaddingTop() + other.getBackgroundDrawableBottom()
                            + ((flags & 8) == 0 ? AndroidUtilities.dp(10.0f) : 0));
                }
                for (ChatMessageCell other : cells) {
                    other.setPivotX((left + right) / 2.0f - other.getLeft());
                    other.setPivotY((top + bottom) / 2.0f - other.getTop());
                }
            } else {
                cells.add(cell);
                ImageReceiver image = cell.getPhotoImage();
                if (group != null && image != null && image.getImageWidth() > 0.0f
                        && !cell.getMessageObject().shouldDrawWithoutBackground()) {
                    left = image.getImageX();
                    right = image.getImageX2();
                } else {
                    left = cell.getBackgroundDrawableLeft();
                    right = cell.getBackgroundDrawableRight();
                }
                cell.setPivotX((left + right) / 2.0f);
                cell.setPivotY(cell.getHeight() / 2.0f);
            }
            float width = right - left;
            targetScale = width > 0.0f ? Math.max(0.7f, (width - AndroidUtilities.dp(15.0f)) / width) : 1.0f;
        }
        heldForMenu = false;
        animate(1.0f, 320 - ViewConfiguration.getTapTimeout(), new LinearInterpolator());
    }

    void applyScale(Canvas canvas, View view) {
        if (view instanceof ChatMessageCell && view.getScaleX() != 1.0f && cells.contains(view))
            canvas.scale(view.getScaleX(), view.getScaleY(), view.getX() + view.getPivotX(), view.getY() + view.getPivotY());
    }
}
