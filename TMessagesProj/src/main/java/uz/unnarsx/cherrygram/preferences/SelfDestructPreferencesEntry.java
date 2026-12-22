package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.selfdestruct.X5SelfDestructConfig;

/** Not linked from settings until the corresponding media paths are complete. */
public final class SelfDestructPreferencesEntry extends BaseCGPreferencesEntry {
    private static final String[] KEYS = {
        X5SelfDestructConfig.MASTER, X5SelfDestructConfig.PHOTO, X5SelfDestructConfig.VIDEO,
        X5SelfDestructConfig.VOICE, X5SelfDestructConfig.ROUND
    };
    private static final int[] LABELS = {
        R.string.X5SelfDestructMaster, R.string.X5SelfDestructPhoto,
        R.string.X5SelfDestructVideo, R.string.X5SelfDestructVoice,
        R.string.X5SelfDestructRound
    };

    @Override protected CharSequence getTitle() { return getString(R.string.X5SelfDestructTitle); }
    @Override protected String getKey() { return "self_destruct"; }

    @Override public void onResume() {
        super.onResume();
        updateRows(true);
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        boolean access = X5SelfDestructConfig.hasAccess(currentAccount);
        boolean active = access && X5SelfDestructConfig.selected(currentAccount, X5SelfDestructConfig.MASTER);
        items.add(SettingsHelper.asSwitchCG(1, SettingsHelper.applyProSpan(
                getString(LABELS[0]), getResourceProvider()))
                .setChecked(active).setLocked(!access).slug("enabled"));
        items.add(UItem.asShadow(getString(R.string.X5SelfDestructManualInfo)));
        for (int i = 1; i < KEYS.length; i++) {
            items.add(SettingsHelper.asSwitchCG(i + 1, getString(LABELS[i]))
                    .setChecked(X5SelfDestructConfig.selected(currentAccount, KEYS[i]))
                    .setEnabled(active).slug(KEYS[i]));
        }
        items.add(UItem.asShadow(null));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        if (!X5SelfDestructConfig.hasAccess(currentAccount)) {
            if (item.id == 1) {
                AndroidUtilities.shakeViewSpring(view);
                BotWebViewVibrationEffect.APP_ERROR.vibrate();
                showDonateBulletin();
            }
            return;
        }
        if (item.id < 1 || item.id > KEYS.length) return;
        if (item.id != 1 && !X5SelfDestructConfig.selected(currentAccount, X5SelfDestructConfig.MASTER)) return;
        String key = KEYS[item.id - 1];
        X5SelfDestructConfig.set(currentAccount, key, !X5SelfDestructConfig.selected(currentAccount, key));
        updateRows(true);
    }
}
