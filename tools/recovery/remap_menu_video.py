"""Recover APK ay5 into the menu round-video handoff controller.
Usage: python tools/recovery/remap_menu_video.py RAW_AY5 OUTPUT
Host deliberately describes the not-yet-recovered nw5 state/refresh contract.
"""
from pathlib import Path
import re
import sys
s = Path(sys.argv[1]).read_text()
s = s.replace('package defpackage;', 'package uz.unnarsx.cherrygram.chats.ui;')
s = s.replace('import org.telegram.messenger.ස;', 'import org.telegram.messenger.NotificationCenter;')
s = s.replace('import org.telegram.messenger.㔃;', 'import org.telegram.messenger.AndroidUtilities;')
s = s.replace('import org.telegram.messenger.㢨;', '''import org.telegram.messenger.MessageObject;
import org.telegram.messenger.FileLog;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.AspectRatioFrameLayout;
import org.telegram.ui.Components.LayoutHelper;''')
s = s.replace('ස.ጚ', 'NotificationCenter.NotificationCenterDelegate')
s = s.replace('this.f19594.', 'ay5.this.').replace('this.f19998.', 'ay5.this.').replace('this.f996.', 'C0006.this.')
s = s.replace('㔃.㐋(', 'AndroidUtilities.roundPlayingMessageSize(')
s = s.replace('㔃.መ', 'AndroidUtilities.displaySize').replace('㔃.ㄺ', 'AndroidUtilities.statusBarHeight')
s = s.replace('㔃.လ', 'AndroidUtilities.navigationBarHeight').replace('㔃.ࢽ', 'AndroidUtilities.roundMessageInset')
s = s.replace('MediaController.㐗()', 'MediaController.getInstance()')
# Scoped remapping avoids collisions between identically obfuscated methods.
for old,new in {
 'ස.㜬(':'NotificationCenter.getInstance(', 'r0.ᑔ(':'r0.addObserver(', 'r0.ⵃ(':'r0.removeObserver(',
 'ස.ҧ':'NotificationCenter.messagePlayingDidStart',
 'ස.ᗞ':'NotificationCenter.messagePlayingPlayStateChanged',
 'ස.ᇺ':'NotificationCenter.messagePlayingDidReset',
 'ස.ἒ':'NotificationCenter.messagePlayingProgressDidChanged',
 '.ᚡ(' : '.isPlayingMessage(', '.Ѓ()':'.isMessagePaused()', '.ᆚ()':'.getPlayingMessageObject()',
 '.ઈ(' : '.seekToProgress(', '.ڦ(' : '.setTextureView(', '.ԙ()':'.cleanup()',
 '.ᲅ()':'.tryResumePausedAudio()', '.ử(' : '.setVoiceMessagesPlaylist(',
 '.ஃ()':'.getId()', '.ㅕ()':'.getDialogId()', '.ƙ()':'.resetPlayingProgress()',
 '.ʥ()':'.isVoiceTranscriptionOpen()', '.ᴆ(' : '.updateButtonState(',
 '.ኀ()':'.updatePlayingMessageProgress()', '.そ(' : '.checkVideoPlayback(',
 '.㑭(' : '.drawRoundProgress(', '.Ȩ()':'.detachRoundVideoContainer()',
 '.ᓃ(' : '.attachRoundVideoContainer(', '.ㅪ()':'.getRoundVideoFrame()',
 '.Ș()':'.getImageWidth()', '.ⱗ()':'.getImageHeight()', '.ṫ()':'.getImageX()', '.ⵃ()':'.getImageY()',
 'hv3.ᬕ(':'LayoutHelper.createFrame(', 'hv3.ᵄ(':'LayoutHelper.createFrame(',
 'this.f395.ᬕ(':'this.f395.setAspectRatio(', 'C3814.m33372(':'FileLog.e(',
}.items():s=s.replace(old,new)
s = s.replace('this.f390.m4050(this.f402, this.f400, false)', 'this.f390.refreshCell(this.f400)')
s = s.replace('nw5Var.f7208', 'nw5Var.getRevealProgress()').replace('nw5Var.f7218', 'nw5Var.getClipTop()').replace('nw5Var.f7216', 'nw5Var.getClipBottom()')
s = s.replace('this.f390.f7208', 'this.f390.getRevealProgress()')
s = re.sub(r'/\* JADX.*?\*/\s*', '', s, flags=re.S)
s = re.sub(r'/\* synthetic \*/\s*', '', s)
s = re.sub(r'\s*// from class: [^\n]+', '', s)
s = re.sub(r'\s*// defpackage[^\n]+', '', s)
mapping = {
 'ay5':'MessageMenuVideoHandoff', 'nw5':'Host', '㓾':'ChatMessageCell', 'ᑐ':'AspectRatioFrameLayout',
 '㢨':'MessageObject', 'ස':'NotificationCenter', 'C0004':'RoundOutline',
 'InterfaceC0005':'CanvasOperation', 'C0006':'VideoHostView', 'ViewOnAttachStateChangeListenerC0007':'DetachListener',
 'f385':'lastRevealProgress','f386':'refreshPending','f387':'container','f388':'active',
 'f389':'videoSize','f390':'host','f391':'returnedToChat','f392':'placeholder',
 'f393':'progressAlpha','f394':'wasStarted','f395':'aspectRatioLayout','f396':'disposed',
 'f397':'videoContainer','f398':'returnRequested','f399':'trackingLayout','f400':'cell',
 'f401':'textureAttached','f402':'chat','f403':'pendingCellPlaybackUpdate',
 'f404':'preDrawListener','f405':'playingMessage','f406':'cellPlaybackUpdated',
 'f407':'textureView','f408':'observing','f411':'screenLocation',
 'm112':'addObservers','m114':'restorePausedPosition','m115':'onPreDraw',
 'm117':'removeObservers','m119':'stopAndRestoreCell','m122':'updateCellPlayback',
 'm125':'wasStarted','m126':'stopTrackingLayout','m127':'drawCellProgress',
 'm128':'matchesMessage','m129':'createVideoViews','m130':'getCell',
 'm131':'syncPlayingProgress','m132':'isPlaying','m133':'checkCellPlayback',
 'm134':'drawProgressOverlay','m135':'requestReturnToChat','m136':'startTrackingLayout',
 'm137':'setProgressAlpha','m138':'updateLayoutIfTracking','m139':'deactivate',
 'm140':'attachTexture','m141':'hideVideoViews','m142':'returnToChat',
 'm143':'captureFrame','m144':'updateVideoLayout','m145':'refreshCell',
 'm146':'getContainer','m147':'refreshCellIfPending','m148':'start','m149':'dispose',
 'm152':'drawWithClip','m153':'drawVideoChild','mo150':'draw',
}
for old,new in mapping.items():
 s = re.sub(r'(?<![\w$])'+re.escape(old)+r'(?![\w$])',lambda _:new,s)
s = s.replace('public class MessageMenuVideoHandoff', 'final class MessageMenuVideoHandoff')
s = s.replace('((AndroidUtilities.roundMessageInset << 1) + i) / i', 'MessageMenuVideoMath.textureScale(i, AndroidUtilities.roundMessageInset)')
s = s.replace('Math.max(0.0f, Math.min(1.0f, f))', 'MessageMenuVideoMath.clampProgress(f)')
s = s.replace('(ArrayList) null', 'null')

pos = s.index('    public float lastRevealProgress;')
s = s[:pos] + '''    interface Host {
        float getRevealProgress();
        float getClipTop();
        float getClipBottom();
        void refreshCell(ChatMessageCell cell);
    }

''' + s[pos:]
header = '''/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (ay5).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 * Main-menu integration and Android device validation remain outstanding.
 */
'''
Path(sys.argv[2]).write_text(header+s)
