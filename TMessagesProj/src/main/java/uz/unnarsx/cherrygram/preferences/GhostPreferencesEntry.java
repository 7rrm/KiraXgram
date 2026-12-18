package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.DialogsActivity;
import uz.unnarsx.cherrygram.ghost.X5GhostConfig;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class GhostPreferencesEntry extends BaseCGPreferencesEntry {
  private static final String[] KEYS = {
    X5GhostConfig.MASTER,
    X5GhostConfig.READ,
    X5GhostConfig.STORIES,
    X5GhostConfig.TYPING,
    X5GhostConfig.ONLINE,
    X5GhostConfig.OFFLINE,
    X5GhostConfig.AFTER_SEND
  };
  private static final int[] LABELS = {
    R.string.X5GhostMaster,
    R.string.X5GhostRead,
    R.string.X5GhostStories,
    R.string.X5GhostTyping,
    R.string.X5GhostOnline,
    R.string.X5GhostOffline,
    R.string.X5GhostAfterSend
  };
  private final long dialog;

  public GhostPreferencesEntry() {
    this(0);
  }

  public GhostPreferencesEntry(long dialog) {
    this.dialog = dialog;
  }

  @Override
  protected CharSequence getTitle() {
    return getString(dialog == 0 ? R.string.X5GhostTitle : R.string.X5GhostChatExceptions);
  }

  @Override
  protected String getKey() {
    return "ghost";
  }

  @Override
  public void onResume() {
    super.onResume();
    updateRows(true);
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean access = X5GhostConfig.hasAccess(currentAccount);
    boolean active = X5GhostConfig.active(currentAccount);
    if (dialog != 0) {
      items.add(
          SettingsHelper.asSwitchCG(30, getString(R.string.X5GhostAllowRead))
              .setChecked(X5GhostConfig.dialogException(currentAccount, dialog, true))
              .setEnabled(active));
      items.add(
          SettingsHelper.asSwitchCG(31, getString(R.string.X5GhostAllowTyping))
              .setChecked(X5GhostConfig.dialogException(currentAccount, dialog, false))
              .setEnabled(active));
      items.add(UItem.asShadow(getString(R.string.X5GhostExceptionInfo)));
      return;
    }
    items.add(
        SettingsHelper.asSwitchCG(
                1,
                SettingsHelper.applyProSpan(
                    getString(R.string.X5GhostMaster), getResourceProvider()))
            .setChecked(active)
            .setLocked(!access)
            .slug("enabled"));
    items.add(UItem.asShadow(getString(R.string.X5GhostWarning)));
    for (int i = 1; i < KEYS.length; i++) {
      UItem row =
          i == 6
              ? SettingsHelper.asSwitchCG(
                  i + 1, getString(LABELS[i]), getString(R.string.X5GhostAfterSendInfo))
              : SettingsHelper.asSwitchCG(i + 1, getString(LABELS[i]));
      items.add(row.setChecked(X5GhostConfig.selected(currentAccount, KEYS[i])).setEnabled(active));
    }
    items.add(UItem.asShadow(null));
    items.add(UItem.asHeader(getString(R.string.X5GhostExceptions)));
    items.add(
        SettingsHelper.asSwitchCG(20, getString(R.string.X5GhostPrivateRead))
            .setChecked(X5GhostConfig.scope(currentAccount, true, true))
            .setEnabled(active));
    items.add(
        SettingsHelper.asSwitchCG(21, getString(R.string.X5GhostPrivateTyping))
            .setChecked(X5GhostConfig.scope(currentAccount, true, false))
            .setEnabled(active));
    items.add(
        SettingsHelper.asSwitchCG(22, getString(R.string.X5GhostGroupRead))
            .setChecked(X5GhostConfig.scope(currentAccount, false, true))
            .setEnabled(active));
    items.add(
        SettingsHelper.asSwitchCG(23, getString(R.string.X5GhostGroupTyping))
            .setChecked(X5GhostConfig.scope(currentAccount, false, false))
            .setEnabled(active));
    items.add(UItem.asShadow(getString(R.string.X5GhostExceptionInfo)));
    items.add(
        UItem.asButton(24, R.drawable.x5_ghost, getString(R.string.X5GhostChatExceptions))
            .setEnabled(active));
    items.add(UItem.asShadow(null));
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (!X5GhostConfig.hasAccess(currentAccount)) {
      if (item.id == 1) {
        AndroidUtilities.shakeViewSpring(view);
        BotWebViewVibrationEffect.APP_ERROR.vibrate();
        showDialog(
            new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(getString(R.string.X5GhostFullSubscription))
                .setMessage(getString(R.string.X5GhostAccessInfo))
                .setPositiveButton(getString(R.string.OK), null)
                .create());
      }
      return;
    }
    if (item.id != 1 && !X5GhostConfig.active(currentAccount)) return;
    if (item.id >= 1 && item.id <= KEYS.length) {
      String key = KEYS[item.id - 1];
      X5GhostConfig.set(currentAccount, key, !X5GhostConfig.selected(currentAccount, key));
    } else if (item.id >= 20 && item.id <= 23) {
      boolean priv = item.id < 22, read = item.id % 2 == 0;
      X5GhostConfig.setScope(
          currentAccount, priv, read, !X5GhostConfig.scope(currentAccount, priv, read));
    } else if (item.id == 30 || item.id == 31) {
      boolean read = item.id == 30;
      X5GhostConfig.setException(
          currentAccount,
          dialog,
          read,
          !X5GhostConfig.dialogException(currentAccount, dialog, read));
    } else if (item.id == 24) {
      Bundle args = new Bundle();
      args.putBoolean("onlySelect", true);
      args.putBoolean("cgPrefs", true);
      args.putBoolean("allowGlobalSearch", false);
      args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
      args.putBoolean("resetDelegate", false);
      args.putBoolean("closeFragment", true);
      DialogsActivity picker = new DialogsActivity(args);
      picker.setDelegate(
          (fragment, dids, message, param, notify, date, repeat, topics) -> {
            if (dids.isEmpty()) return false;
            long did = dids.get(0).dialogId;
            fragment.finishFragment();
            presentFragment(new GhostPreferencesEntry(did));
            return true;
          });
      presentFragment(picker);
    }
    updateRows(true);
  }
}
