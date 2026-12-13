/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram recovery of nw5 refresh/layout callbacks. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;
import java.util.function.LongUnaryOperator;
import java.util.function.Predicate;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.ChatMessageTransitionParams;
import org.telegram.ui.Components.CubicBezierInterpolator;

/** Recovered cell refresh; animation duration and caption ownership belong to the main owner. */
final class MessageMenuCellRefresher {
    private final ChatActivity chat;
    private final LongUnaryOperator animationDuration;
    private final Predicate<MessageObject> hasTemporaryCaption;
    private ScrollView scrollView;

    MessageMenuCellRefresher(ChatActivity chat, LongUnaryOperator animationDuration,
                             Predicate<MessageObject> hasTemporaryCaption) {
        this.chat = chat;
        this.animationDuration = animationDuration;
        this.hasTemporaryCaption = hasTemporaryCaption;
    }

    void updateVisiblePart(ScrollView scroll, ChatMessageCell cell) {
        if (scroll == null || cell == null) return;
        scrollView = scroll;
        if (cell.getMessageObject().type != 5) {
            int height = cell.getHeight();
            cell.setParentBounds(-100000.0f, 100000);
            cell.setVisiblePart(0, height, height, 0.0f, cell.getY(), scroll.getWidth(),
                    scroll.getHeight(), -100000, 100000, 0);
            cell.invalidate();
        }
    }

    void refresh(ChatMessageCell cell, boolean updateChatRow) {
        MessageObject message = cell.getMessageObject();
        if (message == null) return;
        ChatMessageTransitionParams transition = cell.getTransitionParams();
        message.forceUpdate = true;
        cell.setMessageObject(message, cell.getCurrentMessagesGroup(), cell.isPinnedBottom(),
                cell.isPinnedTop(), cell.isFirstInChat());
        cell.requestLayout();
        cell.invalidate();
        if (transition.supportChangeAnimation()) {
            cell.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    cell.getViewTreeObserver().removeOnPreDrawListener(this);
                    if (!transition.animateChange()) return true;
                    transition.animateChange = true;
                    transition.animateChangeProgress = 0.0f;
                    ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 1.0f);
                    animator.setDuration(animationDuration.applyAsLong(250L));
                    animator.setInterpolator(CubicBezierInterpolator.DEFAULT);
                    animator.addUpdateListener(value -> {
                        transition.animateChangeProgress = (Float) value.getAnimatedValue();
                        cell.invalidate();
                    });
                    animator.addListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator ignored) {
                            transition.resetAnimation();
                            cell.invalidate();
                        }
                    });
                    animator.start();
                    return true;
                }
            });
        }
        boolean inside = false;
        View current = cell;
        while (current != null && scrollView != null) {
            if (current == scrollView) { inside = true; break; }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        if (inside) {
            cell.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    cell.getViewTreeObserver().removeOnPreDrawListener(this);
                    updateVisiblePart(scrollView, cell);
                    return true;
                }
            });
        }
        if (updateChatRow && inside && chat.chatAdapter != null) {
            if (cell.getPrimaryMessageObject() != null) message = cell.getPrimaryMessageObject();
            if (hasTemporaryCaption.test(message)) return;
            message.forceUpdate = true;
            chat.chatAdapter.updateRowWithMessageObject(message, false, false);
        }
    }
}
