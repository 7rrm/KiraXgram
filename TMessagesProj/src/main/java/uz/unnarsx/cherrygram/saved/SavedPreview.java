package uz.unnarsx.cherrygram.saved;

import android.content.Context;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Native message rendering, local synthetic content only. No avatar/name/link or network access.
 */
public final class SavedPreview extends FrameLayout {
  private final int account;
  private final ChatMessageCell cell;
  private final Theme.ResourcesProvider resources;

  public SavedPreview(Context context, int account, Theme.ResourcesProvider rp) {
    super(context);
    this.account = account;
    this.resources = rp;
    setPadding(0, AndroidUtilities.dp(12), 0, AndroidUtilities.dp(12));
    setBackgroundColor(Theme.getColor(Theme.key_chat_wallpaper, rp));
    cell = new ChatMessageCell(context, account, false, null, rp);
    cell.setDelegate(new ChatMessageCell.ChatMessageCellDelegate() {});
    cell.isChat = false;
    addView(cell, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    refresh();
  }

  public void refresh() {
    setBackgroundColor(Theme.getColor(Theme.key_chat_wallpaper, resources));
    TLRPC.TL_message m = new TLRPC.TL_message();
    m.id = 1;
    m.date = 1700000000;
    m.out = true;
    m.unread = false;
    m.dialog_id = SavedConfig.owner(account);
    m.peer_id = new TLRPC.TL_peerUser();
    m.peer_id.user_id = SavedConfig.owner(account);
    m.from_id = new TLRPC.TL_peerUser();
    m.from_id.user_id = SavedConfig.owner(account);
    m.flags |= TLRPC.MESSAGE_FLAG_HAS_FROM_ID;
    boolean quote = SavedConfig.selected(account, SavedConfig.QUOTE);
    String sample = LocaleController.getString(R.string.X5SavedPreviewMessage);
    m.message =
        quote
            ? LocaleController.getString(R.string.X5SavedPreviewQuote)
                + "\n"
                + LocaleController.getString(R.string.X5SavedPreviewReply)
            : sample;
    if (quote) {
      TLRPC.TL_messageEntityBlockquote e = new TLRPC.TL_messageEntityBlockquote();
      e.offset = 0;
      e.length = m.message.indexOf('\n');
      m.entities.add(e);
      m.flags |= 128;
    }
    MessageObject object = new MessageObject(account, m, false, true);
    object.x5SavedPreview = !quote;
    object.forceUpdate = true;
    cell.setMessageObject(object, null, false, false, true);
    cell.requestLayout();
    cell.invalidate();
    requestLayout();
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
