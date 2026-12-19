package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.HashSet;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.UsersSelectActivity;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.DialogObject;
import org.telegram.tgnet.TLRPC;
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
  @Override
  protected CharSequence getTitle() {
    return getString(R.string.X5GhostTitle);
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
    items.add(UItem.asHeader(getString(R.string.X5GhostChatExceptions)));
    items.add(UItem.asButton(24, R.drawable.settings_chat,
        getString(R.string.X5GhostReadExceptions),
        "" + X5GhostConfig.dialogs(currentAccount, true).size()).setEnabled(active));
    items.add(UItem.asShadow(getString(R.string.X5GhostSelectionInfo)));
    items.add(UItem.asButton(25, R.drawable.settings_chat,
        getString(R.string.X5GhostTypingExceptions),
        "" + X5GhostConfig.dialogs(currentAccount, false).size()).setEnabled(active));
    items.add(UItem.asShadow(getString(R.string.X5GhostSelectionInfo)));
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
    } else if (item.id == 24 || item.id == 25) {
      selectExceptions(item.id == 24);
    }
    updateRows(true);
  }
  private void selectExceptions(boolean read) {
    final int account = currentAccount;
    final long owner = UserConfig.getInstance(account).getClientUserId();
    final org.telegram.messenger.MessagesStorage storage = org.telegram.messenger.MessagesStorage.getInstance(account);
    final Set<String> stored = X5GhostConfig.dialogs(account, read);
    final ArrayList<Long> saved = X5GhostConfig.dialogIds(account, read);
    final ArrayList<Long> users = new ArrayList<>(), chats = new ArrayList<>();
    for (long id : saved) {
      if (DialogObject.isEncryptedDialog(id) || id <= Long.MIN_VALUE + 9) continue;
      if (id > 0) users.add(id);
      else if (id < 0) chats.add(-id);
    }
    // Resolve saved peers from storage before building the selector: it only displays cached peers.
    storage.getStorageQueue().postRunnable(() -> {
      ArrayList<TLRPC.User> loadedUsers = new ArrayList<>();
      ArrayList<TLRPC.Chat> loadedChats = new ArrayList<>();
      try {
        if (!users.isEmpty()) storage.getUsersInternal(users, loadedUsers);
        if (!chats.isEmpty()) storage.getChatsInternal(android.text.TextUtils.join(",", chats), loadedChats);
      } catch (Exception e) {
        org.telegram.messenger.FileLog.e(e);
      }
      AndroidUtilities.runOnUIThread(() -> {
        if (getParentActivity() == null || currentAccount != account
            || UserConfig.getInstance(account).getClientUserId() != owner
            || !X5GhostConfig.active(account)) return;
        getMessagesController().putUsers(loadedUsers, true);
        getMessagesController().putChats(loadedChats, true);
        Set<String> unavailable = new HashSet<>(stored);
        ArrayList<Long> visible = new ArrayList<>();
        for (long id : saved) {
          boolean available = id > Long.MIN_VALUE + 9 && !DialogObject.isEncryptedDialog(id) && (id > 0
              ? getMessagesController().getUser(id) != null
              : id < 0 && getMessagesController().getChat(-id) != null);
          if (available && stored.contains(Long.toString(id)) && !visible.contains(id)) {
            visible.add(id);
            unavailable.remove(Long.toString(id));
          }
        }
        Runnable openPicker = () -> {
          UsersSelectActivity picker = new UsersSelectActivity(true, visible, 0).asSavedMessages(false);
          picker.setDelegate((ids, flags) -> {
            if (currentAccount == account && UserConfig.getInstance(account).getClientUserId() == owner
                && X5GhostConfig.active(account)) {
              // Preserve unavailable entries unless the user explicitly removes them.
              X5GhostConfig.replaceExceptions(account, read, ids, unavailable);
              updateRows(true);
            }
          });
          presentFragment(picker);
        };
        if (unavailable.isEmpty()) {
          openPicker.run();
        } else {
          showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
              .setTitle(getString(R.string.X5GhostUnavailableTitle))
              .setMessage(getString(R.string.X5GhostUnavailableInfo))
              .setPositiveButton(getString(R.string.X5GhostOpenPicker), (d, w) -> openPicker.run())
              .setNeutralButton(getString(R.string.X5GhostManageUnavailable),
                  (d, w) -> manageUnavailable(read, account, owner, unavailable))
              .setNegativeButton(getString(R.string.Cancel), null)
              .create());
        }
      });
    });
  }
  private void manageUnavailable(boolean read, int account, long owner, Set<String> unavailable) {
    ArrayList<String> entries = new ArrayList<>(unavailable);
    Collections.sort(entries);
    CharSequence[] labels = entries.toArray(new CharSequence[0]);
    showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
        .setTitle(getString(R.string.X5GhostManageUnavailable))
        .setMessage(getString(R.string.X5GhostUnavailableIdsInfo))
        .setItems(labels, (d, which) -> {
          String id = entries.get(which);
          showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider())
              .setTitle(getString(R.string.X5GhostRemoveUnavailable))
              .setMessage(getString(R.string.X5GhostRemoveUnavailableInfo) + "\n\n" + id)
              .setPositiveButton(getString(R.string.X5GhostRemoveUnavailable), (dialog, button) -> {
                if (currentAccount == account && UserConfig.getInstance(account).getClientUserId() == owner
                    && X5GhostConfig.active(account)) {
                  X5GhostConfig.removeStoredException(account, read, id);
                  updateRows(true);
                  selectExceptions(read);
                }
              })
              .setNegativeButton(getString(R.string.Cancel), null)
              .create());
        })
        .setNegativeButton(getString(R.string.Cancel), null)
        .create());
  }

}
