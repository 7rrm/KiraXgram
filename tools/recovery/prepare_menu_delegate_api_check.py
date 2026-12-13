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
path='uz/unnarsx/cherrygram/chats/ui/MessageMenuTodoPolicy.java'
put(path,(base/path).read_text())
extend('org/telegram/ui/Cells/ChatMessageCell.java','package org.telegram.ui.Cells;','import org.telegram.tgnet.tl.TL_keyboard;import android.text.style.CharacterStyle;')
extend('org/telegram/ui/Cells/ChatMessageCell.java','public class ChatMessageCell extends BaseCell {','public void startProgressUpdater() {} public MessageObject getPrimaryMessageObject() {return null;}')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public boolean isForwarded() {return false;} public boolean canCompleteTodo() {return false;} public org.telegram.tgnet.TLRPC.Peer getFromPeer() {return null;}')
extend('org/telegram/messenger/AndroidUtilities.java','public class AndroidUtilities {','''
 public static void runOnUIThread(Runnable r) {}
 public static CharSequence replaceTags(String s) {return s;}
 public static CharSequence premiumText(String s,Runnable r) {return s;}
''')
extend('org/telegram/tgnet/TLRPC.java','public class TLRPC {','public static class TodoItem {} public static class ChatFull {} public static class Peer {} public static class Reaction {} public static class ReactionCount {public Reaction reaction;}')
extend('org/telegram/messenger/MediaController.java','public class MediaController {','''
 public boolean playMessage(MessageObject m) {return false;} public boolean playMessage(MessageObject m,boolean s) {return false;}
 public boolean setPlaylist(java.util.ArrayList<MessageObject> m,MessageObject c,long d,boolean load,Object params) {return false;}
''')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','''
 public android.view.View bottomChannelButtonsLayout;
 public ChatActivityAdapter chatAdapter;
 public static class ChatActivityAdapter {
  public boolean isFiltered; public java.util.ArrayList<org.telegram.messenger.MessageObject> getMessages() {return null;}
 }
 public long getMergeDialogId() {return 0;} public boolean isInPreviewMode() {return false;}
 public boolean isQuickRepliesOrWelcomeMessagesMode() {return false;}
 public android.app.Activity getParentActivity() {return null;}
 public void didPressMessageUrl(android.text.style.CharacterStyle u,boolean l,org.telegram.messenger.MessageObject m,org.telegram.ui.Cells.ChatMessageCell c) {}
 public org.telegram.ui.Components.ChatActivityEnterView getChatActivityEnterView() {return null;}
 public Object makeProgressForBotButton(org.telegram.ui.Cells.ChatMessageCell c,String u) {return null;}
 public org.telegram.messenger.UserConfig getUserConfig() {return null;}
 public org.telegram.messenger.SendMessagesHelper getSendMessagesHelper() {return null;}
 public org.telegram.tgnet.TLRPC.Chat getCurrentChat() {return null;}
 public org.telegram.tgnet.TLRPC.ChatFull getCurrentChatInfo() {return null;}
 public android.app.Dialog showDialog(android.app.Dialog d) {return d;}
 public void selectReaction(android.view.View c,org.telegram.messenger.MessageObject m,Object r,Object v,float x,float y,
 org.telegram.ui.Components.Reactions.ReactionsLayoutInBubble.VisibleReaction reaction,boolean a,boolean b,boolean d,boolean e) {}
''')
put('org/telegram/messenger/UserConfig.java','package org.telegram.messenger;public class UserConfig {public boolean isPremium() {return false;}}')
put('org/telegram/messenger/SendMessagesHelper.java','''package org.telegram.messenger;public class SendMessagesHelper {
 public int toggleTodo(long sendAs,MessageObject m,org.telegram.tgnet.TLRPC.TodoItem t,boolean enabled,Runnable r) {return 0;}}
''')
put('org/telegram/messenger/ChatObject.java','''package org.telegram.messenger;public class ChatObject {
 public static long getSendAsPeerId(org.telegram.tgnet.TLRPC.Chat c,org.telegram.tgnet.TLRPC.ChatFull f,boolean i) {return 0;}}
''')
put('org/telegram/messenger/DialogObject.java','''package org.telegram.messenger;public class DialogObject {
 public static long getPeerDialogId(org.telegram.tgnet.TLRPC.Peer p) {return 0;} public static String getName(int a,long id) {return null;}}
''')
put('org/telegram/messenger/LocaleController.java','''package org.telegram.messenger;public class LocaleController {
 public static String formatString(int id,Object... args) {return null;} public static String getString(int id) {return null;}}
''')
put('org/telegram/messenger/R.java','''package org.telegram.messenger;public class R {
 public static class string {public static int TodoCompleteForbiddenForward,TodoCompleteForbidden,TodoPremiumRequired;}
 public static class raw {public static int passcode_lock_close,star_premium_2;}}
''')
put('org/telegram/ui/Components/BulletinFactory.java','''package org.telegram.ui.Components;public class BulletinFactory {
 public static BulletinFactory of(org.telegram.ui.ChatActivity c) {return null;}
 public Bulletin createSimpleBulletin(int r,CharSequence text) {return null;}
 public static class Bulletin {public void show(boolean animated) {}}}
''')
put('org/telegram/ui/Components/Premium/PremiumFeatureBottomSheet.java','''package org.telegram.ui.Components.Premium;
public class PremiumFeatureBottomSheet extends android.app.Dialog {
 public PremiumFeatureBottomSheet(org.telegram.ui.ChatActivity c,int feature,boolean b) {super(c.getContext());}}
''')
put('org/telegram/ui/PremiumPreviewFragment.java','package org.telegram.ui;public class PremiumPreviewFragment {public static final int PREMIUM_FEATURE_TODO=39;}')
put('org/telegram/ui/Components/ChatActivityEnterView.java','''package org.telegram.ui.Components;public class ChatActivityEnterView {
 public boolean didPressedBotButton(org.telegram.tgnet.tl.TL_keyboard.KeyboardButtonProto b,
 org.telegram.messenger.MessageObject m,org.telegram.messenger.MessageObject r,Object progress) {return false;}}
''')
put('org/telegram/ui/Components/Reactions/ReactionsLayoutInBubble.java','''package org.telegram.ui.Components.Reactions;
public class ReactionsLayoutInBubble {public static class VisibleReaction {
 public static VisibleReaction fromTL(org.telegram.tgnet.TLRPC.Reaction r) {return null;}}}
''')
buttons=['TL_inlineButtonTypeUrl','TL_inlineButtonTypeSwitchInline','TL_inlineButtonTypeCallback',
'TL_inlineButtonTypeGame','TL_inlineButtonTypeBuy','TL_inlineButtonTypeUrlAuth','TL_inlineButtonTypeUserProfile',
'TL_buttonTypeRequestPeer','TL_inlineButtonTypeCopy']
put('org/telegram/tgnet/tl/TL_keyboard.java', 'package org.telegram.tgnet.tl;public class TL_keyboard {public static class KeyboardButtonProto {} public static class ButtonTypeProto {}'+''.join('public static class '+n+' extends ButtonTypeProto {public String url;}' for n in buttons)+'}')
put('org/telegram/messenger/utils/tlutils/TLKeyboardHelper.java','''package org.telegram.messenger.utils.tlutils;
import org.telegram.tgnet.tl.TL_keyboard;
public class TLKeyboardHelper {
 public static <T extends TL_keyboard.ButtonTypeProto> T getType(TL_keyboard.KeyboardButtonProto b,Class<T> t) {return null;}
 public static <T extends TL_keyboard.ButtonTypeProto> boolean isType(TL_keyboard.KeyboardButtonProto b,Class<T> t) {return false;}}
''')
