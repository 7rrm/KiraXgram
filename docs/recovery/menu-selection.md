# Message-menu selection controller (APK cy5)

`MessageMenuSelectionController` recovers the selection overlay host, callback wiring, copy feedback queued after menu dismissal, 150 ms scroll debounce, coordinate-converted touch forwarding, tap cancellation and idempotent disposal. It is not yet integrated into the missing main helper.

The main owner must supply its real run-after-menu-closed queue as a Consumer<Runnable>; an immediate executor changes copy-feedback timing and is not a valid substitute.

## DEX mappings verified

cy5 in classes6.dex actually refers to `Lxuf$㰞;` (selection helper) and `Lxuf$㰄;` (overlay). The unrelated top-level `㰞` is not evidence. xuf is in classes3.dex.

- xuf `ʹ`: stopScrolling (clears parentIsScrolling, invalidates overlay, schedules showActionsRunnable).
- xuf `ⴭ`: onParentScrolled.
- xuf `ⰶ`: cancelTextSelectionRunnable.
- xuf `Ԋ(Z)`: clear(boolean).
- xuf `㟤`: getSelectedCell.
- xuf `㦖`: isInSelectionMode.
- xuf$㰞 `ὄ`: cancelAllAnimators.
- xuf$㰄 `ⷊ(MotionEvent)`: checkOnTap; dismisses selection on a short stationary tap.
- ChatActivity `ቢ`: createUndoView; `㙚`: getUndoView; `ϻ`: boolean-true menu-close overload, matching retained closeMenu().
- UndoView.ACTION_TEXT_COPIED is 58 in retained source, matching cy5.

The retained TextSelectionHelper, ChatActivity and UndoView declarations/bodies were inspected for these mappings. MotionEvent copies are recycled in finally, and observer removal checks observer liveness.

## Verification boundary

`prepare_menu_popup_api_check.py` now prepares BOTH popup and selection sources. Fresh javac against real Android 36 passed with explicitly local fixtures for Telegram/material collaborators. This is NOT a full integration compile, Android UI test, or runtime proof. The pre-existing algorithm suite is unrelated to selection behavior and must not be advertised as selection test coverage.
