# Menu video handoff and cloned message cell

## Recovered sources

- `MessageMenuVideoHandoff` from APK ay5: round texture/placeholder creation, playback notifications, ownership transfer between chat and menu, paused-position restoration, frame capture, layout synchronization, progress overlay, observer/layout-listener cleanup and disposal.
- `MessageMenuCloneCell` from APK nw5$ந: interactive sub-region routing, selection touch cancellation/forwarding, animated avatar colors, avatar position/clipping, grouped-cell background/layer drawing and transcription updates.
- `MessageMenuVideoMath`: isolated clamp and texture-scale arithmetic used by the actual recovered handoff.

The clone subclass was missing from the earlier classes5+6 extraction because it is in **classes3.dex**, while its parent nw5 is in **classes6.dex**. A combined targeted extraction recovered it. JADX reports 13 errors for the combined parent output; the selected clone body itself contains no throwing decompiler stub. This is not a claim that the entire parent output is repaired.

## Verified decompiler error

JADX emitted `((roundMessageInset << 1) + videoSize) / videoSize`, which performs integer division in Java. The actual ay5 `ⱗ()` DEX has `int-to-float` on both operands, then `div-float`. The recovered implementation calls `MessageMenuVideoMath.textureScale`, preserving floating division. Tests check non-integral results such as 1.04 and 1.01875, which fail with the original decompiler expression.

Thirteen arithmetic assertions were added, bringing the existing suite from 85 to **98**. They test this arithmetic, NOT UI behavior or video ownership transitions.

## API mappings

Retained sources and targeted DEX were inspected; evidence is in `evidence/menu-video-clone-dex.txt`.

- ChatActivity `Ȩ` / `ᓃ` / `ㅪ` correspond to detachRoundVideoContainer / attachRoundVideoContainer / getRoundVideoFrame.
- MediaController `ԙ` is **cleanup()**, not cleanupPlayer with invented arguments. `ᲅ` is tryResumePausedAudio.
- MessageObject `ʥ` is **isVoiceTranscriptionOpen()**, not a view-once gate; `ƙ` resets playing progress.
- ChatMessageCell `そ` is checkVideoPlayback; `㑭` is drawRoundProgress; `ኀ` is updatePlayingMessageProgress.
- NotificationCenter playback event ordering matches progress, reset, state change, start.
- Clone touch probes map to checkTextBlockMotionEvent, checkReactionsTouchEvent, checkSpoilersMotionEvent, checkNameMotionEvent, checkPhotoImageMotionEvent, checkBotButtonMotionEvent and checkPollButtonMotionEvent. Text selection uses checkTextSelectionAlways and hasOwnLongPressAction.
- Avatar mapping uses drawPinnedBottom, not an unrelated playback predicate.

## Integration boundary (still open)

The recovered classes require typed Host contracts. These describe the actual nw5 state and owner callbacks; there is deliberately NO no-op implementation. The missing nw5 owner/delegate must supply the real clip/progress/selection state, cancel-touch callback and refresh behavior. The main MessageMenuHelper has not been installed merely to satisfy the source guard.

## Checks performed

Fresh compilation of popup, selection, album, video and clone sources against Android 36 succeeded. The retained **real AspectRatioFrameLayout** is included; Telegram cell, media, notification, color and other collaborators are explicitly LOCAL fixtures. This catches Java/Android API errors but is NOT a complete app compile, runtime test or rendering-parity proof.

Reproducible commands:

```sh
python tools/recovery/remap_menu_video.py RAW_AY5 OUTPUT_VIDEO
python tools/recovery/remap_menu_clone.py RAW_COMBINED_NW5 OUTPUT_CLONE
python tools/recovery/prepare_menu_popup_api_check.py SCRATCH
python tools/recovery/prepare_menu_video_api_check.py SCRATCH
python tools/recovery/prepare_menu_clone_api_check.py SCRATCH
javac -encoding UTF-8 -cp 'ANDROID_AND_ANNOTATION_JARS/*' -d SCRATCH/classes $(find SCRATCH/src -name '*.java')
bash tools/test_recovered_algorithms.sh
```

The fixture extensions are single-use on a fresh base. Source inventory remains 16/17 until the owner/delegate and main helper are genuinely restored and linked. Full Android/device verification remains outstanding.
