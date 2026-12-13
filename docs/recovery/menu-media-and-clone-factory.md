# Menu media callbacks and clone assembly

## Restored behavior

`MessageMenuMediaOpener` adapts APK `nw5$ᾀ.m4118/m4120` against the
retained source APIs. It handles animated emoji / Premium sticker taps, emoji
packs, sticker sets, oversized sticker images, ordinary video/photo/GIF viewing,
external video intents, theme previews, Cherrygram settings imports and document
previews / open-for-view fallback. The existing DownloadController and sticker
send permission gates are retained. Theme previews close the scrim first.
Scheduled-chat media lists preserve reverse insertion order; the photo provider
uses the menu clone / album locator rather than a stale real-chat provider.
This matches the APK menu path, not every newer full-preview / sponsored / story
branch of ChatActivity's general-purpose delegate.

`MessageMenuMediaFiles` preserves the distinction between existing-file lookup
for themes/imports and external-video fallback (which is passed through to URI
construction and the original error-reporting catch). It is covered by 21 JVM
assertions, including lazy fallback and exception propagation.

`MessageMenuCloneFactory` recovers nw5.m4047: copy visible bounds and cell flags,
copy spoiler attachment index, resume progress updates when playing, create and
wire a supplied delegate, preserve the original delegate, avatar/chat state,
unfreeze, enable full drawing, and set grouped or ungrouped content. The concrete
main owner must supply its delegate factory and its non-cell chat / document-group
policy decisions. They are explicit parameters, not unconditional allow decisions.
The main MessageMenuHelper is still missing; this factory is NOT that entrypoint.

## DEX call-site verification

Official APK SHA256:
`5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`.
Reacquired after sandbox recovery, checksum verified.

classes3 `L㓾;`:
- `ᠥ(L㓾;)V` copies isChat/isForum/isSideMenued/etc: `copyParamsTo`.
- `㒟(L㓾;)V` reads childPosition/visibleHeight/parent dimensions and calls
  visible-part setter on the argument: `copyVisiblePartTo`.
- `ᶍ(L㓾;)V` copies mediaSpoilerEffect2 attachment index from the argument:
  `copySpoilerEffect2AttachIndexFrom`.
- `Ⳁ(Z)V` sets frozen and reapplies pending message content when unfrozen:
  `freezeCell`.

Recovered three more delegate policy overrides:
- `ز(cell)`: invoked by RichMessageLayout block method reading checkbox and
  checkboxItem: `canToggleRichMessageCheckbox`, forwards to original delegate.
- `㓞(cell)`: invoked by two RichMessageLayout document-block methods reading
  a Document: `canSaveRichDocument`, forwards to original delegate.
- `〧()`: invoked in cell replyNameLayout / compactPressedRow reply handling:
  `canPerformReply`. APK bridge m4126 returns false. The retained default calls
  canPerformActions, so omitting this override would incorrectly enable replies.

## Verification and limits

- 150 independent recovered-algorithm assertions pass (21 new file assertions).
- 11 additional delegate-policy assertions pass against LOCAL collaborator fixtures.
- Android36 narrow popup/video/clone/delegate/photo/refresh/press/media/factory
  compilation passes. Real PhotoViewer adapter and cell callback declarations
  are read from retained source; collaborators remain local fixtures.
- Reproduction:
  `JAVA_HOME=/path/to/jdk21 bash tools/recovery/check_menu_api.sh 'android.jar:annotation.jar'`.
- Annotation metadata warnings occur without optional Kotlin stdlib; popup
  deprecated-API warning remains. No Java errors in this narrow check.
- Not a complete Android build, not device validation, no APK produced here.
- Remaining delegate share dialog / StoryRecorder flow and real main-owner
  lifecycle / geometry / blur integration still need restoration.
