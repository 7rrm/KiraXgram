"""Extract/remap nw5$ந from combined classes3+classes6 targeted JADX output.
Usage: python tools/recovery/remap_menu_clone.py RAW OUTPUT
Owner/delegate wiring remains a typed Host contract, not a placeholder owner.
"""
from pathlib import Path
import re
import sys
raw=Path(sys.argv[1]).read_text()
s=raw[raw.index('    public class C0287 extends C3223 {'):raw.index('    /* JADX INFO: renamed from: nw5$ະ,')]
s=s.replace('    public class C0287 extends C3223 {','final class MessageMenuCloneCell extends ChatMessageCell {')
s=s.replace('public C0287(nw5 nw5Var, Context context, int i, boolean z, C3421 c3421, ѥ.ᒌ r12, final ChatActivity chatActivity)',
 'MessageMenuCloneCell(Host nw5Var, Context context, int i, boolean z, ChatMessageSharedResources c3421, Theme.ResourcesProvider r12, final ChatActivity chatActivity)')
a=s.index('            nw5Var.f8628 = new Runnable()')
b=s.index('            this.f8646 =',a)
s=s[:a]+'            nw5Var.setCancelTouch(this::cancelTouch);\n'+s[b:]
s=s.replace('this.f7954.', 'MessageMenuCloneCell.this.')
s=s.replace('C0493.InterfaceC0498','NotificationCenter.NotificationCenterDelegate')
s=s.replace('C0493.m6408(', 'NotificationCenter.getInstance(').replace('.m6426(', '.addObserver(').replace('.m6443(', '.removeObserver(').replace('C0493.f10508', 'NotificationCenter.voiceTranscriptionUpdate')
s=s.replace('㗡.DEFAULT','CubicBezierInterpolator.DEFAULT').replace('㗡 r13','CubicBezierInterpolator r13')
s=s.replace('㜃','AnimatedColor')
s=s.replace('this.avatarDrawable.ⷊ()', 'this.avatarDrawable.getColor()').replace('this.avatarDrawable.ᵄ()', 'this.avatarDrawable.getColor2()').replace('this.avatarDrawable.መ(', 'this.avatarDrawable.setColor(')
s=s.replace('.ஓ(', '.set(')
s=s.replace('C0658.C0660','MessagesController.PeerColors').replace('C0658.C0688','MessagesController.PeerColor').replace('C0658.m9942(', 'MessagesController.getInstance(').replace('C0658 ', 'MessagesController ').replace('.f12166', '.peerColors').replace('.m11283(', '.getColor(').replace('.m11380()', '.getColor1()')
s=s.replace('ѥ.ۈ', 'Theme.keys_avatar_background').replace('ѥ.ャ', 'Theme.keys_avatar_background2')
s=s.replace('ₜ.ᖡ(', 'AvatarDrawable.getPeerColorIndex(').replace('ₜ.㐹(', 'AvatarDrawable.getColorIndex(')
s=s.replace('AbstractC0762.m12327(', 'AndroidUtilities.lerp(').replace('AbstractC0762.m12426(', 'AndroidUtilities.dp(')
s=s.replace('AbstractC0762.f13210','AndroidUtilities.displaySize').replace('AbstractC0762.f13248','AndroidUtilities.statusBarHeight').replace('AbstractC0762.f13207','AndroidUtilities.navigationBarHeight')
s=s.replace('getDelegate().mo2687()', 'getDelegate().canPerformActions()')
s=s.replace('cy5Var.m735(', 'cy5Var.forwardTouch(').replace('cy5Var.m736()', 'cy5Var.cancelPendingSelection()')
s=s.replace('jw5.m2208(this.f8644.getCurrentAccount()).m2258()', 'this.f8648.isSelectionEnabled()')
s=s.replace('this.f8648.m3458(chatActivity, this, false)', 'this.f8648.refreshCell(this)')
for field,method in {'f8631':'getSelectionController','f8634':'getAvatarClipBottom','f8636':'getAvatarClipProgress','f8630':'getAvatarAlpha','f8638':'isClippingDisabled','f8629':'getRevealProgress','f8639':'getClipTop','f8637':'getClipBottom','f8633':'isAlbumClipped','f8635':'getClipPath'}.items():
 s=s.replace('this.f8648.'+field, 'this.f8648.'+method+'()').replace('nw5Var.'+field, 'nw5Var.'+method+'()')
s=re.sub(r'/\* JADX.*?\*/\s*','',s,flags=re.S)
s=re.sub(r'/\* synthetic \*/\s*','',s)
s=re.sub(r'\s*// (from class:|org\.telegram\.messenger|defpackage)[^\n]*','',s)
mapping={'nw5':'Host','C0799.C0803':'MessageObject.GroupedMessagePosition','C0799':'MessageObject','C3223':'ChatMessageCell','cy5':'MessageMenuSelectionController',
 'f8641':'avatarLocation','f8642':'secondColor','f8643':'firstColor','f8644':'chat','f8645':'clipLocation','f8646':'transcriptionObserver','f8647':'touchCancelled','f8648':'host',
 'm3460':'dispatchInteractiveTouch','m3462':'cancelTouch','m3463':'drawAlbumCell','m3464':'onTranscriptionUpdated','m3465':'drawCellContent',
 'm29211':'checkTextBlockMotionEvent','m29166':'checkReactionsTouchEvent','m29204':'checkSpoilersMotionEvent','m29162':'checkNameMotionEvent','m29310':'checkPhotoImageMotionEvent','m29274':'checkBotButtonMotionEvent','m29399':'checkPollButtonMotionEvent',
 'm29161':'getThemedColor','m29172':'drawPinnedBottom','m29137':'checkTextSelectionAlways','m29199':'hasOwnLongPressAction',
 'm29240':'drawBackground','m29210':'isPinnedTop','m29414':'isPinnedBottom','m29400':'drawTime','m29402':'isDrawNameLayout','m29134':'drawNamesLayout','m29453':'captionFlag','m29160':'drawCaptionLayout','m29232':'drawReactionsLayout','m29248':'drawCommentLayout',
 'm13153':'getId','m13339':'getDialogId','f13431':'flags','f13434':'last','f13451':'minX','f13441':'minY',
 'm3913':'getImageHeight','m3793':'getImageWidth','m3898':'getImageX','m3816':'setImageCoords','m3861':'setRoundRadius','m3951':'setVisible','m3946':'draw'}
# Nested type must be replaced before token-level substitutions.
s=s.replace('C0799.C0803', 'MessageObject.GroupedMessagePosition')
for old,new in mapping.items():s=re.sub(r'(?<![\w$])'+re.escape(old)+r'(?![\w$])',lambda _:new,s)
start=s.index('\n',s.index('final class MessageMenuCloneCell'))+1
s=s[:start]+'''
    interface Host extends MessageMenuVideoHandoff.Host {
        void setCancelTouch(Runnable runnable);
        MessageMenuSelectionController getSelectionController();
        boolean isSelectionEnabled();
        boolean isClippingDisabled();
        boolean isAlbumClipped();
        float getAvatarAlpha();
        float getAvatarClipBottom();
        float getAvatarClipProgress();
        Path getClipPath();
    }
''' +s[start:]
header='''/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (nw5$ந).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 * Owner/delegate integration and Android device validation remain outstanding.
 */
package uz.unnarsx.cherrygram.chats.ui;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.MotionEvent;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatMessageSharedResources;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.AnimatedColor;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.CubicBezierInterpolator;
'''
Path(sys.argv[2]).write_text(header+s)
