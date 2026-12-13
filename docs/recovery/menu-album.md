# Grouped-message menu snapshot (APK sv5)

`MessageMenuAlbumView` recovers the live grouped-message snapshot independently of the still-missing main helper. `remap_menu_album.py RAW OUTPUT` reproduces it from the targeted sv5 extraction. No throwing decompiler stubs remain in this class.

Recovered behavior:
- Only create an album snapshot when all group messages have positioned cells in the same parent.
- Preserve album dimensions and update the source origin as cells move.
- Compute a shared bubble background, including continuation padding.
- Draw individual cells, parent-drawn backgrounds, out-of-bounds content, avatars, time, names, captions, reactions and comments in separate passes.
- Hit-test screen coordinates with 3 dp tolerance and forward touch to the original touched cell.
- Hide/unhide the original cells and invalidate the source parent.
- Temporarily install delegates supplied by a typed factory and restore the originals.

## Deliberate integration boundary

The APK calls nw5's delegate constructor, assigns the previous delegate and a cell locator, then installs that bridge on each cell. nw5 remains under recovery. Instead of inventing a no-op bridge, this snapshot requires a `DelegateFactory` that receives the real cell, its original delegate, and the live album locator. The future owner must provide the recovered bridge. This class is therefore not yet connected to a complete message menu.

## Mapping evidence

See `evidence/menu-album-dex.txt`. sv5 and the APK cell class `L㓾;` are in classes3.dex. In particular:
- `ր()` reads document-group flags and pinnedBottom, matching retained `drawPinnedBottom()`. It is NOT an is-playing-video predicate, despite the avatar call site.
- `ഢ()`/`㐿()` inspect messageObjectToSet and topNearToSet/bottomNearToSet, matching isPinnedTop/isPinnedBottom.
- `ඍ()` matches drawBackgroundInParent; `ᵻ()` matches hasOutboundsContent.
- `ㅩ()` matches isDrawNameLayout; `㞢()` selects TOP/BOTTOM caption flags.
- Layer drawing and ImageReceiver setters match retained ChatMessageCell/ImageReceiver APIs. Grouped positions use flags/last/minX/minY and GroupedMessages.messages.

## Checks

Fresh javac of popup, selection and album sources against real Android 36: PASS. Telegram, MessageObject, ImageReceiver and menu-material collaborators in this harness are explicitly LOCAL FIXTURES, not integration evidence. There are no device/rendering/touch behavioral tests yet. The existing 85 algorithm assertions do not test this view.

Main helper, clone/delegate bridge and video handoff are still missing; source inventory remains 16/17. Do not remove the source guard or substitute this view for the missing helper.
