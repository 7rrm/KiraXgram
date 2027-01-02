package uz.unnarsx.cherrygram.saved;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;

/** Two independent native bubbles: the deleted original never becomes the optional quoted reply. */
public final class SavedPreview extends LinearLayout {
  // Local synthetic peer only. Never added to global user caches or used for network requests.
  private static final long PREVIEW_PEER = (1L << 50) - 1;
  private final int account;
  private final ChatMessageCell originalCell, replyCell;
  private final Theme.ResourcesProvider resources;
  private final Path topCorners = new Path();

  public SavedPreview(Context context, int account, Theme.ResourcesProvider resources) {
    super(context);
    this.account = account;
    this.resources = resources;
    setOrientation(VERTICAL);
    setPadding(0, AndroidUtilities.dp(14), 0, AndroidUtilities.dp(14));
    setWillNotDraw(false);
    originalCell = cell(context);
    replyCell = cell(context);
    addView(originalCell, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    addView(replyCell, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    refresh();
  }

  private ChatMessageCell cell(Context context) {
    ChatMessageCell cell = new ChatMessageCell(context, account, false, null, resources);
    cell.setDelegate(new ChatMessageCell.ChatMessageCellDelegate() {
      @Override
      public boolean canPerformActions() {
        return false;
      }

      @Override
      public boolean isProgressLoading(ChatMessageCell cell, int type) {
        return false;
      }
    });
    cell.isChat = false;
    return cell;
  }

  private TLRPC.TL_message message(int id, String text) {
    TLRPC.TL_message m = new TLRPC.TL_message();
    m.id = id;
    m.date = 1700000000 + id;
    m.out = false;
    m.dialog_id = PREVIEW_PEER;
    m.message = text;
    m.peer_id = new TLRPC.TL_peerUser();
    m.peer_id.user_id = PREVIEW_PEER;
    m.from_id = new TLRPC.TL_peerUser();
    m.from_id.user_id = PREVIEW_PEER;
    m.flags |= TLRPC.MESSAGE_FLAG_HAS_FROM_ID;
    m.media = new TLRPC.TL_messageMediaEmpty();
    return m;
  }

  private void bind(ChatMessageCell cell, TLRPC.Message message, boolean deleted) {
    message.ayuDeleted = deleted;
    MessageObject object =
        new MessageObject(account, message, false, true) {
          @Override
          public boolean needDrawAvatar() {
            return false;
          }
        };
    object.x5SavedPreview = deleted;
    object.forceUpdate = true;
    cell.setMessageObject(object, null, false, false, true);
    cell.requestLayout();
    cell.invalidate();
  }

  public void refresh() {
    String sample = LocaleController.getString(R.string.X5SavedPreviewMessage);
    bind(originalCell, message(1, sample), true);
    replyCell.setVisibility(View.VISIBLE);
    TLRPC.TL_message reply =
        message(2, sample + "\n" + LocaleController.getString(R.string.X5SavedPreviewReply));
    TLRPC.TL_messageEntityBlockquote block = new TLRPC.TL_messageEntityBlockquote();
    block.offset = 0;
    block.length = sample.length();
    reply.entities.add(block);
    reply.flags |= 128;
    bind(replyCell, reply, false);
    requestLayout();
    invalidate();
  }

  @Override
  protected void dispatchDraw(Canvas canvas) {
    float r = AndroidUtilities.dp(20);
    topCorners.reset();
    topCorners.addRoundRect(
        0, 0, getWidth(), getHeight(), new float[] {r, r, r, r, 0, 0, 0, 0}, Path.Direction.CW);
    int save = canvas.save();
    canvas.clipPath(topCorners);
    Drawable wallpaper = Theme.getCachedWallpaperNonBlocking();
    if (wallpaper != null) {
      android.graphics.Rect previousBounds = new android.graphics.Rect(wallpaper.getBounds());
      // Cover with one uniform scale, then crop. Never stretch a portrait wallpaper into a strip.
      int sourceWidth = wallpaper.getIntrinsicWidth(),
          sourceHeight = wallpaper.getIntrinsicHeight();
      if (sourceWidth <= 0 || sourceHeight <= 0) {
        sourceWidth = Math.max(1, AndroidUtilities.displaySize.x);
        sourceHeight = Math.max(1, AndroidUtilities.displaySize.y);
      }
      float scale = Math.max(getWidth() / (float) sourceWidth, getHeight() / (float) sourceHeight);
      int width = (int) Math.ceil(sourceWidth * scale),
          height = (int) Math.ceil(sourceHeight * scale);
      int left = (getWidth() - width) / 2, top = (getHeight() - height) / 2;
      try {
        wallpaper.setBounds(left, top, left + width, top + height);
        wallpaper.draw(canvas);
      } finally {
        wallpaper.setBounds(previousBounds);
      }
    } else canvas.drawColor(Theme.getColor(Theme.key_windowBackgroundGray, resources));
    super.dispatchDraw(canvas);
    canvas.restoreToCount(save);
  }

  @Override
  public boolean onInterceptTouchEvent(MotionEvent event) {
    return true;
  }

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    return true;
  }
}
