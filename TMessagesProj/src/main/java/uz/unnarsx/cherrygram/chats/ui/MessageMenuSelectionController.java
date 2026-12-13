/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (cy5).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import java.util.function.Consumer;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.TextSelectionHelper;
import org.telegram.ui.Components.UndoView;

/** Selection overlay recovered independently of the main menu.
 * The owner supplies its run-after-menu-closed queue; it must not run copy feedback early.
 */
final class MessageMenuSelectionController {
    private final TextSelectionHelper.ChatListTextSelectionHelper helper;
    private final TextSelectionHelper.TextSelectionOverlay overlay;
    private final ScrollView scrollView;
    private final FrameLayout container;
    private final int[] screenLocation = new int[2];
    private boolean disposed;
    private Runnable selectionStarted;
    private final Runnable scrollFinished;
    private final ViewTreeObserver.OnScrollChangedListener scrollListener;

    MessageMenuSelectionController(ChatActivity chat, ScrollView scrollView, View content,
                                   Consumer<Runnable> runAfterMenuClosed) {
        this.scrollView = scrollView;
        helper = chat.createMessageMenuTextSelectionHelper();
        container = new FrameLayout(scrollView.getContext());
        container.setClipChildren(false);
        container.setClipToPadding(false);
        container.addView(content, new FrameLayout.LayoutParams(-1, -1));
        overlay = helper.getOverlayView(scrollView.getContext());
        overlay.setVisibility(View.GONE);
        container.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        helper.setParentView(container);
        helper.setCallback(new TextSelectionHelper.Callback() {
            @Override
            public void onStateChanged(boolean selected) {
                if (!selected || disposed) return;
                View cell = helper.getSelectedCell();
                if (cell != null && cell.getParent() != null) {
                    cell.getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (selectionStarted != null) selectionStarted.run();
            }

            @Override
            public void onTextCopied() {
                runAfterMenuClosed.accept(() -> {
                    chat.createUndoView();
                    UndoView undo = chat.getUndoView();
                    if (undo != null) undo.showWithAction(0L, UndoView.ACTION_TEXT_COPIED, null);
                });
                chat.closeMenu();
            }
        });
        scrollFinished = () -> {
            if (!disposed && helper.isInSelectionMode()) helper.stopScrolling();
        };
        scrollListener = new ViewTreeObserver.OnScrollChangedListener() {
            private int lastScrollY = Integer.MIN_VALUE;
            @Override
            public void onScrollChanged() {
                int y = scrollView.getScrollY();
                if (y == lastScrollY) return;
                lastScrollY = y;
                if (disposed || !helper.isInSelectionMode()) return;
                helper.onParentScrolled();
                AndroidUtilities.cancelRunOnUIThread(scrollFinished);
                AndroidUtilities.runOnUIThread(scrollFinished, 150L);
            }
        };
        scrollView.getViewTreeObserver().addOnScrollChangedListener(scrollListener);
    }

    TextSelectionHelper.ChatListTextSelectionHelper getHelper() { return helper; }
    FrameLayout getContainer() { return container; }
    void setOnSelectionStarted(Runnable callback) { selectionStarted = callback; }

    boolean checkSelectionTap(MotionEvent event) {
        if (disposed) return false;
        boolean selected = helper.isInSelectionMode();
        if (overlay.checkOnTap(event)) event.setAction(MotionEvent.ACTION_CANCEL);
        return selected;
    }

    void forwardTouch(MotionEvent event) {
        if (disposed || !overlay.isAttachedToWindow()) return;
        overlay.getLocationOnScreen(screenLocation);
        MotionEvent local = MotionEvent.obtain(event);
        try {
            local.setLocation(event.getRawX() - screenLocation[0], event.getRawY() - screenLocation[1]);
            overlay.onTouchEvent(local);
        } finally {
            local.recycle();
        }
    }

    void cancelPendingSelection() { helper.cancelTextSelectionRunnable(); }

    void dispose() {
        if (disposed) return;
        disposed = true;
        AndroidUtilities.cancelRunOnUIThread(scrollFinished);
        if (scrollView.getViewTreeObserver().isAlive()) {
            scrollView.getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
        }
        helper.clear(true);
        helper.cancelAllAnimators();
        selectionStarted = null;
    }
}
