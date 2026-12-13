/* Compile-only Java caller contract for ChatActivity's recovered helper.
 * Never execute against android.jar; this is not an Android integration test.
 */
package uz.unnarsx.cherrygram.chats.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatScrimPopupContainerLayout;
import org.telegram.ui.Components.ReactionsContainerLayout;

final class MessageMenuMainApiFixture {
    static void compileContract(Context context, ChatActivity chat, Activity activity,
            View source, Canvas canvas, MotionEvent event, MessageObject message,
            Theme.ResourcesProvider provider, ChatScrimPopupContainerLayout container,
            ReactionsContainerLayout reactions, ActionBarPopupWindow.ActionBarPopupWindowLayout popup) {
        MessageMenuHelper helper = MessageMenuHelper.getInstance(0);
        boolean enabled = helper.allowNewMessageMenu() && helper.allowNewMessageMenu(message);
        boolean nativeBlur = MessageMenuHelper.useNativeBlur();
        boolean right = MessageMenuHelper.isMenuOnRight(source, message);
        int color = MessageMenuHelper.getMessageMenuGapColor(provider);
        long delay = MessageMenuHelper.LONG_PRESS_DURATION + helper.getLongPressDuration() + helper.getCloseAnimationDuration();
        ActionBarPopupWindow.GapView gap = helper.createGap(context, provider);
        boolean showGap = helper.showGap();
        boolean longPress = helper.openMenuByLongPress();
        helper.setMessagePressed(source, true);
        helper.activatePress(source);
        helper.releasePress(source);
        helper.applyPressScale(canvas, source);
        boolean selected = helper.checkMenuTextSelectionTap(event);
        boolean captured = helper.onChatListTouchEvent(event);
        boolean cancel = helper.takeChatListCancel();
        helper.createMenu(chat, source, container, reactions, message, popup);
        helper.hideMessageView(source, chat, chat.chatAdapter, activity, true);
        helper.hideMessageView(source, chat, chat.chatAdapter, activity, false, false);
        helper.drawCopyInChat(canvas, source);
        helper.runAfterMenuClosed(() -> {});
        MessageMenuHelper.MaxHeightLinearLayout limited = new MessageMenuHelper.MaxHeightLinearLayout(context);
        limited.setMaxHeight(300);
        limited.setMaxWidth(200);
    }
}
