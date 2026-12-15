package uz.unnarsx.cherrygram.preferences.helpers;

import android.app.Activity;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.RequiresApi;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.misc.LogoOverlayView;
import static org.telegram.messenger.LocaleController.getString;

/** Live, transient edits of the existing status-bar logo; no simulated preview surface. */
@RequiresApi(api = Build.VERSION_CODES.P)
public final class LiveLogoEditor {
    private LiveLogoEditor() {}
    public static void show(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        CherrygramCoreConfig config = CherrygramCoreConfig.INSTANCE;
        int limitX = Math.max(1, Math.round(activity.getResources().getDisplayMetrics().widthPixels / activity.getResources().getDisplayMetrics().density));
        int limitY = Math.max(1, Math.round(AndroidUtilities.statusBarHeight / activity.getResources().getDisplayMetrics().density));
        int[] values = {Math.max(50, Math.min(150, config.getLogoScalePercent())), Math.max(-limitX, Math.min(limitX, config.getLogoOffsetX())), Math.max(-limitY, Math.min(limitY, config.getLogoOffsetY()))};
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = AndroidUtilities.dp(18);
        content.setPadding(padding, 0, padding, padding);
        TextView hint = label(activity, getString(R.string.X5_LogoHint));
        content.addView(hint);
        TextView sizeText = label(activity, "");
        content.addView(sizeText);
        SeekBar size = new SeekBar(activity);
        size.setMax(100);
        size.setProgress(values[0] - 50);
        content.addView(size);
        TextView position = label(activity, "");
        position.setGravity(Gravity.CENTER);
        content.addView(position);
        Runnable refresh = () -> {
            LogoOverlayView.constrainEditorValues(activity, values);
            sizeText.setText(getString(R.string.X5_LogoScale) + ": " + values[0] + "%");
            position.setText(getString(R.string.X5_LogoHorizontal) + ": " + values[1] + " dp\n" + getString(R.string.X5_LogoVertical) + ": " + values[2] + " dp");
            LogoOverlayView.preview(activity, values[0], values[1], values[2]);
        };
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) { values[0] = progress + 50; refresh.run(); }
            }
            public void onStartTrackingTouch(SeekBar seekBar) {}
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        // Explicit LTR rows preserve physical left/right positions for Arabic and English alike.
        for (int row = 0; row < 3; row++) {
            LinearLayout line = new LinearLayout(activity);
            line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            line.setGravity(Gravity.CENTER);
            for (int column = 0; column < 3; column++) {
                int dx = row == 1 ? column - 1 : 0;
                int dy = column == 1 ? row - 1 : 0;
                if (Math.abs(dx) + Math.abs(dy) == 1) {
                    String arrow = dx < 0 ? "←" : dx > 0 ? "→" : dy < 0 ? "↑" : "↓";
                    TextView button = label(activity, arrow);
                    button.setTextSize(25);
                    button.setGravity(Gravity.CENTER);
                    button.setContentDescription(getString(dx < 0 ? R.string.X5_LogoLeft : dx > 0 ? R.string.X5_LogoRight : dy < 0 ? R.string.X5_LogoUp : R.string.X5_LogoDown));
                    android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
                    background.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
                    background.setCornerRadius(AndroidUtilities.dp(8));
                    button.setBackground(background);
                    button.setOnClickListener(v -> {
                        values[1] += dx;
                        values[2] += dy;
                        refresh.run();
                    });
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(AndroidUtilities.dp(52), AndroidUtilities.dp(52));
                    params.setMargins(AndroidUtilities.dp(3), AndroidUtilities.dp(3), AndroidUtilities.dp(3), AndroidUtilities.dp(3));
                    line.addView(button, params);
                } else {
                    line.addView(new View(activity), new LinearLayout.LayoutParams(AndroidUtilities.dp(58), AndroidUtilities.dp(58)));
                }
            }
            content.addView(line);
        }
        TextView reset = label(activity, getString(R.string.X5_LogoReset));
        reset.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        reset.setPadding(0, padding, 0, padding);
        reset.setOnClickListener(v -> { values[0] = 100; values[1] = 0; values[2] = 0; size.setProgress(50); refresh.run(); });
        content.addView(reset);
        AlertDialog dialog = new AlertDialog.Builder(activity, fragment.getResourceProvider())
                .setTitle(getString(R.string.X5_LogoEditor))
                .setView(content)
                .setPositiveButton(getString(R.string.Save), (d, which) -> {
                    LogoOverlayView.constrainEditorValues(activity, values);
                    config.setLogoScalePercent(values[0]);
                    config.setLogoOffsetX(values[1]);
                    config.setLogoOffsetY(values[2]);
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .create();
        dialog.setOnDismissListener(d -> LogoOverlayView.finishPreview(activity, config.getCgBrandedScreenshots()));
        // Preview temporarily enables the renderer, never changes the user's enabled preference.
        // Saving size/position does not force-enable a logo the user had disabled.
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setDimAmount(0f);
        refresh.run();
        content.postDelayed(refresh, 100);
    }
    private static TextView label(Activity activity, String text) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return view;
    }
}
