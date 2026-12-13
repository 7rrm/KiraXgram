/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of jw5 press/pivot lifecycle. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.CubicBezierInterpolator;

/** Group-aware long-press transform. Feature/entitlement decisions belong to the coordinator. */
final class MessageMenuPressController {
    private final ArrayList<ChatMessageCell> cells = new ArrayList<>();
    private ChatMessageCell source;
    private ValueAnimator animator;
    private float progress;
    private float targetScale = 1;
    private boolean held;

    boolean contains(View view) { return cells.contains(view); }
    boolean isHeld() { return held; }
    void activate(View view) {
        if (source == null || !cells.contains(view)) return;
        if (cells.size() > 1 || source.getCurrentMessagesGroup() != null) {
            animate(0, 200, CubicBezierInterpolator.EASE_OUT);
        } else {
            held = true;
            cancel();
        }
    }

    void setPressed(View view, boolean pressed, boolean allowed) {
        if (!(view instanceof ChatMessageCell)) return;
        ChatMessageCell cell = (ChatMessageCell) view;
        if (!pressed) {
            if (cells.contains(cell) && !held) animate(0, 200, CubicBezierInterpolator.EASE_OUT);
            return;
        }
        if (!allowed || cell.getMessageObject() == null) return;
        if (source != cell) {
            reset();
            source = cell;
            MessageObject.GroupedMessages group = cell.getCurrentMessagesGroup();
            float left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
            float top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
            if (group != null && cell.getParent() instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) cell.getParent();
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View child = parent.getChildAt(i);
                    if (!(child instanceof ChatMessageCell)) continue;
                    ChatMessageCell sibling = (ChatMessageCell) child;
                    if (sibling.getCurrentMessagesGroup() != group || sibling.getCurrentPosition() == null) continue;
                    cells.add(sibling);
                    left = Math.min(left, sibling.getLeft() + sibling.getBackgroundDrawableLeft());
                    right = Math.max(right, sibling.getLeft() + sibling.getBackgroundDrawableRight());
                    int flags = sibling.getCurrentPosition().flags;
                    top = Math.min(top, sibling.getTop() + sibling.getPaddingTop() + sibling.getBackgroundDrawableTop()
                            - ((flags & 4) == 0 ? AndroidUtilities.dp(10) : 0));
                    bottom = Math.max(bottom, sibling.getTop() + sibling.getPaddingTop() + sibling.getBackgroundDrawableBottom()
                            + ((flags & 8) == 0 ? AndroidUtilities.dp(10) : 0));
                }
                for (ChatMessageCell sibling : cells) {
                    sibling.setPivotX((left + right) / 2 - sibling.getLeft());
                    sibling.setPivotY((top + bottom) / 2 - sibling.getTop());
                }
            }
            // Detached or incompletely laid-out groups must not retain infinite bounds.
            if (cells.isEmpty()) {
                cells.add(cell);
                left = cell.getBackgroundDrawableLeft();
                right = cell.getBackgroundDrawableRight();
                if (group != null && !cell.getMessageObject().isDocument() && cell.getPhotoImage() != null
                        && cell.getPhotoImage().getImageWidth() > 0) {
                    left = cell.getPhotoImage().getImageX();
                    right = cell.getPhotoImage().getImageX2();
                }
                cell.setPivotX((left + right) / 2);
                cell.setPivotY(cell.getHeight() / 2f);
            }
            float width = right - left;
            targetScale = width > 0 ? Math.max(.7f, (width - AndroidUtilities.dp(15)) / width) : 1;
        }
        held = false;
        animate(1, Math.max(0, 320 - ViewConfiguration.getTapTimeout()), new LinearInterpolator());
    }

    void release(View view) {
        if (source != null && cells.contains(view)) {
            held = false;
            animate(0, 200, CubicBezierInterpolator.EASE_OUT);
        }
    }

    void reset() {
        cancel();
        for (ChatMessageCell cell : cells) {
            cell.setScaleX(1);
            cell.setScaleY(1);
            if (Build.VERSION.SDK_INT >= 28) cell.resetPivot();
            else {
                cell.setPivotX(cell.getWidth() / 2f);
                cell.setPivotY(cell.getHeight() / 2f);
            }
        }
        invalidateParent(source);
        cells.clear();
        source = null;
        progress = 0;
        held = false;
    }

    private void cancel() {
        if (animator == null) return;
        animator.removeAllListeners();
        animator.cancel();
        animator = null;
    }

    private void animate(float target, long duration, Interpolator interpolator) {
        cancel();
        ChatMessageCell captured = source;
        ArrayList<ChatMessageCell> capturedCells = new ArrayList<>(cells);
        ValueAnimator next = ValueAnimator.ofFloat(progress, target);
        animator = next;
        next.setDuration(duration);
        next.setInterpolator(interpolator);
        next.addUpdateListener(value -> {
            progress = (float) value.getAnimatedValue();
            float scale = 1 + (targetScale - 1) * progress;
            for (ChatMessageCell cell : capturedCells) {
                cell.setScaleX(scale);
                cell.setScaleY(scale);
            }
            invalidateParent(captured);
        });
        next.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (animator != next) return;
                animator = null;
                if (target == 0 && source == captured && !held) reset();
            }
        });
        next.start();
    }

    private static void invalidateParent(View view) {
        if (view != null && view.getParent() instanceof View) ((View) view.getParent()).invalidate();
    }
}
