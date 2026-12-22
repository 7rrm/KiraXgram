package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.selfsave.SelfSaveConfig;

/**
 * "حفظ الذاتية" (Self-save) settings.
 * Per-account, master toggle + 4 per-type sub-keys (photos/videos/voice/round).
 * All keys default to OFF. Access requires the subscription of the account itself.
 * Unsubscribed: master is locked — tapping it shows the bottom donate bulletin
 * (not a modal), and the sub-keys are disabled and unclickable.
 * Master on → sub-keys enabled. Master off → preserve type choices, disabled.
 * No extra illustrations or images beyond the existing patterns.
 */
public class SelfSavePreferencesEntry extends BaseCGPreferencesEntry {
  private static final int[] TYPE_KEY = {
    SelfSaveConfig.TYPE_PHOTO, SelfSaveConfig.TYPE_VIDEO, SelfSaveConfig.TYPE_VOICE, SelfSaveConfig.TYPE_ROUND
  };
  private static final int[] TYPE_LABEL = {
    R.string.X5SelfSavePhotos, R.string.X5SelfSaveVideos, R.string.X5SelfSaveVoice, R.string.X5SelfSaveRound
  };
  private static final String[] TYPE_SLUG = {
    "photo", "video", "voice", "round"
  };

  public SelfSavePreferencesEntry() {}

  @Override
  protected CharSequence getTitle() {
    return getString(R.string.X5SelfSaveTitle);
  }

  @Override
  protected String getKey() {
    return "self_save";
  }

  @Override
  public void onResume() {
    super.onResume();
    updateRows(false);
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean access = SelfSaveConfig.access(currentAccount);
    boolean master = SelfSaveConfig.master(currentAccount);

    items.add(
        SettingsHelper.asSwitchCG(
                1,
                SettingsHelper.applyProSpan(getString(R.string.X5SelfSaveTitle), getResourceProvider()))
            .setChecked(master && access)
            .setLocked(!access)
            .slug("master"));
    items.add(UItem.asShadow(getString(R.string.X5SelfSaveWarning)));
    items.add(UItem.asHeader(getString(R.string.X5SelfSaveTypesHeader)));

    boolean masterOn = master && access;
    for (int i = 0; i < TYPE_KEY.length; i++) {
      int type = TYPE_KEY[i];
      items.add(
          SettingsHelper.asSwitchCG(10 + i, getString(TYPE_LABEL[i]))
              .setChecked(SelfSaveConfig.type(currentAccount, type) && masterOn)
              .setEnabled(masterOn)
              .slug(TYPE_SLUG[i]));
    }
    items.add(UItem.asShadow(getString(R.string.X5SelfSaveTypesInfo)));
    items.add(
        UItem.asButton(60, R.drawable.msg_archive, getString(R.string.X5SelfSaveAbout))
            .setEnabled(access));
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (!SelfSaveConfig.access(currentAccount)) {
      if (item.id == 1) {
        showDonateBulletin();
      }
      return;
    }
    int id = item.id;
    if (id == 1) {
      SelfSaveConfig.master(currentAccount, !SelfSaveConfig.master(currentAccount));
      updateRows(true);
      return;
    }
    if (id >= 10 && id <= 13) {
      int type = TYPE_KEY[id - 10];
      if (!SelfSaveConfig.master(currentAccount)) return;
      SelfSaveConfig.type(currentAccount, type, !SelfSaveConfig.type(currentAccount, type));
      updateRows(true);
      return;
    }
    if (id == 60) {
      showAbout();
      return;
    }
    updateRows(true);
  }

  private void showAbout() {
    showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
        .setTitle(getString(R.string.X5SelfSaveAbout))
        .setMessage(getString(R.string.X5SelfSaveAboutText))
        .setPositiveButton(getString(R.string.OK), null)
        .create());
  }
}
