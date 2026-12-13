"""LOCAL-ONLY clone signature fixtures. Run popup then video fixture preparation first.
No generated collaborator here is app code. No full integration/runtime claim.
"""
from pathlib import Path
import sys
project=Path(__file__).resolve().parents[2]
src=Path(sys.argv[1]).resolve()/'src'
def put(path,text):
 p=src/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text)
def extend(path,marker,text):
 p=src/path;s=p.read_text();assert s.count(marker)==1;p.write_text(s.replace(marker,marker+text))
name='uz/unnarsx/cherrygram/chats/ui/MessageMenuCloneCell.java'
put(name,(project/'TMessagesProj/src/main/java'/name).read_text())
extend('org/telegram/messenger/AndroidUtilities.java','public class AndroidUtilities {','public static float lerp(float a,float b,float t) {return a+(b-a)*t;}')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public int overrideLinkColor;public org.telegram.tgnet.TLRPC.Message messageOwner;')
extend('org/telegram/messenger/NotificationCenter.java','public class NotificationCenter {','public static int voiceTranscriptionUpdate;')
extend('org/telegram/messenger/ImageReceiver.java','public class ImageReceiver {','''
 public void setImageCoords(float x,float y,float w,float h) {} public void setRoundRadius(int r) {}
''')
extend('org/telegram/ui/ActionBar/Theme.java','public class Theme {','public static int[] keys_avatar_background,keys_avatar_background2;')
extend('org/telegram/ui/Cells/ChatMessageCell.java','public class ChatMessageCell extends View {','''
 protected org.telegram.ui.Components.AvatarDrawable avatarDrawable;
 public ChatMessageCell(Context c,int a,boolean b,org.telegram.messenger.ChatMessageSharedResources s,org.telegram.ui.ActionBar.Theme.ResourcesProvider p) {super(c);}
 public int getThemedColor(int key) {return 0;}
 protected boolean checkTextBlockMotionEvent(android.view.MotionEvent e) {return false;}
 protected boolean checkReactionsTouchEvent(android.view.MotionEvent e) {return false;}
 public boolean checkSpoilersMotionEvent(android.view.MotionEvent e,int n) {return false;}
 protected boolean checkNameMotionEvent(android.view.MotionEvent e) {return false;}
 protected boolean checkPhotoImageMotionEvent(android.view.MotionEvent e) {return false;}
 protected boolean checkBotButtonMotionEvent(android.view.MotionEvent e) {return false;}
 protected boolean checkPollButtonMotionEvent(android.view.MotionEvent e) {return false;}
 public boolean checkTextSelectionAlways(android.view.MotionEvent e) {return false;}
 public boolean hasOwnLongPressAction() {return false;}
''')
extend('org/telegram/ui/Cells/ChatMessageCell.java','public interface ChatMessageCellDelegate {','default boolean canPerformActions() {return false;}')
put('org/telegram/messenger/ChatMessageSharedResources.java','package org.telegram.messenger;public class ChatMessageSharedResources {}')
put('org/telegram/messenger/MessagesController.java','''package org.telegram.messenger;
public class MessagesController {
 public static MessagesController getInstance(int a) {return null;} public PeerColors peerColors;
 public static class PeerColors {public PeerColor getColor(int i) {return null;}}
 public static class PeerColor {public int getColor1() {return 0;}}
}''')
put('org/telegram/tgnet/TLRPC.java','''package org.telegram.tgnet;public class TLRPC {
 public static class Message {public String voiceTranscription;public boolean voiceTranscriptionOpen,voiceTranscriptionFinal;}
}''')
put('org/telegram/ui/Components/AvatarDrawable.java','''package org.telegram.ui.Components;
public class AvatarDrawable {
 public int getColor() {return 0;} public int getColor2() {return 0;} public void setColor(int a,int b) {}
 public static int getPeerColorIndex(int c) {return 0;} public static int getColorIndex(long id) {return 0;}
}''')
put('org/telegram/ui/Components/AnimatedColor.java','''package org.telegram.ui.Components;
public class AnimatedColor {
 public AnimatedColor(android.view.View v,long delay,long duration,android.animation.TimeInterpolator t) {}
 public int set(int c) {return c;}
}''')
put('org/telegram/ui/Components/CubicBezierInterpolator.java','''package org.telegram.ui.Components;
public class CubicBezierInterpolator implements android.animation.TimeInterpolator {
 public static final CubicBezierInterpolator DEFAULT=new CubicBezierInterpolator();
 public float getInterpolation(float x) {return x;}
}''')
