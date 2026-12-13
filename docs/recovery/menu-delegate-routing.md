# Recovered menu delegate routing (partial)

## Implemented behavior

`MessageMenuActionRouter` recovers nw5$ᾀ's dismissal/re-resolution protocol (APK `ࡅ`, `㐄`):
1. Capture the selected message ID, not a stale view.
2. If no scrim popup exists, resolve and run immediately.
3. Otherwise enqueue the callback BEFORE requesting dismissal.
4. When called after dismissal, find the real current message cell with `findMessageCell(id, false)`.
5. Ignore absent cells, absent delegates and recursive calls into the same bridge.
6. Invoke the real delegate with the live cell. Exceptions are not silently swallowed.

`MessageMenuDelegateBridge` is deliberately **abstract**, with 27 recovered concrete callback methods. It contains queued forwarding for avatars/status, replies, code copying, recommendations, document options, bot navigation, web views, rich code, fact-check coordinates, web pages, votes, hidden forwards, boost counter, time, comments, admin, reply long press and summaries. It also preserves original-delegate rank/admin/owner queries, checkbox revert behavior, selection-helper access and the recovered canPerformActions predicate.

The capability predicate uses `needDrawShareButton`, music, voice, round video, **photo**, video or TYPE_ARTICLE. DEX `㘋` is `isPhoto()`, not isGif(). The existing share predicate and its restrictions are retained.

## Evidence and signature validation

See `evidence/menu-delegate-routing-dex.txt` and raw `/home/user/menu-recovery-raw/nw5.java`.

Unique callback parameter/return types identify many names unambiguously. Ambiguous one-cell callbacks were checked at their call sites in the real retained ChatMessageCell source and APK DEX:
- `ᙩ`: hidden forward (currentForwardName / anonymous user branches)
- `ణ`: boost counter (boostCounterPressed)
- `ᕥ`: time (timePressed)
- `ᨧ`: comment button (isRepliesChat routes separately to side action)
- `ⳅ`: admin (adminLayoutBounce)
- `လ`: long-press reply (reply emoji identity check)
- `㔀`: summarize (summaryBounce / drawSummaryReply)

`prepare_menu_delegate_api_check.py` reads the requested interface signatures from the **real retained** ChatMessageCell source instead of inventing their declarations. Other collaborator bodies remain LOCAL fixtures. Fresh narrow javac of popup/selection/album/video/clone/router/abstract bridge against real Android 36 plus the real AspectRatioFrameLayout succeeded. This is NOT a full project compile.

## Tests

19 assertions test the production router directly on the JVM: immediate dispatch, deferred execution, queue-before-close ordering, live cell/delegate replacement, removed cells, null delegates, recursion prevention, synchronous dismissal, multiple FIFO callbacks and exception propagation. Together with prior tests the suite has **117 passing assertions**. These are not Android rendering/device tests.

## Still missing — do not treat this as completed MessageMenuHelper

The concrete delegate must recover remaining media viewers, playback, reaction handling, bot-keyboard flow, todo/Premium gates and other callbacks, and the real nw5 owner must connect it to the clone/album/video/selection components. The main helper is still not installed. No empty concrete delegate or substitute entrypoint has been added. The original 16/17 guard remains a real blocker until that work is complete.
