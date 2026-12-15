package uz.unnarsx.cherrygram.preferences.helpers;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.misc.LogoOverlayView;
import static org.telegram.messenger.LocaleController.getString;

/** Settings-only drag surface: never captures touches over the live application. */
@RequiresApi(api = Build.VERSION_CODES.P)
public final class LogoPositionEditor {
    private LogoPositionEditor() {}

    public static void show(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        CherrygramCoreConfig config = CherrygramCoreConfig.INSTANCE;
        int[] state = {Math.max(25, Math.min(400, config.getLogoScalePercent())), config.getLogoOffsetX(), config.getLogoOffsetY()};
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(16);
        content.setPadding(pad, 0, pad, pad);
        TextView hint = label(activity, getString(R.string.X5_LogoHint));
        content.addView(hint);
        int screenW = activity.getWindow().getDecorView().getWidth();
        int screenH = activity.getWindow().getDecorView().getHeight();
        if (screenW <= 0 || screenH <= 0) return;
        RectF base = LogoOverlayView.getBaseLogoBounds(activity);
        if (base == null) {
            float side = AndroidUtilities.dp(18);
            base = new RectF((screenW - side) / 2f, AndroidUtilities.dp(12), (screenW + side) / 2f, AndroidUtilities.dp(12) + side);
            content.addView(label(activity, getString(R.string.X5_LogoApproximate)));
        }
        Preview preview = new Preview(activity, base, screenW, screenH, state);
        content.addView(preview, new LinearLayout.LayoutParams(-1, AndroidUtilities.dp(240)));
        TextView sizeLabel = label(activity, "");
        content.addView(sizeLabel);
        SeekBar size = new SeekBar(activity);
        size.setMax(375);
        size.setProgress(state[0] - 25);
        content.addView(size);
        float density = activity.getResources().getDisplayMetrics().density;
        int rangeX = Math.max(1, Math.round(screenW / density));
        int rangeY = Math.max(1, Math.round(screenH / density));
        TextView xLabel = label(activity, "");
        content.addView(xLabel);
        SeekBar xBar = new SeekBar(activity);
        xBar.setMax(rangeX * 2);
        xBar.setProgress(Math.max(0, Math.min(rangeX * 2, state[1] + rangeX)));
        content.addView(xBar);
        TextView yLabel = label(activity, "");
        content.addView(yLabel);
        SeekBar yBar = new SeekBar(activity);
        yBar.setMax(rangeY * 2);
        yBar.setProgress(Math.max(0, Math.min(rangeY * 2, state[2] + rangeY)));
        content.addView(yBar);
        Runnable refresh = () -> {
            sizeLabel.setText(getString(R.string.X5_LogoScale) + ": " + state[0] + "%");
            xLabel.setText(getString(R.string.X5_LogoHorizontal) + ": " + state[1] + " dp");
            yLabel.setText(getString(R.string.X5_LogoVertical) + ": " + state[2] + " dp");
            xBar.setProgress(Math.max(0, Math.min(rangeX * 2, state[1] + rangeX)));
            yBar.setProgress(Math.max(0, Math.min(rangeY * 2, state[2] + rangeY)));
            preview.invalidate();
        };
        preview.changed = refresh;
        size.setOnSeekBarChangeListener(listener(progress -> { state[0] = progress + 25; refresh.run(); }));
        xBar.setOnSeekBarChangeListener(listener(progress -> { state[1] = progress - rangeX; refresh.run(); }));
        yBar.setOnSeekBarChangeListener(listener(progress -> { state[2] = progress - rangeY; refresh.run(); }));
        TextView reset = label(activity, getString(R.string.X5_LogoReset));
        reset.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        reset.setPadding(0, pad, 0, pad);
        reset.setOnClickListener(v -> {
            state[0] = 100; state[1] = 0; state[2] = 0;
            size.setProgress(75);
            refresh.run();
        });
        content.addView(reset);
        refresh.run();
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(content);
        new AlertDialog.Builder(activity, fragment.getResourceProvider())
                .setTitle(getString(R.string.X5_LogoEditor))
                .setView(scroll)
                .setPositiveButton(getString(R.string.Save), (dialog, which) -> {
                    config.setLogoScalePercent(state[0]);
                    config.setLogoOffsetX(state[1]);
                    config.setLogoOffsetY(state[2]);
                    LogoOverlayView.apply(activity, config.getCgBrandedScreenshots());
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    private interface Change { void apply(int progress); }
    private static SeekBar.OnSeekBarChangeListener listener(Change action) {
        return new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) { if (fromUser) action.apply(progress); }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
        };
    }
    private static TextView label(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return view;
    }

    private static final class Preview extends View {
        private final RectF base;
        private final int screenW, screenH;
        private final int[] state;
        private final float density;
        private final Drawable logo;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float ratio = 1, originX, originY, downX, downY;
        private int initialX, initialY;
        Runnable changed;
        Preview(Context context, RectF base, int width, int height, int[] state) {
            super(context);
            this.base = new RectF(base); screenW = width; screenH = height; this.state = state;
            density = getResources().getDisplayMetrics().density;
            logo = ContextCompat.getDrawable(context, Theme.isCurrentThemeDay() ? R.drawable.cg_logo_notch : R.drawable.cg_logo_notch_white);
            setContentDescription(getString(R.string.X5_LogoHint));
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            ratio = Math.min((getWidth() - AndroidUtilities.dp(12)) / (float) screenW, (getHeight() - AndroidUtilities.dp(12)) / (float) screenH);
            originX = (getWidth() - screenW * ratio) / 2f;
            originY = (getHeight() - screenH * ratio) / 2f;
            canvas.save();
            canvas.translate(originX, originY);
            canvas.scale(ratio, ratio);
            paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            canvas.drawRect(0, 0, screenW, screenH, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f / ratio);
            paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            canvas.drawRect(0, 0, screenW, screenH, paint);
            paint.setStyle(Paint.Style.FILL);
            float scale = state[0] / 100f;
            int w = Math.min(screenW, Math.max(1, Math.round(base.width() * scale)));
            int h = Math.min(screenH, Math.max(1, Math.round(base.height() * scale)));
            int left = Math.max(0, Math.min(screenW - w, Math.round(base.left + (base.width() - w) / 2f + state[1] * density)));
            int top = Math.max(0, Math.min(screenH - h, Math.round(base.top + (base.height() - h) / 2f + state[2] * density)));
            if (logo != null) { logo.setBounds(left, top, left + w, top + h); logo.draw(canvas); }
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
            canvas.drawRect(left - 3f / ratio, top - 3f / ratio, left + w + 3f / ratio, top + h + 3f / ratio, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.restore();
        }
        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX(); downY = event.getY(); initialX = state[1]; initialY = state[2];
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float unit = Math.max(.001f, ratio * density);
                    int limitX = Math.round(screenW / density), limitY = Math.round(screenH / density);
                    state[1] = Math.max(-limitX, Math.min(limitX, initialX + Math.round((event.getX() - downX) / unit)));
                    state[2] = Math.max(-limitY, Math.min(limitY, initialY + Math.round((event.getY() - downY) / unit)));
                    if (changed != null) changed.run();
                    return true;
                case MotionEvent.ACTION_UP:
                    performClick();
                case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
            }
            return false;
        }
        @Override public boolean performClick() { super.performClick(); return true; }
    }
}
