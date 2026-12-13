"""LOCAL-ONLY fixture extension for the recovered menu video handoff.
Run prepare_menu_popup_api_check.py SCRATCH first, then this script ONCE.
The actual AspectRatioFrameLayout and handoff compile against real Android.
MediaController, cell, notifications and other Telegram collaborators are fixtures:
this is not Android integration, a device test, or a full build.
"""
from pathlib import Path
import sys
project = Path(__file__).resolve().parents[2]
base = project / 'TMessagesProj/src/main/java'
src = Path(sys.argv[1]).resolve() / 'src'

def put(path, text):
    p = src / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text)

def extend(path, marker, text):
    p = src / path
    s = p.read_text()
    assert s.count(marker) == 1
    p.write_text(s.replace(marker, marker + text))

for name in ['uz/unnarsx/cherrygram/chats/ui/MessageMenuVideoMath.java',
             'uz/unnarsx/cherrygram/chats/ui/MessageMenuVideoHandoff.java',
             'org/telegram/ui/AspectRatioFrameLayout.java']:
    put(name, (base / name).read_text())
extend('org/telegram/messenger/AndroidUtilities.java', 'public class AndroidUtilities {', '''
 public static android.graphics.Point displaySize=new android.graphics.Point();
 public static int statusBarHeight,navigationBarHeight,roundMessageInset;
 public static int roundPlayingMessageSize(boolean side,boolean compact) {return 100;}
''')
extend('org/telegram/messenger/MessageObject.java', 'public class MessageObject {', '''
 public float audioProgress;public int audioProgressSec,audioPlayerDuration;
 public long getDialogId() {return 0;} public void resetPlayingProgress() {}
 public boolean isVoiceTranscriptionOpen() {return false;}
''')
extend('org/telegram/messenger/ImageReceiver.java', 'public class ImageReceiver {', '''
 public float getImageWidth() {return 0;} public float getImageHeight() {return 0;}
 public float getImageX() {return 0;} public float getImageY() {return 0;}
''')
extend('org/telegram/ui/ChatActivity.java', 'public class ChatActivity {', '''
 public android.content.Context getContext() {return null;} public int getCurrentAccount() {return 0;}
 public android.graphics.Bitmap getRoundVideoFrame() {return null;}
 public void detachRoundVideoContainer() {} public void attachRoundVideoContainer(android.graphics.Bitmap b) {}
''')
extend('org/telegram/ui/Cells/ChatMessageCell.java', 'public class ChatMessageCell extends View {', '''
 public org.telegram.messenger.ImageReceiver getPhotoImage() {return null;}
 public void updatePlayingMessageProgress() {} public void updateButtonState(boolean a,boolean b,boolean c) {}
 public void checkVideoPlayback(boolean a,android.graphics.Bitmap b) {}
 public void drawRoundProgress(android.graphics.Canvas c) {}
''')
put('org/telegram/messenger/FileLog.java', 'package org.telegram.messenger;public class FileLog {public static void e(Throwable t) {}}')
put('org/telegram/messenger/NotificationCenter.java', '''package org.telegram.messenger;
public class NotificationCenter {
 public static int messagePlayingDidStart,messagePlayingDidReset,messagePlayingPlayStateChanged,messagePlayingProgressDidChanged;
 public interface NotificationCenterDelegate {void didReceivedNotification(int id,int account,Object... args);}
 public static NotificationCenter getInstance(int a) {return null;}
 public void addObserver(Object o,int id) {} public void removeObserver(Object o,int id) {}
}''')
put('org/telegram/messenger/MediaController.java', '''package org.telegram.messenger;
import android.view.TextureView;import android.widget.FrameLayout;import org.telegram.ui.AspectRatioFrameLayout;
public class MediaController {
 public static MediaController getInstance() {return null;} public MessageObject getPlayingMessageObject() {return null;}
 public boolean isPlayingMessage(MessageObject m) {return false;} public boolean isMessagePaused() {return false;}
 public boolean seekToProgress(MessageObject m,float f) {return false;} public void cleanup() {}
 public void tryResumePausedAudio() {} public void setVoiceMessagesPlaylist(java.util.ArrayList<MessageObject> a,boolean b) {}
 public void setTextureView(TextureView t,AspectRatioFrameLayout a,FrameLayout c,boolean s) {}
}''')
put('org/telegram/ui/Components/LayoutHelper.java', '''package org.telegram.ui.Components;
import android.widget.FrameLayout;
public class LayoutHelper {
 public static FrameLayout.LayoutParams createFrame(int w,float h) {return null;}
 public static FrameLayout.LayoutParams createFrame(int w,int h,int g) {return null;}
}''')
