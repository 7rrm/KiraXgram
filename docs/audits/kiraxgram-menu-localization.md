# KiraXgram branch audit — work in progress

Branch: `kiraxgram/arabic-menu-branding`. Main must remain unchanged.

## Device evidence

User reports and screenshots show media-preview action menus working, whereas plain-text messages display the preview and reactions but no actions with iOS-style menus enabled. Disabling this mode restores actions. This is a rendering/integration defect, not evidence of a missing supporter entitlement. Do not grant all users access or disable the licensing gate as a supposed fix.

## APK comparison initiated, not completed

The official 11.7.0 APK is available locally. A fresh bounded instruction audit inspected `Lnw5;` and `Lcy5;` in classes6.dex using Androguard. `Lcy5;` confirms the selection overlay uses FrameLayout children and match-parent sizing, consistent with the independent adapter. `Lnw5;` contains helper/factory entrypoints rather than the complete menu assembly. This does NOT prove the complete menu/animation matches the APK. Full text-path measurement, popup scale/visibility, scrolling and transition comparison remains required. No speculative menu fix has been introduced.

## Confirmed original-project customizations

- BadgeHelper assigned a special badge and particles directly to Constants.Cherrygram_Owner, independently of operator IDS. Removed on this branch; badge assignment now uses existing operator supporter lists.
- ChatsHelper TRUSTED_ADMINS contained the original owner and three friends. Replaced with the two operator-authorized IDs.
- ChatActivityHelper privileged/protected ID pair referenced original owner/Alina. Replaced with the two operator-authorized IDs without broadening to everyone.
- Original channel IDs, several original URLs, command-owner behavior, special privacy-screen IDs, update feed and resource-level channel/author links still require a full migration review. Do not claim these have all been removed. Do not invent replacement numeric channel IDs.
- CG_AUTHOR now identifies KiraXgram and @Lx5x5.
- Display-name occurrences in localized string bodies change Cherrygram to KiraXgram and @arsLan to @Lx5x5. Code packages/resource identifiers and legal source headers are deliberately not renamed.
- Copyright/license files and original source attribution remain intact.

## Arabic

44 of 510 base Cherrygram string keys have reviewed Arabic translations, including all controls pictured in the user's menu-settings screenshots. This is explicitly NOT full application/settings localization. Telegram already has its own Arabic resource set, but additional extension resources and hardcoded strings must also be inventoried. `tools/recovery/kirax_arabic_initial.py` regenerates the initial batch and checks key existence. Remaining extension keys: 466, excluding any other resource sets and hardcoded UI.

## Validation and unfinished acceptance criteria

Host regression suite and XML well-formedness can validate this initial branch, not actual Android rendering. Full Arabic coverage, completion of original-team identity/link migration, verified text-menu fix against APK, branch NDK/Gradle build and on-device retest remain outstanding. No new APK is delivered by this initial branch commit.

### Follow-up APK extraction

Located the actual main implementation `Ljw5;` in official classes6.dex, including create-menu `㟤` and frame-update `ྊ`. Its create-menu instruction trace confirms popup wrapper `Lbw5;`, selection wrapper `Lcy5;` and scroll setup. It also conditionally sets the root's minimum height after adding the scroll child; the current independent helper does not contain that corresponding root minimum-height call. This is a concrete parity difference worth testing, but not yet proven to explain the user's text-only failure. Do not label a speculative one-line addition as a verified fix.

## Follow-up implementation (branch only)

- Centralized both authorized IDs as KIRAX_OWNER_ID / KIRAX_CO_OWNER_ID in Constants.kt, with isKiraXOperator(). Existing historical source symbols alias these values for compatibility. Removed all five original team numeric IDs from the extension Java/Kotlin tree, including the separate privacy-screen ID. Command-owner checks and both earlier privilege call sites now use the central definitions.
- Original channel IDs/URLs and emoji asset document IDs are separate from user identities; this patch does not claim those channels/assets have been fully migrated. No replacement numeric channel IDs have been invented.
- Complete named Arabic catalog now covers 511 extension keys: 501 localizable strings emitted, ten non-translatable names/time patterns inherited intentionally. Added 84 missing shared setting strings. All 450 R.string references in extension preference pages have an Arabic value or are intentionally non-translatable. Added a regression test for this coverage, duplicate keys and format-argument parity. This is resource coverage, not proof that every dynamic/server string or downloaded language pack has been translated.
- Replaced the hardcoded animation-duration debug-setting label with a resource and Arabic text.
- Text-menu candidate fix restores native-blur root minimum-height behavior seen in the actual Ljw5 create-menu APK instructions. The scroll initializer now resolves the full descendant rectangle rather than using a top coordinate relative to an inner stack, and keeps the entire action panel visible when it fits. Added six boundary tests. No authorization/integrity condition was removed. Android device verification is still required; do not call this on-device verified.

### Real branch build and packaged localization check

Run 49159490977 succeeded (Gradle 9m11s, native cache restored, 49.97% cumulative compiler-cache hits). APK v2 signing and arm64-only inspection passed. Direct APK inspection confirms Arabic menu/camera/preferences strings in assets/localization_ar.bin. Telegram uses generated localization assets, not Android resource-table entries, for these strings. The plugin includes only values-*/cg_strings.xml from the extension tree, so the 84 shared translations were subsequently consolidated into that same file; a follow-up rebuild is required for those additions. A packaging-filename regression test prevents this mismatch.

### Original-APK lifecycle port, 2026-11-29 (device verification pending)
Removed the unbuilt Toast/layout logging probe. Restored APK initial scrolling
(`max(0, popup.top - viewport.height/2)`) in place of the unsuccessful custom
viewport formula. Ported missing m481/C0035 drag pre-draw overflow correction,
parent-relative original-view screen origin, status-bar inset contribution to
m521's scroll height, original display-height root minimum, and posted clone
visible-part initialization. Bytecode verified hri$㮊.ᵄ() returns 1 (statusBars)
and .ⷊ() returns 2 (navigationBars); inset type mapping was not guessed.
Sources: original MessageMenuHelper m521, m481, m473 and
MessageMenuScrollView$ந.onGlobalLayout. Host algorithm/resource tests passed.
These are source ports of specific lifecycle differences, NOT proof that the
whole feature is now equivalent or that the text-menu bug is solved. No new APK
has been built or tested on-device for this revision.

### Temporary on-device tracing build (2026-11-29)
User rejected ad36e7f at runtime: iOS plain-text actions still invisible; standard
menu works. Added MessageMenuTrace to BOTH paths at ChatActivity panel creation.
Records creation, measure, language wait, show, root attach/detach, iOS assembly,
preview pre-draw, animation start/end, and snapshots at first pre-draw / 350ms /
1400ms. Snapshots include panel/item counts, measured/layout size, visibility,
alpha, scale, screen coordinates, global visible and clip rectangles, layers,
scroll, material bounds, ancestor chain and bounded descendant tree.
After popup root detaches a selectable report dialog offers manual Copy. If it
never attaches, a 5s watchdog offers the report. Hold menu for 2 seconds first.
Reports never read view text, message body, identifiers or URLs. No automatic
clipboard read/write, disk logging or network export. Temporary instrumentation
only; remove after diagnosis. This build is not a claim that the bug is fixed.

### Device trace diagnosis: spacer consumes height (2026-11-29)
User supplied on/off traces from Android 34, messageType=0. Standard panel:
672x804, five children, alpha=1. iOS: panel 780x0, wrapper 828x0, five
children, alpha/backScale=1, animation completed, material bounds empty.
The first stack child (plain View spacer) measures 1080x2736, consuming the
whole stack height. Original m521 uses an empty FrameLayout with minimumHeight,
not a plain View. View.getDefaultSize uses the full AT_MOST bound; an empty
FrameLayout with WRAP_CONTENT resolves against its suggested minimum instead.
Changed spacer type to the original FrameLayout; no forced panel height,
feature bypass, blur disable, or synthetic menu actions. Source regression
checks added; these are not Android measurement/integration tests. Keep trace
for device confirmation that panel now measures nonzero and actions are usable.


### Device-confirmed fix; temporary trace removed
User confirmed that 6f44486 fixes the iOS text-message action menu. Removed the
MessageMenuTrace class and all hooks from ChatActivity and MessageMenuHelper,
including the report dialog, toast, snapshots and delayed diagnostic callbacks.
The original FrameLayout spacer fix and normal menu behavior are unchanged.
The source regression guard now checks both the spacer type and trace removal.
