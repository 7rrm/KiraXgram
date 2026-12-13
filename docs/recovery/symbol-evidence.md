# Recovery symbol evidence

- Source reference commit: `254241cfe5aa1ee6b73c991c4cd6818cc2c932c4`.
- APK SHA-256: `5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721`.
- `pp6.ᴓ` exclusion branch was checked instruction-by-instruction: return false
  only when either the dialog ID or its prefixed-negative representation is in
  the exclusion set. JADX's first output wrongly suggested an unconditional return.
- `pp6` transliteration literal pairs were transcribed programmatically (36
  nonidentity pairs). UTF-16 offsets and character-wise lowercase are preserved.
- `Γ` is stored in VideoPlayer.VisualizerBufferSink's `cgMusicBeat` field.
  The callsite inlines its dispatch delay as **500 ms**.
- `uw1` operates on ItemOptions/ActionBarPopupWindowLayout and wraps `yv5`.
- Theme registry `czf.㦗` directly associates obfuscated static field references
  with retained names. 869 mappings were recovered. No index-order guessing was
  used (an attempted order-based map was rejected because counts differed).
- `yqi` TileMode bridge `ڂ.㦗` reads `Shader.TileMode.DECAL` in DEX.
- `n8h` is the type of `v53.videoMessagesHelper`. Circle margin/gap **8dp** and
  minimum fit scale **0.6** are verified at its inlined layout callsites.
- `VideoMessagesHelper` currently names APK CameraXController method `ଔ.そ(float)`
  as `setTorchIntensity(float)`. The controller is not integrated yet; preserve
  this binding when reconstructing that controller. It handles torch on/off and
  Android 15 strength levels, not Telegram/server entitlements.
- RoundVideoSession is `pub`, with CameraX source `ksb` and Camera2 source `tqb`.
  `ksb` contains a field of APK CameraXController type `ଔ`.
- `MainTabsPreviewCell=bu4` is constructed by the retained-name
  MainTabsPreferencesEntry and receives edit mode/tab change callbacks.

## Failed method recovery

The two MessageMenuHelper method failures were traced to a null `InsnArg` in
JADX TypeUpdate.verifyType. A local **decompiler-only** null guard permits output
of both method bodies. That output still contains **9 unknown-type markers**,
incorrectly structured branches and requires manual reconstruction from the
fallback instruction dump. It is not in Gradle sources, and zero thrown
"Method not decompiled" stubs does **not** establish correctness.
