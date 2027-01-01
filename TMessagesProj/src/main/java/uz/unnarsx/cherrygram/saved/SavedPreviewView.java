package uz.unnarsx.cherrygram.saved;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.radolyn.ayugram.AyuConfig;
import com.radolyn.ayugram.utils.AyuMessageUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

/** Preview bubble for the deleted-message appearance settings (AyuGram port). */
public class SavedPreviewView extends FrameLayout {

  private final TextView bubble;
  private final Theme.ResourcesProvider resourcesProvider;

  public SavedPreviewView(Context context, Theme.ResourcesProvider resourcesProvider) {
    super(context);
    this.resourcesProvider = resourcesProvider;
    setPadding(dp(16), dp(10), dp(16), dp(10));

    bubble = new TextView(context);
    bubble.setTextSize(16);
    bubble.setPadding(dp(12), dp(9), dp(12), dp(9));
    bubble.setBackground(
        Theme.createRoundRectDrawable(
            dp(14), Theme.getColor(Theme.key_chat_inBubble, resourcesProvider)));
    addView(
        bubble,
        new LayoutParams(
            LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
    refresh();
  }

  public void refresh() {
    bubble.setTextColor(Theme.getColor(Theme.key_chat_messageTextIn, resourcesProvider));
    var text = new SpannableStringBuilder(getString(R.string.X5SavedPreviewText));
    text.append("  ");
    var icon = AyuMessageUtils.getDeletedIcon();
    if (icon.length() > 0) {
      text.append(icon).append(" ");
    }
    var time =
        LocaleController.getInstance()
            .getFormatterDay()
            .format(System.currentTimeMillis());
    text.append(time);
    bubble.setText(text);
    bubble.setAlpha(AyuConfig.getSemiTransparentDeletedMessages() ? 0.7f : 1f);
    AndroidUtilities.updateViewVisibilityAnimated(this, true);
  }
}
