# Profile recovery: APK 11.7.0

New reconstructed sources (Android typechecking and device validation pending):

- CGProfileAvatarEffectsLayout: `ዶ` / AbstractC0505, classes6.dex.
- CGProfileGiftsView: `㜭` / C0772, classes6.dex.
- CGProfileGiftPhysics: `㧌` / C0817, classes6.dex. This dependency was not
  represented by the old 17-entry-point inventory. Its recovered arithmetic
  compiles independently with javac.

## Bindings

The effects layout implements the recovered music detector's Listener and
NotificationCenterDelegate. Its setGiftsView/applyPatternPulse/dispatchGiftTouch
names are established by the retained ProfileActivity source callsites.
MediaController bytecode verifies the singleton, playing-message getter, paused
flag (including download), and downloading flag. ProfileGiftsView's DEX
setExpandProgress establishes `ᔃ = expandProgress`.

The gift subclass's foreground, impulse, music-state and carousel APIs are named
consistently with their recovered bodies and layout callsites:

| APK method | Reconstructed API |
|---|---|
| 㜭.ࢽ / m4752 | drawForeground |
| 㜭.ᅥ / m4753 | pulseMusic |
| 㜭.ᴸ / m4760 | setMusicState |
| 㜭.Ὄ / m4761 | beginCarouselTouch |
| 㜭.ⱗ / m4762 | dispatchCarouselTouch |
| 㜭.㜬 / m4765 | checkCarouselDrag |
| 㜭.ឡ / m4757 | isInCarouselZoneOnScreen |

The pending-touch boolean merge in JADX's layout output was wrong. DEX offsets
0x00e0–0x010c establish that a pending drag returns false unless touchMode==3;
UP/CANCEL resets the mode and offsets must be restored. The integrated code
repairs that merge. No entitlement checks were removed.

The gift update checks retain disablePremiumStatuses and enableGiftsInProfile,
and cap count at min(12, stargiftsPinnedToTopLimit). This recovery does not grant
collectible ownership, Premium or server-side gifts.

## Tests and limits

11 independent invariant assertions compile and exercise the actual recovered
physics implementation: clamps, deterministic seed, velocity cap, projection,
drag/release/reset, 16-point bubble, coincident collision and finiteness over
32 seeds × 600 frames. Together with the existing tests: 47 assertions pass.

This does not establish rendered equivalence, absence of every decompiler logic
error, or Android compilation. Obfuscated internal field/method labels in the
pure physics class are retained pending a separately validated naming pass.
