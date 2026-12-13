"""Reject a misleading green build when required upstream source is missing.

This is an inventory/placeholder check, not a replacement for compiling the app.
"""
from pathlib import Path
import sys

root = Path(__file__).resolve().parents[1]
java = root / 'TMessagesProj/src/main/java'
cherry = 'uz/unnarsx/cherrygram/'
required = [
    cherry + 'Extra.kt',
    cherry + 'chats/filters/MessagesFilterHelper.kt',
    cherry + 'chats/ui/MessageMenuHelper.kt',
    cherry + 'chats/ui/MessageMenuScrollView.java',
    cherry + 'chats/ui/MessageMenuCompactView.kt',
    cherry + 'chats/ui/MessageMenuReactionsGlass.kt',
    cherry + 'chats/ui/GlassPopupBackground.java',
    cherry + 'chats/ui/WindowBlurHelper.java',
    cherry + 'core/ui/folders/FoldersHelper.kt',
    cherry + 'camera/CameraXController.java',
    cherry + 'camera/CameraXDualSource.java',
    cherry + 'camera/CherryZoomSliderView.java',
    cherry + 'camera/roundvideo/VideoMessagesHelper.java',
    'org/telegram/utils/recorder/round/RoundVideoCameraXController.java',
    cherry + 'profile/CGProfileAvatarEffectsLayout.java',
    cherry + 'profile/CGProfileGiftsView.java',
    cherry + 'profile/CGProfileMusicBeat.java',
    cherry + 'preferences/tabs/MainTabsPreviewCell.java',
]
missing, failed = [], []
for name in required:
    path = java / name
    if not path.exists():
        alternate = path.with_suffix('.java' if path.suffix == '.kt' else '.kt')
        if alternate.exists():
            path = alternate
        else:
            missing.append(str(path.relative_to(root)))
            continue
    if 'Method not decompiled:' in path.read_text():
        failed.append(str(path.relative_to(root)))
if missing or failed:
    print('BUILD BLOCKED: required implementations are not all restored.')
    for path in missing:
        print('MISSING: ' + path)
    for path in failed:
        print('DECOMPILER STUB: ' + path)
    print(f'Entry points present: {len(required) - len(missing)}/{len(required)}; presence is not compile or runtime proof.')
    print('See APK_RECOVERY.md and KIRAXGRAM_BUILD.md. Entitlement checks must not be removed as a substitute for code.')
    sys.exit(1)
print('Required source entry points exist without known decompiler stubs; this is not a full compile check.')
