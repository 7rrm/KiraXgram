"""LOCAL-ONLY media collaborator fixtures after popup/video/clone/delegate/photo.
No stub below is app code. This is a narrow compilation, NOT Android integration.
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
for name in ['MessageMenuMediaFiles','MessageMenuMediaOpener']:
 path='uz/unnarsx/cherrygram/chats/ui/'+name+'.java'
 put(path,(base/path).read_text())
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','''
 public boolean putInDownloadsStore,openedInViewer;public float forceSeekTo;
 public org.telegram.tgnet.TLRPC.Document getDocument() {return null;}
 public org.telegram.tgnet.TLRPC.InputStickerSet getInputStickerSet() {return null;}
 public static org.telegram.tgnet.TLRPC.InputStickerSet getInputStickerSet(org.telegram.tgnet.TLRPC.Document d) {return null;}
 public static String findAnimatedEmojiEmoticon(org.telegram.tgnet.TLRPC.Document d) {return null;}
 public static boolean isAnimatedEmoji(org.telegram.tgnet.TLRPC.Document d) {return false;}
 public boolean isAnimatedEmoji() {return false;} public boolean isAnimatedAnimatedEmoji() {return false;}
 public boolean isPremiumSticker() {return false;} public boolean isWebpageDocument() {return false;}
 public boolean isGif() {return false;} public double getDuration() {return 0;}
 public int getVideoStartsTimestamp() {return 0;} public String getDocumentName() {return null;}
 public boolean canPreviewDocument() {return false;}
''')
extend('org/telegram/tgnet/TLRPC.java','public class TLRPC {','public static class InputStickerSet {} public static class DocumentAttribute {public int w,h;} public static class TL_documentAttributeImageSize extends DocumentAttribute {}')
p=src/'org/telegram/tgnet/TLRPC.java';s=p.read_text().replace('public static class Document extends TLObject {','public static class Document extends TLObject {public java.util.ArrayList<DocumentAttribute> attributes;').replace('public static class Message {','public static class Message {public String attachPath;');p.write_text(s)
extend('org/telegram/messenger/MediaController.java','public class MediaController {','public void cleanupPlayer(boolean a,boolean b,boolean c,boolean d) {} public void resetGoingToShowMessageObject() {}')
extend('org/telegram/messenger/FileLoader.java','public class FileLoader {','public void setLoadingVideoForPlayer(org.telegram.tgnet.TLRPC.Document d,boolean p) {} public java.io.File getPathToMessage(org.telegram.tgnet.TLRPC.Message m) {return null;}')
extend('org/telegram/messenger/ChatObject.java','public class ChatObject {','public static boolean canSendStickers(org.telegram.tgnet.TLRPC.Chat c) {return false;}')
extend('org/telegram/messenger/AndroidUtilities.java','public class AndroidUtilities {','public static void openForView(MessageObject m,android.app.Activity a,org.telegram.ui.ActionBar.Theme.ResourcesProvider p,boolean b) {}')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','''
 public static final int MODE_SCHEDULED=1;
 public int scrollToPositionOnRecreate;
 public java.util.ArrayList<org.telegram.messenger.MessageObject> messages;
 public org.telegram.ui.EmojiAnimationsOverlay emojiAnimationsOverlay;
 public org.telegram.messenger.FileLoader getFileLoader() {return null;}
 public int getChatMode() {return 0;} public long getTopicId() {return 0;} public long getDialogId() {return 0;}
 public org.telegram.tgnet.TLRPC.User getCurrentUser() {return null;}
 public void restartSticker(org.telegram.ui.Cells.ChatMessageCell cell) {}
 public org.telegram.ui.Components.RecyclerListView getChatListView() {return null;}
 public boolean isKeyboardVisible() {return false;}
 public void alertUserOpenError(org.telegram.messenger.MessageObject m) {}
 public boolean presentFragment(ThemePreviewActivity f) {return false;}
''')
put('org/telegram/ui/Components/RecyclerListView.java','package org.telegram.ui.Components;public class RecyclerListView {public void cancelClickRunnables(boolean b) {}}')
extend('org/telegram/ui/PhotoViewer.java','public class PhotoViewer {','''
 public void setParentActivity(ChatActivity c,org.telegram.ui.ActionBar.Theme.ResourcesProvider p) {}
 public void setParentChatActivity(ChatActivity c) {}
 public boolean openPhoto(java.util.ArrayList<org.telegram.messenger.MessageObject> m,int i,long d,long merge,long topic,EmptyPhotoViewerProvider p) {return false;}
 public boolean openPhoto(org.telegram.messenger.MessageObject m,ChatActivity c,long d,long merge,long topic,EmptyPhotoViewerProvider p) {return false;}
''')
extend('org/telegram/ui/ActionBar/Theme.java','public class Theme {','public static class ThemeInfo {} public static ThemeInfo applyThemeFile(java.io.File f,String n,Object t,boolean p) {return null;}')
put('org/telegram/ui/ThemePreviewActivity.java','package org.telegram.ui;public class ThemePreviewActivity {public ThemePreviewActivity(org.telegram.ui.ActionBar.Theme.ThemeInfo t) {}}')
put('org/telegram/messenger/DownloadController.java','package org.telegram.messenger;public class DownloadController {public static DownloadController getInstance(int a) {return null;} public int canDownloadMedia(org.telegram.tgnet.TLRPC.Message m) {return 0;}}')
put('org/telegram/messenger/ApplicationLoader.java','package org.telegram.messenger;public class ApplicationLoader {public static String getApplicationId() {return null;}}')
put('androidx/core/content/FileProvider.java','package androidx.core.content;public class FileProvider {public static android.net.Uri getUriForFile(android.content.Context c,String a,java.io.File f) {return null;}}')
put('org/telegram/ui/EmojiAnimationsOverlay.java','''package org.telegram.ui;public class EmojiAnimationsOverlay {
 public boolean supports(String e) {return false;} public boolean onTapItem(org.telegram.ui.Cells.ChatMessageCell c,org.telegram.ui.ChatActivity a,boolean b) {return false;}}
''')
put('org/telegram/ui/Components/EmojiPacksAlert.java','''package org.telegram.ui.Components;public class EmojiPacksAlert extends android.app.Dialog {
 public EmojiPacksAlert(org.telegram.ui.ChatActivity c,android.app.Activity a,org.telegram.ui.ActionBar.Theme.ResourcesProvider p,java.util.ArrayList<org.telegram.tgnet.TLRPC.InputStickerSet> s) {super(a);}
 public void setCalcMandatoryInsets(boolean b) {}}
''')
put('org/telegram/ui/Components/StickersAlert.java','''package org.telegram.ui.Components;public class StickersAlert extends android.app.Dialog {
 public StickersAlert(android.app.Activity a,org.telegram.ui.ChatActivity c,org.telegram.tgnet.TLRPC.InputStickerSet s,Object d,ChatActivityEnterView e,org.telegram.ui.ActionBar.Theme.ResourcesProvider p,boolean b) {super(a);}
 public void setCalcMandatoryInsets(boolean b) {}}
''')
put('uz/unnarsx/cherrygram/core/configs/backup/BackupHelper.java','''package uz.unnarsx.cherrygram.core.configs.backup;public class BackupHelper {
 public static final BackupHelper INSTANCE=new BackupHelper();public void importSettings(java.io.File f,android.content.Context c) {}}
''')
path='uz/unnarsx/cherrygram/chats/ui/MessageMenuCloneFactory.java'
put(path,(base/path).read_text())
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','public org.telegram.messenger.ChatMessageSharedResources sharedResources;')
extend('org/telegram/ui/Cells/ChatMessageCell.java','public class ChatMessageCell extends BaseCell {','''
 public boolean isChat;
 public void copyVisiblePartTo(ChatMessageCell c) {} public void copyParamsTo(ChatMessageCell c) {}
 public void copySpoilerEffect2AttachIndexFrom(ChatMessageCell c) {}
 public void setAvatar(org.telegram.messenger.MessageObject m) {} public void setFullyDraw(boolean b) {}
 public void freezeCell(boolean b) {}
 public void setCurrentMessagesGroup(org.telegram.messenger.MessageObject.GroupedMessages g) {}
 public void setCurrentPosition(org.telegram.messenger.MessageObject.GroupedMessagePosition p) {}
''')
