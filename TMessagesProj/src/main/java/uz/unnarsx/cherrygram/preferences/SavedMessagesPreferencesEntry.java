package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.graphics.PorterDuff;
import android.text.InputFilter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.UsersSelectActivity;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.saved.SavedArchive;
import uz.unnarsx.cherrygram.saved.SavedColors;
import uz.unnarsx.cherrygram.saved.SavedConfig;
import uz.unnarsx.cherrygram.saved.SavedPreview;

public class SavedMessagesPreferencesEntry extends BaseCGPreferencesEntry {
  private static final int MAIN = 0, EXCEPTIONS = 1, STORAGE = 2;
  private static final String[] SCOPE = {
    SavedConfig.PRIVATE,
    SavedConfig.GROUPS,
    SavedConfig.CHANNELS,
    SavedConfig.BOT_SENDERS,
    SavedConfig.BOT_DIALOGS,
    SavedConfig.ARCHIVED
  };
  private static final int[] SCOPE_LABEL = {
    R.string.X5SavedPrivate,
    R.string.X5SavedGroups,
    R.string.X5SavedChannels,
    R.string.X5SavedBotSenders,
    R.string.X5SavedBotDialogs,
    R.string.X5SavedArchived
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
  private final int page;
  private boolean scopeExpanded, mediaExpanded, colorExpanded;
  private SavedPreview preview;
  private SavedColors colors;
  private SavedArchive.Usage usage;

  public SavedMessagesPreferencesEntry() {
    this(MAIN);
  }

  private SavedMessagesPreferencesEntry(int page) {
    this.page = page;
  }

  @Override
  protected CharSequence getTitle() {
    return getString(
        page == EXCEPTIONS
            ? R.string.X5SavedExceptions
            : page == STORAGE ? R.string.X5SavedStorage : R.string.X5SavedTitle);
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
    if (page == STORAGE) refreshUsage();
    updateRows(false);
  }

  private UItem toggle(int id, int label, String key, boolean enabled) {
    return SettingsHelper.asSwitchCG(id, getString(label))
        .setChecked(SavedConfig.selected(currentAccount, key))
        .setEnabled(enabled)
        .slug(key);
  }

  private UItem expandable(
      int id, int icon, int label, boolean expanded, boolean enabled, Runnable action) {
    return SettingsHelper.asExpandableSwitch(id, icon, getString(label), " ")
        .setCollapsed(!expanded)
        .hideCheckbox(true)
        .setEnabled(enabled)
        .setClickCallback(
            v -> {
              if (SavedConfig.active(currentAccount) && enabled) {
                action.run();
                changed();
              }
            })
        .onBind(
            view -> {
              view.setEnabled(enabled);
              view.setAlpha(enabled ? 1f : 0.5f);
            });
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean access = SavedConfig.access(currentAccount),
        active = SavedConfig.active(currentAccount);
    if (page == EXCEPTIONS) {
      items.add(toggle(60, R.string.X5SavedOnly, SavedConfig.ONLY, active));
      items.add(UItem.asShadow(getString(R.string.X5SavedOnlyInfo)));
      items.add(
          UItem.asButton(
                  61,
                  R.drawable.settings_chat,
                  getString(R.string.X5SavedAddChat),
                  "" + SavedConfig.exceptionIds(currentAccount, false).size())
              .setEnabled(active));
      items.add(
          UItem.asButton(
                  62,
                  R.drawable.msg_contacts,
                  getString(R.string.X5SavedAddSender),
                  "" + SavedConfig.exceptionIds(currentAccount, true).size())
              .setEnabled(active));
      items.add(UItem.asShadow(getString(R.string.X5SavedSelectionHint)));
      return;
    }
    if (page == STORAGE) {
      items.add(
          UItem.asButton(
                  70,
                  R.drawable.msg_archive,
                  getString(R.string.X5SavedMessagesUsage),
                  usage == null ? "…" : AndroidUtilities.formatFileSize(usage.messages()))
              .setEnabled(false));
      items.add(
          UItem.asButton(
                  74,
                  R.drawable.msg_photo_settings_solar,
                  getString(R.string.X5SavedMediaUsage),
                  usage == null ? "…" : AndroidUtilities.formatFileSize(usage.media()))
              .setEnabled(false));
      long limit = SavedConfig.sizeLimit(currentAccount);
      items.add(
          UItem.asButton(
                  71,
                  R.drawable.msg_archive,
                  getString(R.string.X5SavedLimit),
                  limit == 0
                      ? getString(R.string.X5SavedUnlimited)
                      : AndroidUtilities.formatFileSize(limit))
              .setEnabled(access));
      items.add(UItem.asShadow(getString(R.string.X5SavedLimitInfo)));
      items.add(
          UItem.asButton(72, R.drawable.x5_deleted_mark, getString(R.string.X5SavedClearMedia))
              .red().setEnabled(access));
      items.add(
          UItem.asButton(73, R.drawable.x5_deleted_mark, getString(R.string.X5SavedClearAll))
              .red().setEnabled(access));
      items.add(
          UItem.asShadow(
              getString(R.string.X5SavedClearInfo) + "\n" + getString(R.string.X5SavedSizeInfo)));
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
    items.add(
        expandable(
                2,
                R.drawable.settings_chat,
                R.string.X5SavedWhere,
                scopeExpanded,
                active,
                () -> scopeExpanded = !scopeExpanded)
            .slug("scope"));
    if (scopeExpanded)
      for (int i = 0; i < SCOPE.length; i++)
        items.add(toggle(10 + i, SCOPE_LABEL[i], SCOPE[i], active));
    items.add(UItem.asShadow(null));
    items.add(UItem.asHeader(getString(R.string.X5SavedMediaHeader)));
    items.add(toggle(30, R.string.X5SavedMedia, SavedConfig.MEDIA, active));
    items.add(UItem.asShadow(getString(R.string.X5SavedMediaInfo)));
    boolean mediaActive = active && SavedConfig.selected(currentAccount, SavedConfig.MEDIA);
    items.add(
        expandable(
                31,
                R.drawable.msg_photo_settings_solar,
                R.string.X5SavedMediaWhere,
                mediaExpanded,
                mediaActive,
                () -> mediaExpanded = !mediaExpanded)
            .slug("media_details"));
    if (mediaExpanded)
      for (int i = 0; i < MEDIA.length; i++)
        items.add(toggle(32 + i, MEDIA_LABEL[i], MEDIA[i], mediaActive));
    items.add(UItem.asShadow(null));
    if (preview == null && getContext() != null)
      preview = new SavedPreview(getContext(), currentAccount, getResourceProvider());
    if (preview != null) items.add(UItem.asCustom(90, preview).setEnabled(false));
    items.add(toggle(40, R.string.X5SavedQuote, SavedConfig.QUOTE, active));
    items.add(toggle(41, R.string.X5SavedDim, SavedConfig.DIM, active));
    items.add(toggle(42, R.string.X5SavedIcon, SavedConfig.ICON, active));
    if (!SavedConfig.selected(currentAccount, SavedConfig.ICON))
      items.add(UItem.asButton(43, 0, getString(R.string.X5SavedMarkText)).setEnabled(active));
    UItem colorRow =
        expandable(
                44,
                R.drawable.x5_deleted_mark,
                R.string.X5SavedMarkColor,
                colorExpanded,
                active,
                () -> colorExpanded = !colorExpanded)
            .slug("color")
            .onBind(
                view -> {
                  view.setEnabled(active);
                  view.setAlpha(active ? 1f : 0.5f);
                  tintMark(view);
                });
    colorRow.longValue = SavedConfig.color(currentAccount);
    items.add(colorRow);
    if (colorExpanded) {
      if (colors == null)
        colors =
            new SavedColors(getContext(), currentAccount, getResourceProvider(), this::changed);
      items.add(
          UItem.asCustom(91, colors)
              .setEnabled(active)
              .onBind(view -> view.setAlpha(active ? 1f : 0.5f)));
    }
    items.add(UItem.asShadow(getString(R.string.X5SavedQuoteInfo)));
    items.add(
        UItem.asButton(50, R.drawable.x5_saved_messages, getString(R.string.X5SavedExceptions))
            .setEnabled(active));
    items.add(UItem.asShadow(getString(R.string.X5SavedAccountScope)));
    items.add(
        UItem.asButton(51, R.drawable.msg_archive, getString(R.string.X5SavedStorage))
            .setEnabled(access && active)
            .slug("storage"));
    items.add(UItem.asShadow(null));
  }

  private void tintMark(View view) {
    if (!(view instanceof ViewGroup)) return;
    int color = SavedConfig.color(currentAccount);
    if (color == 0)
      color = Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon, getResourceProvider());
    ViewGroup group = (ViewGroup) view;
    for (int i = 0; i < group.getChildCount(); i++)
      if (group.getChildAt(i) instanceof ImageView)
        ((ImageView) group.getChildAt(i)).setColorFilter(color, PorterDuff.Mode.SRC_IN);
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (!SavedConfig.access(currentAccount)) {
      if (item.id == 1) {
        AndroidUtilities.shakeViewSpring(view);
        BotWebViewVibrationEffect.APP_ERROR.vibrate();
        showDonateBulletin();
      }
      return;
    }
    if (page != STORAGE && item.id != 1 && !SavedConfig.active(currentAccount)) return;
    int id = item.id;
    if (id == 1) flip(SavedConfig.ENABLE);
    else if (id == 2) scopeExpanded = !scopeExpanded;
    else if (id >= 10 && id <= 15) flip(SCOPE[id - 10]);
    else if (id == 30) flip(SavedConfig.MEDIA);
    else if (id == 31) {
      if (!SavedConfig.selected(currentAccount, SavedConfig.MEDIA)) return;
      mediaExpanded = !mediaExpanded;
    } else if (id >= 32 && id <= 36) {
      if (!SavedConfig.selected(currentAccount, SavedConfig.MEDIA)) return;
      flip(MEDIA[id - 32]);
    } else if (id == 40) flip(SavedConfig.QUOTE);
    else if (id == 41) flip(SavedConfig.DIM);
    else if (id == 42) flip(SavedConfig.ICON);
    else if (id == 43) editText();
    else if (id == 44) colorExpanded = !colorExpanded;
    else if (id == 50) presentFragment(new SavedMessagesPreferencesEntry(EXCEPTIONS));
    else if (id == 51) presentFragment(new SavedMessagesPreferencesEntry(STORAGE));
    else if (id == 60) flip(SavedConfig.ONLY);
    else if (id == 61 || id == 62) select(id == 62);
    else if (id == 71) chooseLimit();
    else if (id == 72 || id == 73) confirmClear(id == 72);
    if (id == 1) changed(false);
    else changed();
  }

  private void flip(String key) {
    SavedConfig.set(currentAccount, key, !SavedConfig.selected(currentAccount, key));
  }

  private void changed() {
    changed(true);
  }

  private void changed(boolean animated) {
    if (preview != null) preview.refresh();
    if (colors != null) colors.invalidate();
    updateRows(animated);
  }

  private void select(boolean sender) {
    long owner = SavedConfig.owner(currentAccount);
    UsersSelectActivity picker =
        new UsersSelectActivity(true, SavedConfig.exceptionIds(currentAccount, sender), 0)
            .asSavedMessages(sender);
    picker.setDelegate(
        (ids, flags) -> {
          if (SavedConfig.owner(currentAccount) == owner && SavedConfig.active(currentAccount)) {
            SavedConfig.replaceExceptions(currentAccount, sender, ids);
            updateRows(true);
          }
        });
    presentFragment(picker);
  }

  private void editText() {
    long owner = SavedConfig.owner(currentAccount);
    EditText field = new EditText(getContext());
    field.setSingleLine(true);
    field.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, getResourceProvider()));
    field.setPadding(
        AndroidUtilities.dp(24),
        AndroidUtilities.dp(12),
        AndroidUtilities.dp(24),
        AndroidUtilities.dp(12));
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(40)});
    field.setText(SavedConfig.text(currentAccount));
    showDialog(
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(R.string.X5SavedMarkText))
            .setView(field)
            .setPositiveButton(
                getString(R.string.OK),
                (d, w) -> {
                  if (SavedConfig.owner(currentAccount) == owner
                      && SavedConfig.active(currentAccount)) {
                    SavedConfig.text(currentAccount, field.getText().toString());
                    changed();
                  }
                })
            .setNegativeButton(getString(R.string.Cancel), null)
            .create());
  }

  private void refreshUsage() {
    SavedArchive.storageUsage(
        currentAccount,
        value -> {
          usage = value;
          updateRows(true);
        });
  }

  private void chooseLimit() {
    long[] limits = {0, 256L << 20, 512L << 20, 1L << 30, 2L << 30, 4L << 30};
    String[] labels = new String[limits.length];
    for (int i = 0; i < limits.length; i++)
      labels[i] =
          i == 0
              ? getString(R.string.X5SavedUnlimited)
              : AndroidUtilities.formatFileSize(limits[i]);
    long owner = SavedConfig.owner(currentAccount);
    showDialog(
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(R.string.X5SavedLimit))
            .setItems(
                labels,
                (d, w) -> {
                  if (SavedConfig.owner(currentAccount) != owner
                      || !SavedConfig.access(currentAccount)) return;
                  if (w == 0) {
                    SavedConfig.sizeLimit(currentAccount, 0);
                    updateRows(true);
                    return;
                  }
                  showDialog(
                      new AlertDialog.Builder(getParentActivity(), getResourceProvider())
                          .setTitle(labels[w])
                          .setMessage(getString(R.string.X5SavedLimitInfo))
                          .setPositiveButton(
                              getString(R.string.OK),
                              (dialog, which) -> {
                                if (SavedConfig.owner(currentAccount) == owner
                                    && SavedConfig.access(currentAccount)) {
                                  SavedConfig.sizeLimit(currentAccount, limits[w]);
                                  SavedArchive.maintain(currentAccount, this::refreshUsage);
                                }
                              })
                          .setNegativeButton(getString(R.string.Cancel), null)
                          .create());
                })
            .create());
  }

  private void confirmClear(boolean mediaOnly) {
    long owner = SavedConfig.owner(currentAccount);
    showDialog(
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(mediaOnly ? R.string.X5SavedClearMedia : R.string.X5SavedClearAll))
            .setMessage(getString(mediaOnly ? R.string.X5SavedClearConfirm : R.string.X5SavedClearAllConfirm))
            .setPositiveButton(
                getString(R.string.OK),
                (d, w) -> {
                  if (SavedConfig.owner(currentAccount) == owner
                      && SavedConfig.access(currentAccount))
                    SavedArchive.clear(currentAccount, mediaOnly, this::refreshUsage);
                })
            .setNegativeButton(getString(R.string.Cancel), null)
            .create());
  }
}
