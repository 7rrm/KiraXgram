package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.burn.X5BurnConfig;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

/**
 * Settings page of the self-destructing media feature, in the same shape as the other X5 pages
 * (Ghost, Save deleted messages): one account-scoped switch, locked unless the acting account has
 * the full subscription, and a short note that says what the switch does not do.
 */
public class SelfDestructMediaPreferencesEntry extends BaseCGPreferencesEntry {

  private static final int MASTER_ROW = 1;
  private static final int FREEZE_ROW = 2;

  @Override
  protected CharSequence getTitle() {
    return getString(R.string.X5BurnTitle);
  }

  @Override
  protected String getKey() {
    return "self_destruct_media";
  }

  @Override
  public void onResume() {
    super.onResume();
    updateRows(true);
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean access = X5BurnConfig.hasAccess(currentAccount);
    items.add(
        SettingsHelper.asSwitchCG(
                MASTER_ROW,
                SettingsHelper.applyProSpan(getString(R.string.X5BurnTitle), getResourceProvider()),
                getString(R.string.X5BurnSwitchDescription))
            .setChecked(X5BurnConfig.active(currentAccount))
            .setLocked(!access)
            .slug("enabled"));
    items.add(UItem.asShadow(getString(R.string.X5BurnSettingsNote)));

    // The counter freeze lives here, not in Ghost: it is part of what this feature does to a
    // message, and it must be readable next to the explanation of the burn.
    items.add(
        SettingsHelper.asSwitchCG(
                FREEZE_ROW,
                getString(R.string.X5BurnFreezeTitle),
                getString(R.string.X5BurnFreezeDescription))
            .setChecked(X5BurnConfig.freezeSelected(currentAccount))
            .setLocked(!access)
            // same shape as the ghost page: with the feature switch off the freeze keeps the value
            // the user chose, shown dimmed and inert, instead of being silently reset
            .setEnabled(X5BurnConfig.active(currentAccount))
            .slug("freeze"));
    items.add(UItem.asShadow(getString(R.string.X5BurnFreezeNote)));
    items.add(UItem.asShadow(null));
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (item.id != MASTER_ROW && item.id != FREEZE_ROW) return;
    if (!X5BurnConfig.hasAccess(currentAccount)) {
      // locked for this account: shake + the usual "learn more" bulletin, without storing anything
      AndroidUtilities.shakeViewSpring(view);
      BotWebViewVibrationEffect.APP_ERROR.vibrate();
      showDonateBulletin();
      return;
    }
    if (item.id == FREEZE_ROW) {
      if (!X5BurnConfig.active(currentAccount)) {
        return; // dimmed: the feature switch is off, so this choice stays as stored
      }
      X5BurnConfig.setFreeze(currentAccount, !X5BurnConfig.freezeSelected(currentAccount));
    } else {
      X5BurnConfig.set(currentAccount, !X5BurnConfig.selected(currentAccount));
    }
    updateRows(true);
  }
}
