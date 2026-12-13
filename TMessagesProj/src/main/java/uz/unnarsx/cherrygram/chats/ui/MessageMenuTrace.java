/* KiraXgram temporary device diagnostics. GPL v3 or later. See LICENSE. */
package uz.unnarsx.cherrygram.chats.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.WeakHashMap;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout;

/** Geometry only: never reads text, message/account IDs, usernames, or URLs.
 * Temporary diagnostic build: every message menu offers a local report after closing.
 * No network I/O, disk logging, or automatic clipboard access.
 */
public final class MessageMenuTrace {
    private static final WeakHashMap<View, MessageMenuTrace> ACTIVE = new WeakHashMap<>();
    private final WeakReference<Activity> activity;
    private final WeakReference<ActionBarPopupWindowLayout> panel;
    private final StringBuilder report = new StringBuilder("KiraXgram MENU TRACE v1\n");
    private final long started = SystemClock.uptimeMillis();
    private WeakReference<View> root = new WeakReference<>(null);
    private boolean offered, attached;
    private int nodes;

    public MessageMenuTrace(Activity activity, ActionBarPopupWindowLayout menu, boolean ios, int type) {
        this.activity = new WeakReference<>(activity);
        panel = new WeakReference<>(menu);
        ACTIVE.put(menu, this);
        line("mode=" + (ios ? "iOS" : "standard") + " messageType=" + type
                + " sdk=" + android.os.Build.VERSION.SDK_INT);
        event("panel-created");
    }

    public static void mark(View menu, String stage) {
        MessageMenuTrace trace = ACTIVE.get(menu);
        if (trace != null) trace.event(stage);
    }

    private void line(String value) {
        if (report.length() < 48000) report.append(value).append('\n');
    }

    public void event(String stage) {
        line("+" + (SystemClock.uptimeMillis() - started) + "ms " + stage);
    }

    public void bind(View view) {
        root = new WeakReference<>(view);
        event("root-bound");
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { attached = true; event("root-attached"); }
            @Override public void onViewDetachedFromWindow(View v) {
                event("root-detached");
                v.removeOnAttachStateChangeListener(this);
                AndroidUtilities.runOnUIThread(() -> offer(), 450);
            }
        });
        view.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                if (view.getViewTreeObserver().isAlive()) view.getViewTreeObserver().removeOnPreDrawListener(this);
                snapshot("first-pre-draw", false);
                return true;
            }
        });
        AndroidUtilities.runOnUIThread(() -> {
            if (!attached && !offered) {
                snapshot("not-attached-after-5s", true);
                offer();
            }
        }, 5000);
    }

    public void shown() {
        event("showAtLocation-returned");
        AndroidUtilities.runOnUIThread(() -> snapshot("shown+350ms", false), 350);
        AndroidUtilities.runOnUIThread(() -> {
            if (offered) return;
            snapshot("shown+1400ms", true);
            Activity a = activity.get();
            if (a != null && !a.isFinishing()) Toast.makeText(a,
                    "تم تسجيل تتبّع القائمة — أغلقها لنسخ التقرير", Toast.LENGTH_LONG).show();
        }, 1400);
    }

    private void snapshot(String stage, boolean full) {
        event(stage);
        View r = root.get();
        ActionBarPopupWindowLayout p = panel.get();
        if (r == null || p == null) { line("root-or-panel-released"); return; }
        line("ROOT " + describe(r));
        line("PANEL " + describe(p));
        line("items=" + p.getItemsCount() + " linearChildren=" + p.getLinearLayout().getChildCount()
                + " backScale=" + f(p.getBackScaleX()) + "," + f(p.getBackScaleY())
                + " backAlpha=" + p.getBackAlpha());
        if (p.getParent() instanceof MessageMenuPopupContainer) {
            RectF b = new RectF();
            ((MessageMenuPopupContainer) p.getParent()).getMaterialBounds(b);
            line("materialBounds=" + b.toShortString() + " empty=" + b.isEmpty());
        }
        View ancestor = p;
        for (int i = 0; ancestor != null && i < 12; i++) {
            line("ANCESTOR[" + i + "] " + describe(ancestor));
            ancestor = ancestor.getParent() instanceof View ? (View) ancestor.getParent() : null;
        }
        if (full) { nodes = 0; tree(r, 0); }
    }

    private static String f(float n) { return String.format(Locale.US, "%.2f", n); }

    private static String describe(View v) {
        int[] xy = new int[2]; v.getLocationOnScreen(xy);
        Rect global = new Rect(); boolean visible = v.getGlobalVisibleRect(global);
        String s = v.getClass().getSimpleName() + " measured=" + v.getMeasuredWidth() + "x" + v.getMeasuredHeight()
                + " size=" + v.getWidth() + "x" + v.getHeight()
                + " xy=" + xy[0] + "," + xy[1] + " vis=" + v.getVisibility()
                + " shown=" + v.isShown() + " attached=" + v.isAttachedToWindow()
                + " alpha=" + f(v.getAlpha()) + " scale=" + f(v.getScaleX()) + "," + f(v.getScaleY())
                + " translation=" + f(v.getTranslationX()) + "," + f(v.getTranslationY())
                + " layer=" + v.getLayerType() + " visibleRect=" + visible + ":" + global.toShortString()
                + " clipBounds=" + (v.getClipBounds() == null ? "null" : v.getClipBounds().toShortString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            s += " children=" + g.getChildCount() + " clipChildren=" + g.getClipChildren()
                    + " clipPadding=" + g.getClipToPadding();
        }
        if (v instanceof ScrollView) s += " scrollY=" + v.getScrollY();
        return s;
    }

    private void tree(View v, int depth) {
        if (depth > 9 || nodes++ >= 100) return;
        line("TREE depth=" + depth + " " + describe(v));
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount() && nodes < 100; i++) tree(g.getChildAt(i), depth + 1);
        }
    }

    private void offer() {
        if (offered) return;
        Activity a = activity.get();
        if (a == null || a.isFinishing() || a.isDestroyed()) return;
        offered = true;
        String text = report.toString();
        TextView content = new TextView(a);
        content.setText(text); content.setTextSize(11); content.setTextIsSelectable(true);
        int pad = AndroidUtilities.dp(16); content.setPadding(pad, pad, pad, pad);
        ScrollView scroll = new ScrollView(a); scroll.addView(content);
        try {
            new AlertDialog.Builder(a).setTitle("تقرير تتبّع قائمة الرسائل")
                    .setView(scroll)
                    .setPositiveButton("نسخ التقرير", (dialog, which) -> {
                        ClipboardManager cb = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("KiraXgram menu trace", text));
                    }).setNegativeButton("إغلاق", null).show();
        } catch (android.view.WindowManager.BadTokenException ignored) { }
    }
}
