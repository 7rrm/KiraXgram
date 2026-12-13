"""Prepare a LOCAL-ONLY popup signature check against a real Android jar.
Telegram collaborators below are fixtures, NOT real integration or rendering tests.
Usage: python tools/recovery/prepare_menu_popup_api_check.py SCRATCH
Then: javac -cp ANDROID_JAR -d SCRATCH/classes $(find SCRATCH/src -name '*.java')
"""
from pathlib import Path
import sys

project = Path(__file__).resolve().parents[2]
src = Path(sys.argv[1]).resolve() / 'src'

def put(path, text):
    target = src / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(text)

package = 'uz/unnarsx/cherrygram/chats/ui/'
name = 'MessageMenuPopupContainer.java'
put(package + name, (project / 'TMessagesProj/src/main/java' / package / name).read_text())
put(package + 'RecoveredMenuMaterial.java', '''package uz.unnarsx.cherrygram.chats.ui;
import android.graphics.*;
import org.telegram.ui.ActionBar.Theme;
class RecoveredMenuMaterial {
 RecoveredMenuMaterial(Object p) {}
 static Object createProvider(Theme.ResourcesProvider p) {return null;}
 void draw(Canvas c, RectF r, float radius, float alpha) {}
}''')
put('org/telegram/messenger/AndroidUtilities.java', '''package org.telegram.messenger;
public class AndroidUtilities {public static int dp(float v) {return (int)v;}}''')
put('org/telegram/ui/ActionBar/Theme.java', '''package org.telegram.ui.ActionBar;
public class Theme {
 public interface ResourcesProvider {}
 public static int key_actionBarDefaultSubmenuItem;
 public static int getColor(int k, ResourcesProvider p) {return 0;}
 public static int multAlpha(int c,float a) {return c;}
 public static boolean isCurrentThemeDay() {return false;}
}''')
put('org/telegram/ui/Components/PopupSwipeBackLayout.java', '''package org.telegram.ui.Components;
import android.content.Context;import android.widget.FrameLayout;
public class PopupSwipeBackLayout extends FrameLayout {
 public PopupSwipeBackLayout(Context c) {super(c);}
 public boolean stickToRight;
 public void setForegroundOnGlass(boolean b) {}
 public interface OnSwipeBackProgressListener {void onSwipeBackProgress(PopupSwipeBackLayout l,float t,float p);}
 public void addOnSwipeBackProgressListener(OnSwipeBackProgressListener l) {}
}''')
put('org/telegram/ui/Components/ItemOptions.java', '''package org.telegram.ui.Components;
public class ItemOptions {public static void setGapBackgroundColor(android.view.ViewGroup v,int c) {}}''')
put('org/telegram/ui/ActionBar/ActionBarPopupWindow.java', '''package org.telegram.ui.ActionBar;
import android.content.Context;import android.widget.FrameLayout;
import org.telegram.ui.Components.PopupSwipeBackLayout;
public class ActionBarPopupWindow {
 public static class ActionBarPopupWindowLayout extends FrameLayout {
  public ActionBarPopupWindowLayout(Context c) {super(c);}
  public boolean swipeBackGravityRight;
  public float getBackScaleX() {return 1;} public float getBackScaleY() {return 1;}
  public PopupSwipeBackLayout getSwipeBack() {return null;}
  public void updateRadialSelectors() {}
 }
}''')
name = 'MessageMenuSelectionController.java'
put(package + name, (project / 'TMessagesProj/src/main/java' / package / name).read_text())
put('org/telegram/messenger/AndroidUtilities.java', '''package org.telegram.messenger;
public class AndroidUtilities {
 public static int dp(float v) {return (int)v;}
 public static void cancelRunOnUIThread(Runnable r) {}
 public static void runOnUIThread(Runnable r,long delay) {}
}''')
put('org/telegram/ui/ChatActivity.java', '''package org.telegram.ui;
import org.telegram.ui.Cells.TextSelectionHelper;import org.telegram.ui.Components.UndoView;
public class ChatActivity {
 public TextSelectionHelper.ChatListTextSelectionHelper createMessageMenuTextSelectionHelper() {return null;}
 public void createUndoView() {} public UndoView getUndoView() {return null;}
 public void closeMenu() {}
}''')
put('org/telegram/ui/Components/UndoView.java', '''package org.telegram.ui.Components;
public class UndoView {public static final int ACTION_TEXT_COPIED=58;
 public void showWithAction(long id,int action,Runnable r) {}}
''')
put('org/telegram/ui/Cells/TextSelectionHelper.java', '''package org.telegram.ui.Cells;
import android.view.*;import android.content.Context;
public class TextSelectionHelper {
 public static class Callback {public void onStateChanged(boolean s) {} public void onTextCopied() {}}
 public class TextSelectionOverlay extends View {
  public TextSelectionOverlay(Context c) {super(c);} public boolean checkOnTap(MotionEvent e) {return false;}
 }
 public static class ChatListTextSelectionHelper extends TextSelectionHelper {
  public TextSelectionOverlay getOverlayView(Context c) {return null;}
  public void setParentView(ViewGroup v) {} public void setCallback(Callback c) {}
  public View getSelectedCell() {return null;} public boolean isInSelectionMode() {return false;}
  public void stopScrolling() {} public void onParentScrolled() {}
  public void clear(boolean instant) {} public void cancelAllAnimators() {}
  public void cancelTextSelectionRunnable() {}
 }
}''')
name = 'MessageMenuAlbumView.java'
put(package + name, (project / 'TMessagesProj/src/main/java' / package / name).read_text())
put('org/telegram/messenger/MessageObject.java', '''package org.telegram.messenger;
import java.util.ArrayList;
public class MessageObject {
 public int getId() {return 0;}
 public static class GroupedMessagePosition {public int flags;public boolean last;public byte minX,minY;}
 public static class GroupedMessages {public ArrayList<MessageObject> messages=new ArrayList<>();}
}''')
put('org/telegram/messenger/ImageReceiver.java', '''package org.telegram.messenger;
public class ImageReceiver {
 public void setImageY(float y) {} public void setAlpha(float a) {}
 public void setVisible(boolean v,boolean i) {} public boolean draw(android.graphics.Canvas c) {return true;}
}''')
put('org/telegram/ui/Cells/ChatMessageCell.java', '''package org.telegram.ui.Cells;
import android.content.Context;import android.graphics.Canvas;import android.view.View;
import org.telegram.messenger.MessageObject;import org.telegram.messenger.ImageReceiver;
public class ChatMessageCell extends View {
 public ChatMessageCell(Context c) {super(c);}
 public interface ChatMessageCellDelegate {}
 public static class TransitionParams {public float deltaBottom;public boolean wasDraw;}
 public int starsPriceTopPadding;
 public MessageObject getMessageObject() {return null;}
 public MessageObject.GroupedMessages getCurrentMessagesGroup() {return null;}
 public MessageObject.GroupedMessagePosition getCurrentPosition() {return null;}
 public ChatMessageCellDelegate getDelegate() {return null;}
 public void setDelegate(ChatMessageCellDelegate d) {}
 public int getBackgroundDrawableLeft() {return 0;} public int getBackgroundDrawableRight() {return 0;}
 public int getBackgroundDrawableTop() {return 0;} public int getBackgroundDrawableBottom() {return 0;}
 public int getLayoutHeight() {return 0;} public float getPaddingTopAnimated() {return 0;}
 public TransitionParams getTransitionParams() {return null;} public ImageReceiver getAvatarImage() {return null;}
 public boolean drawPinnedBottom() {return false;} public boolean isPinnedTop() {return false;}
 public boolean isPinnedBottom() {return false;} public boolean drawBackgroundInParent() {return false;}
 public boolean hasOutboundsContent() {return false;} public boolean isDrawNameLayout() {return false;}
 public int captionFlag() {return 8;}
 public void drawTime(Canvas c,float a,boolean p) {} public void drawNamesLayout(Canvas c,float a) {}
 public void drawReactionsLayout(Canvas c,float a,Integer o) {} public void drawCommentLayout(Canvas c,float a) {}
 public void drawCaptionLayout(Canvas c,boolean s,float a) {}
 public void drawBackground(Canvas c,int l,int t,int r,int b,boolean p,boolean q,boolean s,int k) {}
 public void drawBackgroundInternal(Canvas c,boolean p) {} public void drawOutboundsContent(Canvas c) {}
}''')
