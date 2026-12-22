package uz.unnarsx.cherrygram.saved;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

/** Inline palette adapted from GlassgramSettingsActivity.getColorsView, pinned 748043c9. */
public final class SavedColors extends View {
  private static final int[] COLORS = {
    0, 0xffff0000, 0xffdc2b2b, 0xffdb2777, 0xffc026d3, 0xff9333ea, 0xff4f46e5, 0xff2563eb
  };
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int account;
  private final Runnable changed;
  private final Theme.ResourcesProvider resources;

  public SavedColors(
      Context context, int account, Theme.ResourcesProvider resources, Runnable changed) {
    super(context);
    this.account = account;
    this.resources = resources;
    this.changed = changed;
    setFocusable(true);
    setContentDescription(LocaleController.getString(R.string.X5SavedMarkColor));
  }

  @Override
  protected void onMeasure(int width, int height) {
    super.onMeasure(
        width, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(64), MeasureSpec.EXACTLY));
  }

  private float step() {
    return (getWidth() - AndroidUtilities.dp(32)) / (float) COLORS.length;
  }

  @Override
  protected void onDraw(Canvas canvas) {
    float step = step(),
        radius = Math.min(step / 2 - AndroidUtilities.dp(4), AndroidUtilities.dp(19));
    for (int i = 0; i < COLORS.length; i++) {
      float x = AndroidUtilities.dp(16) + step * i + step / 2, y = getHeight() / 2f;
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(
          COLORS[i] == 0
              ? Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resources)
              : COLORS[i]);
      boolean selected = SavedConfig.color(account) == COLORS[i];
      canvas.drawCircle(
          x, y, selected ? Math.max(1, radius - AndroidUtilities.dp(6)) : radius, paint);
      if (selected) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(AndroidUtilities.dp(2.5f));
        canvas.drawCircle(x, y, radius - AndroidUtilities.dp(1.25f), paint);
      }
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    if (!SavedConfig.active(account)) return false;
    if (event.getAction() == MotionEvent.ACTION_DOWN) return true;
    if (event.getAction() == MotionEvent.ACTION_UP) {
      int index = (int) ((event.getX() - AndroidUtilities.dp(16)) / step());
      if (index >= 0 && index < COLORS.length) {
        SavedConfig.color(account, COLORS[index]);
        performClick();
        invalidate();
        changed.run();
      }
      return true;
    }
    return event.getAction() == MotionEvent.ACTION_MOVE;
  }

  @Override
  public boolean performClick() {
    super.performClick();
    return true;
  }
}
