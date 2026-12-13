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
