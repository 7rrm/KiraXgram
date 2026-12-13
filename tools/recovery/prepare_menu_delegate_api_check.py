"""LOCAL-ONLY delegate fixture extension, after popup+video+clone preparation.
Interface method signatures are read from the REAL retained ChatMessageCell source.
Collaborator bodies are still fixtures: not a full app or runtime check.
"""
from pathlib import Path
import re
import sys
project=Path(__file__).resolve().parents[2]
base=project/'TMessagesProj/src/main/java'
src=Path(sys.argv[1]).resolve()/'src'
def put(path,text):
 p=src/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text)
def extend(path,marker,text):
 p=src/path;s=p.read_text();assert s.count(marker)==1;p.write_text(s.replace(marker,marker+text))
for name in ['MessageMenuActionRouter','MessageMenuDelegateBridge']:
 path='uz/unnarsx/cherrygram/chats/ui/'+name+'.java'
 put(path,(base/path).read_text())
bridge=(base/'uz/unnarsx/cherrygram/chats/ui/MessageMenuDelegateBridge.java').read_text()
methods=set(re.findall(r'^    @Override\s+public\s+[\w.<>]+\s+(\w+)\(',bridge,re.M))
real=(base/'org/telegram/ui/Cells/ChatMessageCell.java').read_text()
start=real.index('public interface ChatMessageCellDelegate {')
# Only requested signatures are copied, and mismatches fail rather than silently adding guessed methods.
found=set();declarations=[]
for return_type,name,args in re.findall(r'default\s+([\w.<>]+)\s+(\w+)\(([^)]*)\)\s*\{',real[start:]):
 if name not in methods:continue
 found.add(name)
 body=('return '+{'boolean':'false','int':'0'}.get(return_type,'null')+';') if return_type!='void' else ''
 declarations.append('default '+return_type+' '+name+'('+args+') {'+body+'}')
assert found==methods, 'Unmatched real API declarations: '+str(methods-found)
p=src/'org/telegram/ui/Cells/ChatMessageCell.java'
p.write_text(p.read_text().replace('default boolean canPerformActions() {return false;}',''))
extend('org/telegram/ui/Cells/ChatMessageCell.java','public interface ChatMessageCellDelegate {','\n'.join(declarations))
extend('org/telegram/ui/Cells/ChatMessageCell.java','package org.telegram.ui.Cells;','''
import java.util.ArrayList;import android.graphics.RectF;import org.telegram.tgnet.TLRPC;import org.telegram.tgnet.TLObject;
''')
# Preserve actual inheritance required by ChatActivity.findMessageCell.
p=src/'org/telegram/ui/Cells/ChatMessageCell.java';p.write_text(p.read_text().replace('ChatMessageCell extends View','ChatMessageCell extends BaseCell'))
put('org/telegram/ui/Cells/BaseCell.java','''package org.telegram.ui.Cells;
public class BaseCell extends android.view.View {public BaseCell(android.content.Context c) {super(c);}}
''')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','''
 public org.telegram.ui.ActionBar.ActionBarPopupWindow scrimPopupWindow;
 public org.telegram.ui.Cells.BaseCell findMessageCell(int id,boolean visible) {return null;}
''')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','''public static class TextLayoutBlock {} public int type; public static final int TYPE_ARTICLE=36;
 public boolean needDrawShareButton() {return false;} public boolean isMusic() {return false;}
 public boolean isVoice() {return false;} public boolean isRoundVideo() {return false;}
 public boolean isPhoto() {return false;} public boolean isVideo() {return false;}''')
extend('org/telegram/tgnet/TLRPC.java','public class TLRPC {','public static class Chat {} public static class User {} public static class Document {} public static class WebPage {} public static class PollAnswer {}')
put('org/telegram/tgnet/TLObject.java','package org.telegram.tgnet;public class TLObject {}')
