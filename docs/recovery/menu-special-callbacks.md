# Special menu callbacks recovery

This increment extends the abstract delegate bridge, not the missing concrete
MessageMenuHelper owner. It does not enable APK production by itself.

Recovered playback, URL, bot keyboard, checklist, refresh and reaction callbacks.
The raw APK delegate `nw5$ᾀ` contains checklist `m4111`, reaction `m4124` /
`m4127`, playback `m4132` and URL `m4134`. Checklist and URL dismiss the
existing scrim before acting. Checklist gates forwarded messages, completion
permission and Premium, in that order; no entitlement bypass is introduced.
The policy takes suppliers so the permission checks retain short-circuit order.
Long-press reactions dispatch after dismissal; ordinary reactions use the
primary message and selectReaction directly.

Verification:
- 129 pure algorithm assertions pass (12 new checklist assertions).
- Android 36 narrow popup/video/clone/delegate fixture compilation passes.
- Interface callback declarations are read from the retained real cell source.
- Collaborator fixture bodies are not real integration and cannot establish
  Android runtime correctness or APK build success.

Work in progress: article adapter and photo transition providers are separate
new source candidates; they have not yet passed their own API compile. The
concrete owner, refresh animator and viewer wiring still need recovery.

## Viewer / owner-parts increment

Added `MessageMenuArticleAdapter` (nw5$ᾀ$ະ), article/message photo
transition providers (nw5$ᾀ$ᦲ / $㔃), and the real openArticlePhoto callback.
Adapter bounds checks, parent rich message, photo-size selection, 320px
non-stripped document thumbnail with 90px fallback, file lookup and original
null captions/false hardware-player behavior are retained. Message transitions
resolve album cells by message ID. Article transitions include text and media
offsets, and invalidate the preview when the viewer hides.

Added `MessageMenuCellRefresher`, recovering nw5.m4049/m4050 and the pre-draw
transition animator. DEX classes3 confirms `㐿` reads bottomNearToSet/pinnedBottom,
`ഢ` reads topNearToSet/pinnedTop, `ク` reads firstInChatToSet/firstInChat, `ᇈ`
writes parentBoundsTop/Bottom, and transition `㐹` returns true. The caption
ownership predicate and animation-duration operator remain explicit dependencies
of the unfinished real owner, not guessed entitlement decisions.

Added `MessageMenuPressAnimator` from jw5 m480/m484/m494/m495/m508/m515/m517:
press scaling, shared album pivot, cancelled-animation suppression, held single
cell on menu activation, release/reset and parent invalidation. Its enabling
policy must be supplied by the real owner. It does not force-enable the menu.

Fresh Android36 narrow popup/video/clone/delegate/photo/refresh/press fixture
compilation passes in `.cache/menu-owner-parts-final`. The photo adapter interface
is read from retained PhotoViewer.java. The fixture interpolator now preserves
the real Interpolator inheritance. 129 existing algorithm assertions pass.
These are still **not a complete Android build or device validation**.
The earlier 'not yet API compiled' note is superseded by this narrow compile.
The main helper is still not installed; source-input guard remains meaningful.
