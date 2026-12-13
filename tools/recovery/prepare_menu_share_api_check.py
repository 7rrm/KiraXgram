"""LOCAL-ONLY share/StoryRecorder collaborator fixtures after media preparation.
This checks signatures and Java typing only; not real Android/Telegram integration.
"""
from pathlib import Path
import sys
project=Path(__file__).resolve().parents[2]
base=project/'TMessagesProj/src/main/java'
src=Path(sys.argv[1]).resolve()/'src'
def put(path,text):
 p=src/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text)
def extend(path,marker,text):
 p=src/path;s=p.read_text();assert s.count(marker)==1;p.write_text(s.replace(marker,marker+text))
path='uz/unnarsx/cherrygram/chats/ui/MessageMenuShare.java'
put(path,(base/path).read_text())
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public long getGroupId() {return 0;}')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','''
 public androidx.collection.LongSparseArray<org.telegram.messenger.MessageObject.GroupedMessages> groupedMessagesMap;
 public org.telegram.messenger.MessagesController getMessagesController() {return null;}

 public android.view.View getFragmentView() {return null;} public int getClassGuid() {return 0;}
''')
extend('org/telegram/messenger/MessagesController.java','public class MessagesController {','public boolean storiesEnabled() {return false;} public org.telegram.tgnet.TLRPC.Chat getChat(Long id) {return null;}')
extend('org/telegram/messenger/ChatObject.java','public class ChatObject {','public static boolean isChannel(org.telegram.tgnet.TLRPC.Chat c) {return false;}')
extend('org/telegram/messenger/AndroidUtilities.java','public class AndroidUtilities {','public static void requestAdjustResize(android.app.Activity a,int guid) {} public static void setAdjustResizeToNothing(android.app.Activity a,int guid) {}')
extend('org/telegram/messenger/UserConfig.java','public class UserConfig {','public long getClientUserId() {return 0;}')
p=src/'org/telegram/tgnet/TLRPC.java';s=p.read_text().replace('public static class Chat {}','public static class Chat {public String title;}').replace('public class TLRPC {','public class TLRPC {public static class Dialog {public long id;} public static class TL_forumTopic {}');p.write_text(s)
p=src/'org/telegram/messenger/R.java';s=p.read_text().replace('public static class string {','public static class string {public static int RepostedToProfile,RepostedToChannelProfile;').replace('public static class raw {','public static class raw {public static int contact_check;');p.write_text(s)
extend('org/telegram/ui/Components/BulletinFactory.java','public class BulletinFactory {','public boolean showForwardedBulletinWithTag(long id,int count) {return false;}')
p=src/'org/telegram/ui/Components/BulletinFactory.java';p.write_text(p.read_text().replace('public static class Bulletin {','public static class Bulletin {public void show() {}'))
p=src/'org/telegram/ui/Components/ChatActivityEnterView.java';p.write_text(p.read_text().replace('public class ChatActivityEnterView {','public class ChatActivityEnterView {public int getVisibility() {return 0;}'))
put('androidx/collection/LongSparseArray.java','''package androidx.collection;public class LongSparseArray<T> {
 public T get(long id) {return null;} public int size() {return 0;} public T valueAt(int index) {return null;}}
''')
put('org/telegram/ui/Cells/ShareDialogCell.java','''package org.telegram.ui.Cells;public class ShareDialogCell extends android.view.View {
 public ShareDialogCell(android.content.Context c) {super(c);}}
''')
extend('org/telegram/ui/Components/UndoView.java','public class UndoView {','public static final int ACTION_FWD_MESSAGES=53; public void showWithAction(long id,int action,Object info,Object info2,Runnable r,Runnable cancel) {}')
put('org/telegram/ui/Components/ShareAlert.java','''package org.telegram.ui.Components;
public class ShareAlert extends android.app.Dialog {
 protected int currentAccount;protected boolean includeStoryFromMessage;
 public ShareAlert(android.content.Context c,org.telegram.ui.ChatActivity chat,java.util.ArrayList<org.telegram.messenger.MessageObject> m,
 String s,String s2,boolean channel,String s3,String s4,boolean a,boolean b,boolean story,Integer i,org.telegram.ui.ActionBar.Theme.ResourcesProvider p) {super(c);}
 public void dismissInternal() {} protected void onShareStory(android.view.View v) {}
 protected void onSend(androidx.collection.LongSparseArray<org.telegram.tgnet.TLRPC.Dialog> d,int n,org.telegram.tgnet.TLRPC.TL_forumTopic t,boolean show) {}}
''')
put('org/telegram/ui/Stories/recorder/StoryEntry.java','''package org.telegram.ui.Stories.recorder;public class StoryEntry {
 public static boolean canRepostMessage(org.telegram.messenger.MessageObject m) {return false;}
 public static StoryEntry repostMessage(java.util.ArrayList<org.telegram.messenger.MessageObject> m) {return null;}}
''')
put('org/telegram/ui/Stories/recorder/StoryRecorder.java','''package org.telegram.ui.Stories.recorder;
public class StoryRecorder {
 public interface CloseListener {void run(Long time,Runnable close,Boolean sent,Long dialogId);}
 public static StoryRecorder getInstance(android.app.Activity a,int account) {return null;}
 public void setOnPrepareCloseListener(CloseListener listener) {} public void replaceSourceView(SourceView source) {}
 public void openRepost(SourceView source,StoryEntry entry) {}
 public static class SourceView {
 public static SourceView fromShareCell(org.telegram.ui.Cells.ShareDialogCell cell) {return null;}}}
''')
path='uz/unnarsx/cherrygram/chats/ui/MessageMenuCloneOwner.java'
put(path,(base/path).read_text())
for name in ['MessageMenuScrollMath','MessageMenuScrollView']:
 path='uz/unnarsx/cherrygram/chats/ui/'+name+'.java'
 put(path,(base/path).read_text())
put('org/telegram/ui/Components/ReactionsContainerLayout.java','''package org.telegram.ui.Components;
public class ReactionsContainerLayout extends android.view.View {
 public ReactionsContainerLayout(android.content.Context c) {super(c);}}
''')
extend('org/telegram/ui/ActionBar/ActionBarPopupWindow.java','public static class ActionBarPopupWindowLayout extends FrameLayout {','public android.widget.LinearLayout getLinearLayout() {return null;}')
