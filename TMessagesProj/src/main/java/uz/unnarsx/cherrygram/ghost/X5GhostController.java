package uz.unnarsx.cherrygram.ghost;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;

/**
 * Central ghost-request handling adapted from exteraless/AyuGhostUtils (exteraless
 * 0a2820e71d0b59993eac9d018912518b751636f1). Account-bound bypasses, signed-dialog scopes,
 * readSavedHistory and secret service receipts are deliberately handled without importing donor
 * configuration/plugin infrastructure.
 */
public final class X5GhostController {
  private static final Map<TLObject, Integer> bypass =
      Collections.synchronizedMap(new WeakHashMap<>());

  private record DialogContext(int account, long userId, long dialogId) {}

  private static final Map<TLObject, DialogContext> dialogContexts =
      Collections.synchronizedMap(new WeakHashMap<>());

  private X5GhostController() {}

  /**
   * Lets exactly this request reach the server even while ghost suppression covers its dialog.
   * Consumed once by intercept(), so nothing else about ghost mode changes. Used by an explicit
   * burn, whose whole point is that the server learns the media was opened.
   */
  public static void allowOnce(int account, TLObject request) {
    if (request != null) bypass.put(request, account);
  }

  /** Content receipts carry message IDs only; retain the caller-known signed dialog per request. */
  public static void bindDialog(int account, TLObject request, long dialogId) {
    dialogContexts.put(
        request,
        new DialogContext(account, UserConfig.getInstance(account).getClientUserId(), dialogId));
  }

  public record Result(boolean blocked, TLObject response, RequestDelegate callback) {}

  public static Result intercept(int account, TLObject request, RequestDelegate callback) {
    Integer allow = bypass.remove(request);
    if (allow != null && allow == account) return new Result(false, null, callback);
    if (!X5GhostConfig.active(account)) return new Result(false, null, callback);
    DialogContext context = dialogContexts.get(request);
    long did =
        context != null
                && context.account() == account
                && context.userId() == UserConfig.getInstance(account).getClientUserId()
            ? context.dialogId()
            : dialog(request);
    if (X5GhostConfig.enabled(account, X5GhostConfig.TYPING)
        && isTyping(request)
        && !X5GhostConfig.excluded(account, did, false))
      return blocked(callback, new TLRPC.TL_boolTrue());
    if (X5GhostConfig.suppressRead(account, did)) {
      if (request instanceof TLRPC.TL_messages_getMessagesViews views) views.increment = false;
      else if (isRead(request)) return blocked(callback, readResponse(request));
    }
    if (X5GhostConfig.enabled(account, X5GhostConfig.STORIES)
        && (request instanceof TL_stories.TL_stories_readStories
            || request instanceof TL_stories.TL_stories_incrementStoryViews)
        && !X5GhostConfig.excluded(account, did, true))
      return blocked(
          callback,
          request instanceof TL_stories.TL_stories_readStories
              ? new org.telegram.tgnet.Vector<org.telegram.tgnet.Vector.Int>(
                  org.telegram.tgnet.Vector.Int::TLDeserialize)
              : new TLRPC.TL_boolTrue());
    if (X5GhostConfig.enabled(account, X5GhostConfig.ONLINE)
        && request instanceof TL_account.updateStatus status) status.offline = true;
    if (isSend(request) && callback != null) {
      long userId = UserConfig.getInstance(account).getClientUserId();
      boolean read =
          X5GhostConfig.enabled(account, X5GhostConfig.AFTER_SEND)
              && X5GhostConfig.suppressRead(account, did)
              && !isScheduled(request);
      boolean offline = X5GhostConfig.enabled(account, X5GhostConfig.OFFLINE);
      if (read || offline) {
        RequestDelegate original = callback;
        return new Result(
            false,
            null,
            (response, error) -> {
              original.run(response, error);
              if (error == null && UserConfig.getInstance(account).getClientUserId() == userId) {
                if (read) readAfterSend(account, did);
                if (offline)
                  Utilities.globalQueue.postRunnable(
                      () -> {
                        if (UserConfig.getInstance(account).getClientUserId() == userId
                            && X5GhostConfig.enabled(account, X5GhostConfig.OFFLINE))
                          goOffline(account);
                      },
                      1000);
              }
            });
      }
    }
    return new Result(false, null, callback);
  }

  private static Result blocked(RequestDelegate cb, TLObject response) {
    return new Result(true, response, cb);
  }

  private static TLObject readResponse(TLObject req) {
    if (req instanceof TLRPC.TL_messages_readHistory
        || req instanceof TLRPC.TL_messages_readMessageContents) {
      TLRPC.TL_messages_affectedMessages result = new TLRPC.TL_messages_affectedMessages();
      result.pts = -1;
      result.pts_count = 0;
      return result;
    }
    return new TLRPC.TL_boolTrue();
  }

  private static boolean isTyping(TLObject r) {
    return r instanceof TLRPC.TL_messages_setTyping
        || r instanceof TLRPC.TL_messages_setEncryptedTyping;
  }

  private static boolean isRead(TLObject r) {
    return r instanceof TLRPC.TL_messages_readHistory
        || r instanceof TLRPC.TL_channels_readHistory
        || r instanceof TLRPC.TL_messages_readDiscussion
        || r instanceof TLRPC.TL_messages_readSavedHistory
        || r instanceof TLRPC.TL_messages_readEncryptedHistory
        || r instanceof TLRPC.TL_messages_readMessageContents
        || r instanceof TLRPC.TL_channels_readMessageContents;
  }

  private static long peer(TLRPC.InputPeer p) {
    return p == null ? 0 : p.user_id != 0 ? p.user_id : p.chat_id != 0 ? -p.chat_id : -p.channel_id;
  }

  private static long channel(TLRPC.InputChannel p) {
    return p == null ? 0 : -p.channel_id;
  }

  public static long dialog(TLObject r) {
    if (r instanceof TLRPC.TL_messages_setTyping p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_setEncryptedTyping p)
      return DialogObject.makeEncryptedDialogId(p.peer.chat_id);
    if (r instanceof TLRPC.TL_messages_readHistory p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_readDiscussion p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_readSavedHistory p)
      return peer(p.parent_peer != null ? p.parent_peer : p.peer);
    if (r instanceof TLRPC.TL_messages_readEncryptedHistory p)
      return DialogObject.makeEncryptedDialogId(p.peer.chat_id);
    if (r instanceof TLRPC.TL_channels_readHistory p) return channel(p.channel);
    if (r instanceof TLRPC.TL_channels_readMessageContents p) return channel(p.channel);
    if (r instanceof TLRPC.TL_messages_getMessagesViews p) return peer(p.peer);
    if (r instanceof TL_stories.TL_stories_readStories p) return peer(p.peer);
    if (r instanceof TL_stories.TL_stories_incrementStoryViews p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_sendMessage p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_sendMedia p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_sendMultiMedia p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_forwardMessages p) return peer(p.to_peer);
    if (r instanceof TLRPC.TL_messages_sendInlineBotResult p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_sendScheduledMessages p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_editMessage p) return peer(p.peer);
    if (r instanceof TLRPC.TL_messages_sendEncrypted p)
      return DialogObject.makeEncryptedDialogId(p.peer.chat_id);
    if (r instanceof TLRPC.TL_messages_sendEncryptedFile p)
      return DialogObject.makeEncryptedDialogId(p.peer.chat_id);
    if (r instanceof TLRPC.TL_messages_sendEncryptedService p)
      return DialogObject.makeEncryptedDialogId(p.peer.chat_id);
    return 0;
  }

  private static boolean isSend(TLObject r) {
    return r instanceof TLRPC.TL_messages_sendMessage
        || r instanceof TLRPC.TL_messages_sendMedia
        || r instanceof TLRPC.TL_messages_sendMultiMedia
        || r instanceof TLRPC.TL_messages_forwardMessages
        || r instanceof TLRPC.TL_messages_sendInlineBotResult
        || r instanceof TLRPC.TL_messages_sendScheduledMessages
        || r instanceof TLRPC.TL_messages_editMessage
        || r instanceof TLRPC.TL_messages_sendEncrypted
        || r instanceof TLRPC.TL_messages_sendEncryptedFile
        || r instanceof TLRPC.TL_messages_sendEncryptedMultiMedia
        || r instanceof TLRPC.TL_messages_sendEncryptedService;
  }

  private static boolean isScheduled(TLObject r) {
    return r instanceof TLRPC.TL_messages_sendScheduledMessages
        || r instanceof TLRPC.TL_messages_sendMessage a && a.schedule_date != 0
        || r instanceof TLRPC.TL_messages_sendMedia b && b.schedule_date != 0
        || r instanceof TLRPC.TL_messages_sendMultiMedia c && c.schedule_date != 0
        || r instanceof TLRPC.TL_messages_forwardMessages d && d.schedule_date != 0
        || r instanceof TLRPC.TL_messages_sendInlineBotResult e && e.schedule_date != 0;
  }

  public static void goOffline(int account) {
    TL_account.updateStatus r = new TL_account.updateStatus();
    r.offline = true;
    ConnectionsManager.getInstance(account).sendRequest(r, (response, error) -> {});
  }

  private static void readAfterSend(int account, long did) {
    if (did == 0 || DialogObject.isEncryptedDialog(did)) return;
    long userId = UserConfig.getInstance(account).getClientUserId();
    MessagesStorage.getInstance(account)
        .getDialogMaxMessageId(
            did,
            maxId -> {
              if (maxId <= 0
                  || UserConfig.getInstance(account).getClientUserId() != userId
                  || !X5GhostConfig.enabled(account, X5GhostConfig.AFTER_SEND)) return;
              MessagesController mc = MessagesController.getInstance(account);
              TLObject req;
              if (did < 0
                  && mc.getChat(-did) != null
                  && org.telegram.messenger.ChatObject.isChannel(mc.getChat(-did))) {
                TLRPC.TL_channels_readHistory r = new TLRPC.TL_channels_readHistory();
                r.channel = mc.getInputChannel(-did);
                r.max_id = maxId;
                req = r;
              } else {
                TLRPC.TL_messages_readHistory r = new TLRPC.TL_messages_readHistory();
                r.peer = mc.getInputPeer(did);
                r.max_id = maxId;
                req = r;
              }
              bypass.put(req, account);
              ConnectionsManager.getInstance(account)
                  .sendRequest(
                      req,
                      (response, error) -> {
                        if (error == null
                            && response instanceof TLRPC.TL_messages_affectedMessages affected)
                          mc.processNewDifferenceParams(-1, affected.pts, -1, affected.pts_count);
                      });
            });
  }

  /**
   * Called before encrypted content is serialized, since service read receipts cannot be inspected
   * afterwards.
   */
  public static boolean blockSecretReceipt(int account, TLRPC.EncryptedChat chat) {
    return chat != null
        && X5GhostConfig.suppressRead(account, DialogObject.makeEncryptedDialogId(chat.id));
  }
}
