package uz.unnarsx.cherrygram.saved;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import androidx.core.content.ContextCompat;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ColoredImageSpan;

public final class SavedAppearance {
  /** Set while the separate deleted-messages page is shown: every message there is
   * deleted by definition, so the optional dimming must not fade the whole page. */
  public static volatile boolean suppressDim;

  private SavedAppearance() {}

  public static boolean bubble(MessageObject m, MessageObject.GroupedMessages group) {
    if (!SavedArchive.show(m)) return false;
    if (group != null && group.messages.size() > 1)
      for (MessageObject item : group.messages) if (!SavedArchive.show(item)) return false;
    return true;
  }

  public static boolean dim(MessageObject m, MessageObject.GroupedMessages group) {
    return !suppressDim && bubble(m, group) && SavedConfig.selected(m.currentAccount, SavedConfig.DIM);
  }

  /** Returns extra span width not accounted for by Paint.measureText. */
  public static int append(
      SpannableStringBuilder time, MessageObject m, MessageObject.GroupedMessages group) {
    if (!bubble(m, group)) return 0;
    int a = m.currentAccount, color = SavedConfig.color(a);
    SpannableStringBuilder prefix = new SpannableStringBuilder();
    int width = 0;
    if (SavedConfig.selected(a, SavedConfig.ICON)) {
      prefix.append("d ");
      ColoredImageSpan span = new ColoredImageSpan(R.drawable.x5_deleted_mark);
      span.setSize(AndroidUtilities.dp(12));
      if (color != 0) span.setOverrideColor(color);
      prefix.setSpan(span, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      width = AndroidUtilities.dp(12) - (int) Math.ceil(Theme.chat_timePaint.measureText("d"));
    } else {
      String text = SavedConfig.text(a);
      if (TextUtils.isEmpty(text)) text = LocaleController.getString(R.string.X5SavedDeleted);
      prefix.append(text);
      if (color != 0)
        prefix.setSpan(
            new ForegroundColorSpan(color), 0, prefix.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      prefix.append(" ");
    }
    time.insert(0, prefix);
    return width;
  }

  public static void drawAlbumBadge(
      Canvas canvas,
      MessageObject m,
      MessageObject.GroupedMessages group,
      float x,
      float y,
      Theme.ResourcesProvider rp) {
    if (!SavedArchive.show(m) || group == null || group.messages.size() < 2 || bubble(m, group))
      return;
    int size = AndroidUtilities.dp(20), pad = AndroidUtilities.dp(4);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(Theme.getColor(Theme.key_chat_mediaTimeBackground, rp));
    canvas.drawCircle(x + size / 2f, y + size / 2f, size / 2f, p);
    Drawable d =
        ContextCompat.getDrawable(ApplicationLoader.applicationContext, R.drawable.x5_deleted_mark);
    if (d == null) return;
    d = d.mutate();
    int c = SavedConfig.color(m.currentAccount);
    if (c == 0) c = Theme.getColor(Theme.key_chat_mediaTimeText, rp);
    d.setColorFilter(
        new android.graphics.PorterDuffColorFilter(c, android.graphics.PorterDuff.Mode.SRC_IN));
    d.setBounds((int) x + pad, (int) y + pad, (int) x + size - pad, (int) y + size - pad);
    d.draw(canvas);
  }
}
