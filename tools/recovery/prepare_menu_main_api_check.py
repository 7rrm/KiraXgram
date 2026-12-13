"""LOCAL ONLY: coordinator API fixtures, not an Android app/integration build.
Run after transition fixtures. Production source is never rewritten here.
"""
from pathlib import Path
import sys
project=Path(__file__).resolve().parents[2]
base=project/'TMessagesProj/src/main/java'
src=Path(sys.argv[1]).resolve()/'src'
def put(path,text):
 p=src/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text)
def extend(path,marker,text):
 p=src/path;s=p.read_text();assert s.count(marker)==1,(path,marker);p.write_text(s.replace(marker,marker+text))
for name in ['MessageMenuHelper','WindowBlurHelper']:
 path='uz/unnarsx/cherrygram/chats/ui/'+name+'.java'
 put(path,(base/path).read_text())
extend('org/telegram/messenger/UserConfig.java','public class UserConfig {','public static final int MAX_ACCOUNT_COUNT=20;')
extend('org/telegram/ui/ActionBar/Theme.java','public static class ThemeInfo {','public boolean isMonet() {return false;}')
extend('org/telegram/ui/ActionBar/Theme.java','public class Theme {','public static ThemeInfo getActiveTheme() {return null;}')
extend('org/telegram/ui/ActionBar/ActionBarPopupWindow.java','public class ActionBarPopupWindow {','''
 public static class GapView extends FrameLayout {
 public GapView(Context c,int color) {super(c);} public GapView(Context c,Theme.ResourcesProvider p) {super(c);}}
''')
extend('org/telegram/ui/ActionBar/ActionBarPopupWindow.java','public static class ActionBarPopupWindowLayout extends FrameLayout {','public android.graphics.Rect getPadding() {return null;}')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','''
 public android.view.View contentView;
 public boolean isPeerNoForwards() {return false;}
 public float getChatListViewPadding() {return 0;}
 public void invalidateGlassBlurSources() {}
 public uz.unnarsx.cherrygram.chats.helpers.ChatsHelper getChatsHelper() {return null;}
 public org.telegram.messenger.MessageObject.GroupedMessages getValidGroupedMessage(org.telegram.messenger.MessageObject m) {return null;}
''')
put('uz/unnarsx/cherrygram/chats/helpers/ChatsHelper.java','''package uz.unnarsx.cherrygram.chats.helpers;
public class ChatsHelper {public CharSequence getMessageCaption(org.telegram.messenger.MessageObject m,org.telegram.messenger.MessageObject.GroupedMessages g) {return null;}}
''')
put('org/telegram/ui/ActionBar/ActionBar.java','package org.telegram.ui.ActionBar;public class ActionBar {public static int getCurrentActionBarHeight() {return 0;}}')
put('org/telegram/ui/Components/ChatScrimPopupContainerLayout.java','''package org.telegram.ui.Components;
public class ChatScrimPopupContainerLayout extends android.widget.LinearLayout {
 public ChatScrimPopupContainerLayout(android.content.Context c) {super(c);}
 public void setPopupWindowLayout(org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout p) {}
 public android.view.View getBottomView() {return null;}}
''')
put('org/telegram/ui/Cells/ChatActionCell.java','''package org.telegram.ui.Cells;
public class ChatActionCell extends BaseCell {
 public interface ChatActionCellDelegate {}
 public ChatActionCell(android.content.Context c,boolean b,org.telegram.ui.ActionBar.Theme.ResourcesProvider p) {super(c);}
 public ChatActionCellDelegate getDelegate() {return null;}
 public void setDelegate(ChatActionCellDelegate d) {} public void setMessageObject(org.telegram.messenger.MessageObject m) {}}
''')
extend('org/telegram/messenger/AndroidUtilities.java','public class AndroidUtilities {','public static void hideKeyboard(android.view.View v) {}')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public CharSequence caption;public boolean isOutOwner() {return false;}')
extend('org/telegram/tgnet/TLRPC.java','public static class Message {','public Object action;public boolean noforwards;public long grouped_id,dialog_id;public String message;')
extend('org/telegram/tgnet/TLRPC.java','public class TLRPC {','public static class TL_messageActionSetMessagesTTL {} public static class TL_chatReactionsSome {public java.util.ArrayList<Object> reactions;}')
extend('org/telegram/tgnet/TLRPC.java','public static class ChatFull {','public Object available_reactions;public boolean paid_reactions_available;')
extend('org/telegram/messenger/MessagesController.java','public class MessagesController {','public org.telegram.tgnet.TLRPC.ChatFull getChatFull(long id) {return null;}')
extend('org/telegram/messenger/MediaController.java','public class MediaController {','public void cleanupPlayer(boolean a,boolean b) {}')
extend('org/telegram/ui/Components/ChatActivityEnterView.java','public class ChatActivityEnterView {','public void openKeyboard() {}')
# This fixture must be a View as the real RecyclerListView is; earlier checks only needed cancellation.
put('org/telegram/ui/Components/RecyclerListView.java','''package org.telegram.ui.Components;
public class RecyclerListView extends android.view.View {public RecyclerListView(android.content.Context c) {super(c);} public void cancelClickRunnables(boolean b) {}}
''')
put('uz/unnarsx/cherrygram/core/configs/CherrygramMessagesConfig.java','''package uz.unnarsx.cherrygram.core.configs;
public class CherrygramMessagesConfig {
 public static final CherrygramMessagesConfig INSTANCE=new CherrygramMessagesConfig();
 public boolean vA() {return false;}
 public boolean getBlurMessageMenuBackground() {return false;} public boolean getMsgMenuNativeBlur() {return false;}
 public boolean getMsgMenuOpenByLongPress() {return false;} public boolean getFixMsgMenuAnimation() {return false;}
 public boolean getMsgMenuShowWholeAlbum() {return false;} public boolean getRememberKeyboardState() {return false;}}
''')
put('uz/unnarsx/cherrygram/premium/PremiumLicense.java','''package uz.unnarsx.cherrygram.premium;
public class PremiumLicense {public static final String FEATURE_IOS_MESSAGE_MENU="ios_message_menu";public static boolean isFeatureUnlocked(String feature) {return false;}}
''')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','public org.telegram.ui.Components.inset.WindowInsetsStateHolder windowInsetsStateHolder;')
put('org/telegram/ui/Components/inset/WindowInsetsStateHolder.java','package org.telegram.ui.Components.inset;public class WindowInsetsStateHolder {public float getHolderAnimatedImeBottomInset() {return 0;}}')
extend('org/telegram/ui/ChatActivity.java','public class ChatActivity {','''
 public static final int MODE_SAVED=3;
 public int getThemedColor(int k) {return 0;}
 public org.telegram.tgnet.TLRPC.UserFull getCurrentUserInfo() {return null;}
''')
extend('org/telegram/messenger/AndroidUtilities.java','public class AndroidUtilities {','public static CharSequence replaceTags(CharSequence t) {return t;}')
extend('org/telegram/messenger/MessageObject.java','public class MessageObject {','public boolean isSent() {return false;}public boolean isEditing() {return false;}public boolean isSendError() {return false;}')
extend('org/telegram/messenger/MessagesController.java','public class MessagesController {','public boolean isChatNoForwards(org.telegram.tgnet.TLRPC.Chat c) {return false;}')
extend('org/telegram/tgnet/TLRPC.java','public static class Chat {','public boolean megagroup;')
extend('org/telegram/tgnet/TLRPC.java','public static class Message {','public long errorNewPriceStars,errorAllowedPriceStars;')
extend('org/telegram/tgnet/TLRPC.java','public class TLRPC {','public static class UserFull {public boolean noforwards_peer_enabled,noforwards_my_enabled;}')
extend('org/telegram/messenger/R.java','public static class string {','public static int ForwardsRestrictedInfoBot,ForwardsRestrictedInfoChannel,ForwardsRestrictedInfoGroup,ForwardsRestrictedInfoUserBecauseUser,ForwardsRestrictedInfoUserBecauseYou,ForwardsRestrictedInfoUser;')
extend('org/telegram/ui/Components/ChatScrimPopupContainerLayout.java','public class ChatScrimPopupContainerLayout extends android.widget.LinearLayout {','public void applyViewBottom(android.widget.FrameLayout v) {}')
extend('org/telegram/messenger/DialogObject.java','public class DialogObject {','public static String getShortName(org.telegram.tgnet.TLRPC.User u) {return null;}')
put('org/telegram/messenger/UserObject.java','package org.telegram.messenger;public class UserObject {public static final long VERIFY=489000L;}')
extend('org/telegram/messenger/LocaleController.java','public class LocaleController {','public static String formatPluralString(String key,int number,Object... args) {return null;}')
put('org/telegram/ui/Stars/StarsIntroActivity.java','package org.telegram.ui.Stars;public class StarsIntroActivity {public static CharSequence replaceStars(CharSequence t) {return t;}}')
put('uz/unnarsx/cherrygram/chats/ui/GlassPopupBackground.java','''package uz.unnarsx.cherrygram.chats.ui;
public class GlassPopupBackground extends android.graphics.drawable.ColorDrawable {
 public GlassPopupBackground(Object c,android.graphics.Rect p,float r) {}
 public static Object colors(org.telegram.ui.ActionBar.Theme.ResourcesProvider p) {return null;}}
''')
