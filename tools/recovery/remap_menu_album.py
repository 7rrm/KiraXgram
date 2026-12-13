"""Remap targeted sv5 JADX output into the grouped-message menu snapshot.
Usage: python tools/recovery/remap_menu_album.py RAW_SV5 OUTPUT
The delegate bridge remains supplied by the owning menu through a typed factory.
"""
from pathlib import Path
import re
import sys

s = Path(sys.argv[1]).read_text()
s = s.replace('package defpackage;', 'package uz.unnarsx.cherrygram.chats.ui;')
s = s.replace('import org.telegram.ui.ChatActivity;', 'import org.telegram.ui.Cells.ChatMessageCell;')
s = s.replace('import org.telegram.messenger.C0706;', 'import org.telegram.messenger.MessageObject;')
s = s.replace('C0706.C0711', 'MessageObject.GroupedMessages').replace('C0706.C0710', 'MessageObject.GroupedMessagePosition')
s = s.replace('import org.telegram.messenger.AbstractC0671;', 'import org.telegram.messenger.AndroidUtilities;')
s = s.replace('import org.telegram.tgnet.ConnectionsManager;\n', '')
s = s.replace('ConnectionsManager.DEFAULT_DATACENTER_ID', 'Integer.MAX_VALUE')
s = s.replace('C2482.InterfaceC2488', 'ChatMessageCell.ChatMessageCellDelegate')
s = re.sub(r'/\* JADX.*?\*/\s*', '', s, flags=re.S)
# Replace the bridge-dependent method, leaving the real delegate behavior to the owner.
start = s.index('    public void m21684(')
end = s.index('    public boolean m21685(', start)
s = s[:start] + '''    public interface CellLocator {
        ChatMessageCell findCell(int messageId);
        void getCellLocation(ChatMessageCell cell, int[] location);
        View getHostView();
    }

    public interface DelegateFactory {
        ChatMessageCell.ChatMessageCellDelegate create(ChatMessageCell cell,
                ChatMessageCell.ChatMessageCellDelegate original, CellLocator locator);
    }

    public void bindDelegates(DelegateFactory factory) {
        if (!originalDelegates.isEmpty()) return;
        for (Object object : cells) {
            ChatMessageCell cell = (ChatMessageCell) object;
            originalDelegates.add(cell.getDelegate());
            cell.setDelegate(factory.create(cell, cell.getDelegate(), cellLocator));
        }
    }

''' + s[end:]
replacements = {
 'sv5':'MessageMenuAlbumView', 'C2482':'ChatMessageCell', 'C1537':'AlbumCellLocator', '㨍':'CellLocator',
 'f19973':'albumWidth','f19974':'originTop','f19975':'originalDelegates','f19976':'originLeft',
 'f19977':'bubbleBounds','f19978':'parentLocation','f19979':'albumHeight','f19980':'cells',
 'f19981':'sourceParent','f19982':'touchCell','f19983':'hitLocation','f19984':'cellLocator',
 'm21679':'create','m21680':'drawCellLayer','m21682':'containsScreenPoint',
 'm21683':'updateOrigin','m21685':'containsCell','m21686':'getSourceLocationOnScreen',
 'm21687':'restoreDelegates','m21688':'findCell','m21689':'getCellLocation','m21690':'getHostView',
 'm12232':'getId','m11508':'dp', 'AbstractC0671':'AndroidUtilities',
 'f12148':'messages','f12118':'flags','f12121':'last','f12138':'minX','f12128':'minY',
 'm24917':'drawTime','m24651':'drawNamesLayout','m24749':'drawReactionsLayout',
 'm24765':'drawCommentLayout','m24677':'drawCaptionLayout','m24757':'drawBackground',
 'm24727':'isPinnedTop','m24931':'isPinnedBottom','m24732':'drawBackgroundInParent',
 'm24695':'drawBackgroundInternal','m24856':'hasOutboundsContent','m24854':'drawOutboundsContent',
 'm24689':'drawPinnedBottom','m2888':'setImageY','m3037':'setVisible','m3032':'draw',
 'm24919':'isDrawNameLayout','m24970':'captionFlag',
}
for old,new in replacements.items():
 s = re.sub(r'(?<![\w$])'+re.escape(old)+r'(?![\w$])',lambda _:new,s)
s = s.replace('public class MessageMenuAlbumView', 'final class MessageMenuAlbumView')
s = s.replace('ArrayList originalDelegates', 'ArrayList<ChatMessageCell.ChatMessageCellDelegate> originalDelegates')
s = s.replace('ArrayList cells', 'ArrayList<ChatMessageCell> cells')
s = re.sub(r'ArrayList (arrayList\d*)', r'ArrayList<ChatMessageCell> \1', s)
s = s.replace('new ArrayList()', 'new ArrayList<>()')
header = '''/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram reconstruction/adaptation from the 11.7.0 APK (sv5).
 * See LICENSE (GNU GPL v3 or later), ADDITIONAL_TERMS.md and APK_RECOVERY.md.
 * Not yet integrated with the missing main menu; Android rendering remains untested.
 */
'''
Path(sys.argv[2]).write_text(header+s)
