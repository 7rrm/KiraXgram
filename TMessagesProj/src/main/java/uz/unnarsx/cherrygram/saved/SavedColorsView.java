package uz.unnarsx.cherrygram.saved;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import com.radolyn.ayugram.utils.AyuMessageUtils;
import org.telegram.ui.ActionBar.Theme;

/** Row of color circles for the deleted-message icon color (AyuGram port). */
public class SavedColorsView extends LinearLayout {

  public interface Callback {
    void onColor(int index);
  }

  private final View[] circles = new View[8];
  private final int[] colors = new int[8];
  private final int strokeColor;

  public SavedColorsView(
      Context context, Theme.ResourcesProvider resourcesProvider, Callback callback) {
    super(context);
    setOrientation(HORIZONTAL);
    setGravity(Gravity.CENTER_HORIZONTAL);
    setPadding(dp(12), dp(10), dp(12), dp(12));

    colors[0] = Theme.getColor(Theme.key_chat_inTimeText, resourcesProvider);
    System.arraycopy(AyuMessageUtils.deletedColors, 0, colors, 1, 7);
    strokeColor = Theme.getColor(Theme.key_chat_messageTextIn, resourcesProvider);

    for (int i = 0; i < circles.length; i++) {
      final int index = i;
      View circle = new View(context);
      circle.setMinimumWidth(dp(36));
      circle.setMinimumHeight(dp(36));
      LayoutParams lp =
          new LayoutParams(dp(36), dp(36));
      lp.setMargins(dp(5), 0, dp(5), 0);
      circle.setLayoutParams(lp);
      circle.setOnClickListener(v -> callback.onColor(index));
      circles[i] = circle;
      addView(circle);
    }
  }

  public void refresh(int selected) {
    for (int i = 0; i < circles.length; i++) {
      GradientDrawable drawable = new GradientDrawable();
      drawable.setShape(GradientDrawable.OVAL);
      drawable.setColor(colors[i]);
      if (i == selected) {
        drawable.setStroke(dp(2.5f), strokeColor);
      }
      circles[i].setBackground(drawable);
    }
  }
}
