package uz.unnarsx.cherrygram.saved;

import android.text.TextUtils;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.TLRPC;

/**
 * Blockquote rewrite adapted from exteraless DeletedReplyQuote.rewrite (0a2820e7), without donor
 * author links, UI actions or database dependencies.
 */
public final class SavedQuote {
  private static final Set<String> groups = new LinkedHashSet<>();

  private SavedQuote() {}

  public static void rewrite(int account, SendMessagesHelper.SendMessageParams p) {
    if (p == null || p.retryMessageObject != null || !SavedConfig.active(account)) return;
    MessageObject source =
        p.replyToMsg != null ? p.replyToMsg : p.replyQuote == null ? null : p.replyQuote.message;
    if (source == null || source.currentAccount != account || !SavedArchive.isDeleted(source))
      return;
    // Never send a native reply pointing at an ID that no longer exists on the server.
    boolean quote = SavedConfig.selected(account, SavedConfig.QUOTE);
    CharSequence selected =
        p.replyQuote != null
            ? p.replyQuote.getText()
            : source.caption != null ? source.caption : source.messageText;
    p.replyToMsg = p.replyToTopMsg == source ? null : p.replyToTopMsg;
    p.replyQuote = null;
    if (!quote || TextUtils.isEmpty(selected)) return;
    String group = p.params == null ? null : p.params.get("groupId");
    if (group != null && !group.equals("0")) {
      String key = SavedConfig.owner(account) + ":" + p.peer + ":" + group;
      boolean first;
      synchronized (groups) {
        first = groups.add(key);
        if (groups.size() > 512) groups.remove(groups.iterator().next());
        if (p.params.containsKey("final")) groups.remove(key);
      }
      if (!first) return;
    }
    String body = p.message != null ? p.message : p.caption;
    if (body == null) body = "";
    int limit =
        p.message != null
            ? MessagesController.getInstance(account).getMaxMessageLength()
            : MessagesController.getInstance(account).getCaptionMaxLengthLimit();
    int room = limit - body.length() - 1;
    if (room <= 0) return;
    String text = selected.toString();
    int end = Math.min(room, text.length());
    if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) end--;
    text = text.substring(0, end);
    if (text.isEmpty()) return;
    String prefix = text + "\n";
    ArrayList<TLRPC.MessageEntity> entities = new ArrayList<>();
    if (p.entities != null)
      for (TLRPC.MessageEntity old : p.entities) {
        org.telegram.tgnet.SerializedData out = new org.telegram.tgnet.SerializedData();
        old.serializeToStream(out);
        org.telegram.tgnet.SerializedData in =
            new org.telegram.tgnet.SerializedData(out.toByteArray());
        TLRPC.MessageEntity copy =
            TLRPC.MessageEntity.TLdeserialize(in, in.readInt32(false), false);
        in.cleanup();
        out.cleanup();
        if (copy != null) {
          copy.offset += prefix.length();
          entities.add(copy);
        }
      }
    TLRPC.TL_messageEntityBlockquote block = new TLRPC.TL_messageEntityBlockquote();
    block.offset = 0;
    block.length = text.length();
    block.collapsed = false;
    entities.add(block);
    p.entities = entities;
    if (p.message != null) p.message = prefix + body;
    else p.caption = prefix + body;
  }
}
