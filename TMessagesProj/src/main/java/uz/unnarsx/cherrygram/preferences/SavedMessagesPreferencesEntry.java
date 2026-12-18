package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.DialogsActivity;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.saved.SavedArchive;
import uz.unnarsx.cherrygram.saved.SavedConfig;
import uz.unnarsx.cherrygram.saved.SavedPreview;

public class SavedMessagesPreferencesEntry extends BaseCGPreferencesEntry {
  private static final String[] SCOPE = {
    SavedConfig.PRIVATE,
    SavedConfig.GROUPS,
    SavedConfig.CHANNELS,
    SavedConfig.BOT_SENDERS,
    SavedConfig.BOT_DIALOGS
  };
  private static final int[] SCOPE_LABEL = {
    R.string.X5SavedPrivate,
    R.string.X5SavedGroups,
    R.string.X5SavedChannels,
    R.string.X5SavedBotSenders,
    R.string.X5SavedBotDialogs
  };
  private static final String[] MEDIA = {
    SavedConfig.MEDIA_PRIVATE,
    SavedConfig.MEDIA_PUBLIC_GROUPS,
    SavedConfig.MEDIA_PRIVATE_GROUPS,
    SavedConfig.MEDIA_PUBLIC_CHANNELS,
    SavedConfig.MEDIA_PRIVATE_CHANNELS
  };
  private static final int[] MEDIA_LABEL = {
    R.string.X5SavedPrivate,
    R.string.X5SavedPublicGroups,
    R.string.X5SavedPrivateGroups,
    R.string.X5SavedPublicChannels,
    R.string.X5SavedPrivateChannels
  };
  private boolean scopeExpanded, mediaExpanded;
  private final boolean exceptionsPage;
  private SavedPreview preview;
  private final HashMap<Integer, String> exceptionRows = new HashMap<>();

  public SavedMessagesPreferencesEntry() {
    this(false);
  }

  private SavedMessagesPreferencesEntry(boolean exceptions) {
    exceptionsPage = exceptions;
  }

  @Override
  protected CharSequence getTitle() {
    return getString(exceptionsPage ? R.string.X5SavedExceptions : R.string.X5SavedTitle);
  }

  @Override
  protected String getKey() {
    return "saved_messages";
  }

  @Override
  public void onResume() {
    super.onResume();
    SavedArchive.preload(currentAccount);
    if (preview != null) preview.refresh();
    updateRows(true);
  }

  private UItem toggle(int id, int label, String key, boolean enabled) {
    return SettingsHelper.asSwitchCG(id, getString(label))
        .setChecked(SavedConfig.selected(currentAccount, key))
        .setEnabled(enabled)
        .slug(key);
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean access = SavedConfig.access(currentAccount),
        active = SavedConfig.active(currentAccount);
    if (exceptionsPage) {
      fillExceptions(items, active);
      return;
    }
    items.add(
        SettingsHelper.asSwitchCG(
                1,
                SettingsHelper.applyProSpan(
                    getString(R.string.X5SavedEnable), getResourceProvider()))
            .setChecked(active)
            .setLocked(!access)
            .slug("enabled"));
    items.add(UItem.asShadow(getString(R.string.X5SavedWarning)));
    items.add(UItem.asHeader(getString(R.string.X5SavedScope)));
    items.add(UItem.asButton(2, 0, getString(R.string.X5SavedWhere)).setEnabled(active));
    if (scopeExpanded)
      for (int i = 0; i < SCOPE.length; i++)
        items.add(toggle(10 + i, SCOPE_LABEL[i], SCOPE[i], active));
    items.add(toggle(20, R.string.X5SavedArchived, SavedConfig.ARCHIVED, active));
    items.add(UItem.asShadow(null));
    items.add(toggle(30, R.string.X5SavedMedia, SavedConfig.MEDIA, active));
    if (SavedConfig.selected(currentAccount, SavedConfig.MEDIA)) {
      items.add(UItem.asButton(31, 0, getString(R.string.X5SavedMediaWhere)).setEnabled(active));
      if (mediaExpanded)
        for (int i = 0; i < MEDIA.length; i++)
          items.add(toggle(32 + i, MEDIA_LABEL[i], MEDIA[i], active));
    }
    items.add(UItem.asShadow(getString(R.string.X5SavedMediaInfo)));
    items.add(UItem.asHeader(getString(R.string.X5SavedAppearance)));
    if (preview == null && getContext() != null)
      preview = new SavedPreview(getContext(), currentAccount, getResourceProvider());
    if (preview != null) items.add(UItem.asCustom(90, preview));
    items.add(toggle(40, R.string.X5SavedQuote, SavedConfig.QUOTE, active));
    items.add(toggle(41, R.string.X5SavedDim, SavedConfig.DIM, active));
    items.add(toggle(42, R.string.X5SavedIcon, SavedConfig.ICON, active));
    if (!SavedConfig.selected(currentAccount, SavedConfig.ICON))
      items.add(UItem.asButton(43, 0, getString(R.string.X5SavedMarkText)).setEnabled(active));
    items.add(UItem.asButton(44, 0, getString(R.string.X5SavedMarkColor)).setEnabled(active));
    items.add(UItem.asShadow(getString(R.string.X5SavedQuoteInfo)));
    items.add(
        UItem.asButton(50, R.drawable.x5_saved_messages, getString(R.string.X5SavedExceptions))
            .setEnabled(active));
    items.add(UItem.asShadow(getString(R.string.X5SavedAccountScope)));
  }

  private void fillExceptions(ArrayList<UItem> items, boolean active) {
    items.add(toggle(60, R.string.X5SavedOnly, SavedConfig.ONLY, active));
    items.add(UItem.asShadow(getString(R.string.X5SavedOnlyInfo)));
    items.add(UItem.asButton(61, 0, getString(R.string.X5SavedAddChat)).setEnabled(active));
    items.add(UItem.asButton(62, 0, getString(R.string.X5SavedAddSender)).setEnabled(active));
    items.add(UItem.asShadow(null));
    exceptionRows.clear();
    ArrayList<String> keys = new ArrayList<>(SavedConfig.exceptions(currentAccount));
    Collections.sort(keys);
    int id = 100;
    for (String key : keys) {
      try {
        long did = Long.parseLong(key.substring(2));
        boolean sender = key.startsWith("u:");
        String name = "" + did;
        if (did > 0 && !DialogObject.isEncryptedDialog(did)) {
          TLRPC.User user = getMessagesController().getUser(did);
          if (user != null) name = UserObject.getUserName(user);
        } else if (did < 0) {
          TLRPC.Chat chat = getMessagesController().getChat(-did);
          if (chat != null) name = chat.title;
        }
        exceptionRows.put(id, key);
        items.add(
            UItem.asButton(
                    id++,
                    0,
                    getString(sender ? R.string.X5SavedSender : R.string.X5SavedChat) + ": " + name)
                .setEnabled(active));
      } catch (Exception ignored) {
      }
    }
    items.add(UItem.asShadow(getString(R.string.X5SavedRemoveHint)));
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (!SavedConfig.access(currentAccount)) {
      if (item.id == 1) {
        AndroidUtilities.shakeViewSpring(view);
        BotWebViewVibrationEffect.APP_ERROR.vibrate();
        showDialog(
            new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                .setTitle(getString(R.string.X5SavedFull))
                .setMessage(getString(R.string.X5SavedAccessInfo))
                .setPositiveButton(getString(R.string.OK), null)
                .create());
      }
      return;
    }
    if (item.id != 1 && !SavedConfig.active(currentAccount)) return;
    int id = item.id;
    if (id == 1) flip(SavedConfig.ENABLE);
    else if (id == 2) scopeExpanded = !scopeExpanded;
    else if (id >= 10 && id <= 14) flip(SCOPE[id - 10]);
    else if (id == 20) flip(SavedConfig.ARCHIVED);
    else if (id == 30) flip(SavedConfig.MEDIA);
    else if (id == 31) mediaExpanded = !mediaExpanded;
    else if (id >= 32 && id <= 36) flip(MEDIA[id - 32]);
    else if (id == 40) flip(SavedConfig.QUOTE);
    else if (id == 41) flip(SavedConfig.DIM);
    else if (id == 42) flip(SavedConfig.ICON);
    else if (id == 43) editText(false);
    else if (id == 44) chooseColor();
    else if (id == 50) presentFragment(new SavedMessagesPreferencesEntry(true));
    else if (id == 60) flip(SavedConfig.ONLY);
    else if (id == 61 || id == 62) select(id == 62);
    else if (exceptionRows.containsKey(id)) {
      String key = exceptionRows.get(id);
      showDialog(
          new AlertDialog.Builder(getParentActivity(), getResourceProvider())
              .setTitle(getString(R.string.X5SavedRemove))
              .setMessage(item.text)
              .setPositiveButton(
                  getString(R.string.OK),
                  (d, w) -> {
                    SavedConfig.exception(
                        currentAccount,
                        Long.parseLong(key.substring(2)),
                        key.startsWith("u:"),
                        false);
                    updateRows(true);
                  })
              .setNegativeButton(getString(R.string.Cancel), null)
              .create());
    }
    changed();
  }

  private void flip(String key) {
    SavedConfig.set(currentAccount, key, !SavedConfig.selected(currentAccount, key));
  }

  private void changed() {
    if (preview != null) preview.refresh();
    updateRows(true);
  }

  private void select(boolean sender) {
    Bundle args = new Bundle();
    args.putBoolean("onlySelect", true);
    args.putBoolean("cgPrefs", true);
    args.putBoolean("allowGlobalSearch", false);
    args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
    args.putBoolean("resetDelegate", false);
    args.putBoolean("closeFragment", true);
    DialogsActivity picker = new DialogsActivity(args);
    picker.setDelegate(
        (fragment, ids, message, param, notify, date, repeat, topics) -> {
          if (ids.isEmpty() || !SavedConfig.active(currentAccount)) return false;
          long did = ids.get(0).dialogId;
          if (sender && (did <= 0 || DialogObject.isEncryptedDialog(did))) {
            showDialog(
                new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                    .setMessage(getString(R.string.X5SavedChooseUser))
                    .setPositiveButton(getString(R.string.OK), null)
                    .create());
            return false;
          }
          SavedConfig.exception(currentAccount, did, sender, true);
          fragment.finishFragment();
          updateRows(true);
          return true;
        });
    presentFragment(picker);
  }

  private void chooseColor() {
    String[] labels = getString(R.string.X5SavedPalette).split("\\|");
    int[] colors = {0, 0xff58b5e8, 0xffef5350, 0xff66bb6a, 0xffffca28, 0xffec80b8, 0xffffffff};
    showDialog(
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(R.string.X5SavedMarkColor))
            .setItems(
                labels,
                (d, w) -> {
                  if (w < colors.length) {
                    SavedConfig.color(currentAccount, colors[w]);
                    changed();
                  } else editText(true);
                })
            .create());
  }

  private void editText(boolean color) {
    EditText field = new EditText(getContext());
    field.setSingleLine(true);
    field.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, getResourceProvider()));
    field.setPadding(
        AndroidUtilities.dp(24),
        AndroidUtilities.dp(12),
        AndroidUtilities.dp(24),
        AndroidUtilities.dp(12));
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(color ? 9 : 40)});
    field.setText(
        color
            ? "#" + String.format(Locale.US, "%08X", SavedConfig.color(currentAccount))
            : SavedConfig.text(currentAccount));
    showDialog(
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(color ? R.string.X5SavedMarkColor : R.string.X5SavedMarkText))
            .setView(field)
            .setPositiveButton(
                getString(R.string.OK),
                (d, w) -> {
                  if (!SavedConfig.active(currentAccount)) return;
                  String value = field.getText().toString();
                  try {
                    if (color) SavedConfig.color(currentAccount, Color.parseColor(value));
                    else SavedConfig.text(currentAccount, value);
                    changed();
                  } catch (Exception e) {
                    showDialog(
                        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                            .setMessage(getString(R.string.X5SavedInvalidColor))
                            .setPositiveButton(getString(R.string.OK), null)
                            .create());
                  }
                })
            .setNegativeButton(getString(R.string.Cancel), null)
            .create());
  }
}
