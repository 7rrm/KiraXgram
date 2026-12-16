/* Adapted for X5Gram from exteraless/exteraless, commit 13ffa838d1cc8ac34a297913e44b6fd6c8cb8516.
 * Original source and licensing: https://github.com/exteraless/exteraless .
 * Changes: independent X5Gram configuration, full-subscription gates and host integration.
 */
package uz.unnarsx.cherrygram.material;

import android.content.Context;
import android.os.Bundle;

import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AudioPlayerAlert;

import uz.unnarsx.cherrygram.material.MaterialConfig;

public final class Md3Player {

    private Md3Player() {
    }

    public static boolean enabled() {
        return MaterialConfig.md3Player();
    }

    public static boolean miniEnabled() {
        return MaterialConfig.md3MiniPlayer();
    }

    private static boolean handles(MessageObject messageObject) {
        return enabled() && messageObject != null && messageObject.isMusic();
    }

    public static BottomSheet create(Context context, Theme.ResourcesProvider resourcesProvider) {
        if (handles(MediaController.getInstance().getPlayingMessageObject())) {
            if (PlayerSheet.instance != null) {
                PlayerSheet.instance.dismissImmediately();
            }
            PlayerSheet sheet = new PlayerSheet(context, resourcesProvider);
            android.app.Activity activity = org.telegram.messenger.AndroidUtilities.findActivity(context);
            if (activity != null) {
                PlayerMiniView source = PlayerMiniView.findTransitionSource(activity);
                if (source != null && source.canTransition()) sheet.setTransitionSource(source);
            }
            return sheet;
        }
        return new AudioPlayerAlert(context, resourcesProvider);
    }

    public static void open(BaseFragment fragment, PlayerMiniView source) {
        if (fragment == null || fragment.getParentActivity() == null) {
            return;
        }
        MessageObject messageObject = MediaController.getInstance().getPlayingMessageObject();
        if (messageObject == null) {
            return;
        }
        BottomSheet sheet = create(fragment.getParentActivity(), fragment.getResourceProvider());
        if (sheet instanceof PlayerSheet && source != null && source.canTransition()) {
            ((PlayerSheet) sheet).setTransitionSource(source);
        }
        fragment.showDialog(sheet);
    }

    public static boolean hidesContextPlayer(BaseFragment fragment, MessageObject messageObject) {
        if (!miniEnabled() || fragment == null || messageObject == null || !messageObject.isMusic()) {
            return false;
        }
        Bundle args = fragment.getArguments();
        return (fragment instanceof org.telegram.ui.ChatActivity && ((org.telegram.ui.ChatActivity) fragment).hasMaterialMiniPlayer()) || (args != null && args.getBoolean("hasMainTabs", false));
    }
}
