# Share sheet, concrete clone owner and missing scroll container

## Share recovery

`MessageMenuShare` adapts nw5$ᾀ.m4128 and C0354 from the official APK.
It preserves album membership, the storiesEnabled && canRepostMessage gate,
ShareAlert.includeStoryFromMessage, adjust-resize request/restoration, StoryRecorder
source view, copied repost album, prepare-close callback ordering, success bulletin,
and the forwarded-message undo feedback including Saved Messages tagged bulletin.
The menu-specific onSend closes the scrim after creating/checking the UndoView.
The bridge didPressSideButton uses the selected message, not a potentially recycled cell.
Real retained ChatActivity's ShareAlert implementation and StoryRecorder/StoryEntry
signatures were used to remap names; no network/server entitlement decisions changed.

## Concrete clone owner

`MessageMenuCloneOwner` now implements the real clone/video Host contracts and
constructs concrete bridge instances with real MessageMenuCellRefresher callbacks.
It connects album delegates, original delegates, locators, selection helper and
video handoff, and holds the recovered clipping/avatar/reveal state (including
original NaN sentinels). Menu policy, duration scaling, temporary-caption identity
and run-after-close scheduling remain constructor dependencies of the real main
owner, not guessed allow decisions. This class is NOT the missing main popup owner.

One remaining callback was resolved from DEX:
`L㓾;` poll touch handling sets `forceShowPollResults` and calls `L㓾$ඏ;->љ(cell)`.
Retained source performs `didTogglePollPreview(cell)` at the corresponding branches.
APK m4091 schedules m4050 refresh. Bridge now implements this refresh callback.

## Previously unlisted missing class

`MessageMenuScrollView` was absent from source as well as the main helper, but not
previously included in the entrypoint inventory. It is now recovered and included
in the required-source guard. The inventory is **17/18**, still legitimately
blocked by MessageMenuHelper; no guard has been bypassed.

Targeted JADX of classes6+classes3 wrote 305 raw lines. JADX exited 3 (4 errors),
including broken anonymous constructor/outer-this and a malformed ternary in draw.
The integrated source is manually reconstructed, not the broken generated text.
DEX classes6 draw instructions confirm:
- threshold dp(125), upper threshold dp(200);
- progress 0 below threshold, otherwise min(1,(scrollY-start)/(end-start));
- ease 1 - pow(1-progress,10), target alpha multiplied by 255;
- alpha approaches target by 0.12 per draw; freeze retains current alpha;
- paint alpha multiplies clamped menu progress; invalidate while >1 from target.
DEX `ᖡ(float,float)` confirms the shouldDrawWithoutBackground predicate `ⴵ`,
image X/X2 when applicable, otherwise background bounds, plus dp(3) hit padding.
The recovered view also preserves album/reaction/popup hit tests, fixed dp(8)
drag threshold, outside-tap dismissal and initial scroll-to-message global layout.

## Verification

- 240 independent JVM assertions PASS (90 new scroll-fade assertions).
- 31 collaborator-fixture assertions PASS (20 new concrete-owner state/wiring checks).
- `check_menu_api.sh` compiles production popup/selection/album/clone/video/delegate/
  photo/media/share/scroll/refresher/press/factory/owner code against Android36 and
  LOCAL Telegram collaborator fixtures. New share signatures and scroll popup
  getLinearLayout were checked against retained real source.
- Existing annotation metadata warnings (optional Kotlin stdlib absent) and popup
  deprecated-API warning remain; no Java errors in this narrow check.
- This is not a full Android integration compile, APK, or device validation.
- Main jw5/MessageMenuHelper geometry, opening/closing lifecycle, gesture routing,
  temporary captions and blur still need to be assembled/recovered.
