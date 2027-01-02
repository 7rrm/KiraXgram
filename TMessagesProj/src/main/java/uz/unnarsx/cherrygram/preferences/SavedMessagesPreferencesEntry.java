package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.PorterDuff;
import android.os.StatFs;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.MaxFileSizeCell;
import org.telegram.ui.Cells.TextCheckBoxCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.UsersSelectActivity;
import com.radolyn.ayugram.AyuConfig;
import com.radolyn.ayugram.AyuInfra;
import com.radolyn.ayugram.AyuSaveExclusions;
import com.radolyn.ayugram.controllers.AyuMessagesController;
import com.radolyn.ayugram.database.AyuData;
import com.radolyn.ayugram.utils.AyuMessageUtils;
import com.radolyn.ayugram.utils.android.StorageUtils;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.saved.SavedAccess;
import uz.unnarsx.cherrygram.saved.SavedColorsView;
import uz.unnarsx.cherrygram.saved.SavedPreview;

/**
 * Settings page of the saved deleted-messages feature (AyuGram port), laid out like the AyuGram
 * spy/customize pages: what is saved, where the attachments go and how a deleted message looks.
 * Every switch is locked unless the acting account has the full subscription.
 */
public class SavedMessagesPreferencesEntry extends BaseCGPreferencesEntry {

  private static final int MAIN = 0, EXCLUSIONS = 1, SELECT = 2;

  private static final int SAVE_DELETED = 1,
      SAVE_HISTORY = 2,
      EXCLUSIONS_BTN = 3,
      SAVE_MEDIA = 4,
      SAVE_PATH = 5,
      MAX_SIZE = 6,
      PREVIEW = 7,
      SEMI_TRANSPARENT = 8,
      DELETED_ICON = 9,
      DELETED_COLORS = 10,
      CLEAR = 11;

  private static final int EXCL_MODE_ALL = 20,
      EXCL_MODE_SELECTED = 21,
      EXCL_ALWAYS = 22,
      EXCL_NEVER = 23;

  private static final int CAT_FIRST = 200, CATS_BTN = 210;

  private static final int[] CAT_FLAGS = {
    AyuSaveExclusions.SAVE_EXCLUSION_BOT_DIALOGS,
    AyuSaveExclusions.SAVE_EXCLUSION_BOT_MESSAGES,
    AyuSaveExclusions.SAVE_EXCLUSION_PRIVATE_CHATS,
    AyuSaveExclusions.SAVE_EXCLUSION_PUBLIC_CHANNELS,
    AyuSaveExclusions.SAVE_EXCLUSION_PRIVATE_CHANNELS,
    AyuSaveExclusions.SAVE_EXCLUSION_PUBLIC_GROUPS,
    AyuSaveExclusions.SAVE_EXCLUSION_PRIVATE_GROUPS,
    AyuSaveExclusions.SAVE_EXCLUSION_SECRET_CHATS
  };

  private static final int[] CAT_LABELS = {
    R.string.X5SavedCatBotDialogs,
    R.string.X5SavedCatBotMessages,
    R.string.X5SavedCatPrivate,
    R.string.X5SavedCatPublicChannels,
    R.string.X5SavedCatPrivateChannels,
    R.string.X5SavedCatPublicGroups,
    R.string.X5SavedCatPrivateGroups,
    R.string.X5SavedCatSecret
  };

  private static final int[] DELETED_MARK_ICONS = {
    R.drawable.msg_block,
    R.drawable.ayu_trash_bin_preview,
    R.drawable.ayu_cross_preview,
    R.drawable.ayu_eye_crossed_preview
  };

  private final int page;
  private final boolean selectAlways;
  private SavedPreview preview;
  private SavedColorsView colors;
  private long attachmentsSize = -1;

  public SavedMessagesPreferencesEntry() {
    this(MAIN, true);
  }

  private SavedMessagesPreferencesEntry(int page, boolean selectAlways) {
    this.page = page;
    this.selectAlways = selectAlways;
  }

  @Override
  protected CharSequence getTitle() {
    return getString(
        page == EXCLUSIONS
            ? R.string.X5SavedExclusions
            : page == SELECT
                ? selectAlways ? R.string.X5SavedAlwaysSave : R.string.X5SavedNeverSave
                : R.string.X5SavedTitle);
  }

  @Override
  protected String getKey() {
    return "saved_messages";
  }

  @Override
  public void onResume() {
    super.onResume();
    calculateAttachmentsSize();
    if (preview != null) {
      preview.refresh();
    }
    if (colors != null) {
      colors.refresh(AyuConfig.getDeletedIconColor());
    }
    updateRows(false);
  }

  private boolean access() {
    return SavedAccess.hasAccess(currentAccount);
  }

  private void calculateAttachmentsSize() {
    Utilities.globalQueue.postRunnable(
        () -> {
          long size = Utilities.getDirSize(AyuConfig.getSavePath(), 0, true);
          AndroidUtilities.runOnUIThread(
              () -> {
                attachmentsSize = size;
                if (getFragmentView() != null) {
                  updateRows(true);
                }
              });
        });
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean access = access();
    if (page == EXCLUSIONS) {
      fillExclusions(items, access);
      return;
    }
    if (page == SELECT) {
      fillSelect(items, access);
      return;
    }

    items.add(UItem.asHeader(getString(R.string.X5SavedSection)));
    items.add(
        SettingsHelper.asSwitchCG(
                SAVE_DELETED,
                SettingsHelper.applyProSpan(
                    getString(R.string.X5SavedSaveDeleted), getResourceProvider()))
            .setChecked(AyuConfig.getSaveDeletedMessages())
            .setLocked(!access)
            .slug("saveDeletedMessages"));
    items.add(
        SettingsHelper.asSwitchCG(SAVE_HISTORY, getString(R.string.X5SavedSaveHistory))
            .setChecked(AyuConfig.getSaveMessagesHistory())
            .setLocked(!access)
            .slug("saveMessagesHistory"));

    boolean savingEnabled =
        AyuConfig.getSaveDeletedMessages() || AyuConfig.getSaveMessagesHistory();
    if (savingEnabled) {
      items.add(
          UItem.asButton(EXCLUSIONS_BTN, R.drawable.msg_groups, getString(R.string.X5SavedExclusions))
              .setEnabled(access)
              .slug("saveExclusions"));
    }
    items.add(UItem.asShadow(null));

    if (savingEnabled) {
      items.add(
          SettingsHelper.asSwitchCG(
                  SAVE_MEDIA,
                  getString(R.string.X5SavedSaveMedia),
                  getString(R.string.X5SavedSaveMediaHint))
              .setChecked(AyuConfig.getSaveMedia())
              .setLocked(!access)
              .slug("saveAttachments"));
      items.add(
          UItem.asButton(SAVE_PATH, getString(R.string.X5SavedFolder), AyuConfig.getSavePathFolder())
              .setEnabled(access)
              .slug("savePath"));
      int[] options = getMaxSizeOptions();
      String[] labels = new String[options.length];
      for (int i = 0; i < options.length; i++) {
        labels[i] = getMaxSizeLabel(options[i]);
      }
      UItem slide =
          UItem.asSlideView(labels, getMaxSizeIndex(options), index -> {
            if (!access()) {
              updateRows(true);
              return;
            }
            AyuConfig.setSaveMediaMaxCacheSize(options[index]);
            AyuData.tidyUpAttachments();
            calculateAttachmentsSize();
            updateRows(true);
          });
      slide.id = MAX_SIZE;
      slide.slug("saveMediaMaxCacheSize");
      items.add(slide);
      items.add(UItem.asShadow(getMaxSizeDescription()));
    }

    items.add(UItem.asHeader(getString(R.string.X5SavedCustomize)));
    if (preview == null && getContext() != null) {
      preview = new SavedPreview(getContext(), currentAccount, getResourceProvider());
    }
    if (preview != null) {
      items.add(UItem.asCustom(PREVIEW, preview).setEnabled(false));
    }
    items.add(
        SettingsHelper.asSwitchCG(
                SEMI_TRANSPARENT, getString(R.string.X5SavedSemiTransparent))
            .setChecked(AyuConfig.getSemiTransparentDeletedMessages())
            .setLocked(!access)
            .slug("translucentDeletedMessages"));
    items.add(
        UItem.asButton(
                DELETED_ICON,
                getString(R.string.X5SavedDeletedIcon),
                getDeletedIconValue())
            .setEnabled(access)
            .slug("deletedMark"));
    if (AyuConfig.getDeletedIcon() != 0) {
      if (colors == null && getContext() != null) {
        colors =
            new SavedColorsView(
                getContext(),
                getResourceProvider(),
                index -> {
                  if (!access()) {
                    return;
                  }
                  AyuConfig.setDeletedIconColor(index);
                  AyuMessageUtils.reinitializeIcons();
                  if (preview != null) {
                    preview.refresh();
                  }
                  if (colors != null) {
                    colors.refresh(index);
                  }
                });
        colors.refresh(AyuConfig.getDeletedIconColor());
      }
      if (colors != null) {
        items.add(
            UItem.asCustom(DELETED_COLORS, colors)
                .setEnabled(access)
                .slug("deletedMarkColor"));
      }
    }
    items.add(UItem.asShadow(null));
    items.add(
        UItem.asButton(CLEAR, R.drawable.msg_clear, getString(R.string.X5SavedClear))
            .red()
            .slug("clearDatabase"));
    items.add(UItem.asShadow(null));
  }

  private void fillExclusions(ArrayList<UItem> items, boolean access) {
    boolean whitelist = AyuSaveExclusions.getSaveExclusionsWhitelist();
    String modeInfo;
    if (!whitelist) {
      modeInfo = getString(R.string.X5SavedExclAllInfo);
    } else if (AyuSaveExclusions.getSaveExclusionsAlways().isEmpty()
        && AyuSaveExclusions.getSaveExclusionsAlwaysFlags() == 0) {
      modeInfo =
          getString(R.string.X5SavedExclSelectedInfo) + " " + getString(R.string.X5SavedExclNothing);
    } else {
      modeInfo = getString(R.string.X5SavedExclSelectedInfo);
    }

    items.add(UItem.asHeader(getString(R.string.X5SavedExclModeHeader)));
    items.add(
        UItem.asRadio(EXCL_MODE_ALL, getString(R.string.X5SavedExclAll))
            .setChecked(!whitelist)
            .setEnabled(access)
            .slug("saveExclusionsAll"));
    items.add(
        UItem.asRadio(EXCL_MODE_SELECTED, getString(R.string.X5SavedExclOnlySelected))
            .setChecked(whitelist)
            .setEnabled(access)
            .slug("saveExclusionsSelected"));
    items.add(UItem.asShadow(modeInfo));

    int mainFlags =
        whitelist
            ? AyuSaveExclusions.getSaveExclusionsAlwaysFlags()
            : AyuSaveExclusions.getSaveExclusionsNeverFlags();
    Set<String> overrideIds =
        whitelist
            ? AyuSaveExclusions.getSaveExclusionsNever()
            : AyuSaveExclusions.getSaveExclusionsAlways();
    int overrideFlags =
        whitelist
            ? AyuSaveExclusions.getSaveExclusionsNeverFlags()
            : AyuSaveExclusions.getSaveExclusionsAlwaysFlags();
    boolean showOverride = mainFlags != 0 || !overrideIds.isEmpty() || overrideFlags != 0;

    items.add(UItem.asHeader(getString(R.string.X5SavedExclHeader)));
    items.add(
        UItem.asButton(
                EXCL_ALWAYS,
                getString(R.string.X5SavedAlwaysSave),
                getListValue(
                    AyuSaveExclusions.getSaveExclusionsAlways(),
                    AyuSaveExclusions.getSaveExclusionsAlwaysFlags()))
            .setEnabled(access)
            .slug("saveExclusionsAlways"));
    if (showOverride) {
      items.add(
          UItem.asButton(
                  EXCL_NEVER,
                  getString(R.string.X5SavedNeverSave),
                  getListValue(
                      AyuSaveExclusions.getSaveExclusionsNever(),
                      AyuSaveExclusions.getSaveExclusionsNeverFlags()))
              .setEnabled(access)
              .slug("saveExclusionsNever"));
    }
    items.add(UItem.asShadow(AndroidUtilities.replaceTags(getString(R.string.X5SavedExclInfo))));
  }

  private void fillSelect(ArrayList<UItem> items, boolean access) {
    int flags =
        selectAlways
            ? AyuSaveExclusions.getSaveExclusionsAlwaysFlags()
            : AyuSaveExclusions.getSaveExclusionsNeverFlags();
    items.add(UItem.asHeader(getString(R.string.X5SavedExclHeader)));
    for (int i = 0; i < CAT_FLAGS.length; i++) {
      items.add(
          SettingsHelper.asSwitchCG(CAT_FIRST + i, getString(CAT_LABELS[i]))
              .setChecked((flags & CAT_FLAGS[i]) != 0)
              .setLocked(!access)
              .slug("saveExclusionCat" + i));
    }
    items.add(UItem.asShadow(null));
    Set<String> ids =
        selectAlways
            ? AyuSaveExclusions.getSaveExclusionsAlways()
            : AyuSaveExclusions.getSaveExclusionsNever();
    items.add(
        UItem.asButton(CATS_BTN, R.drawable.msg_groups, getString(R.string.X5SavedExclHeader), getListValue(ids, 0))
            .setEnabled(access)
            .slug("saveExclusionChats"));
    items.add(UItem.asShadow(null));
  }

  private String getListValue(Set<String> ids, int flags) {
    int catCount = 0;
    int firstLabel = 0;
    for (int i = 0; i < CAT_FLAGS.length; i++) {
      if ((flags & CAT_FLAGS[i]) != 0) {
        if (catCount == 0) {
          firstLabel = CAT_LABELS[i];
        }
        catCount++;
      }
    }
    if (catCount == 0 && ids.isEmpty()) {
      return getString(R.string.X5SavedAddChats);
    }
    if (catCount == 0) {
      return LocaleController.formatPluralString("Chats", ids.size());
    }
    if (catCount == 1 && ids.isEmpty()) {
      return getString(firstLabel);
    }
    return getString(firstLabel) + " +" + (catCount - 1 + ids.size());
  }

  private int[] getMaxSizeOptions() {
    long totalDeviceSize = -1;
    try {
      StatFs stat = new StatFs(AyuConfig.getSavePath());
      totalDeviceSize = stat.getBlockCountLong() * stat.getBlockSizeLong();
    } catch (Exception ignored) {
    }
    float totalSizeInGb = (totalDeviceSize / 1024L / 1024L) / 1000.0f;
    ArrayList<Integer> options = new ArrayList<>();
    options.add(1);
    options.add(2);
    if (totalSizeInGb > 5) {
      options.add(5);
    }
    if (totalSizeInGb > 16) {
      options.add(16);
    }
    options.add(Integer.MAX_VALUE);
    int[] result = new int[options.size()];
    for (int i = 0; i < options.size(); i++) {
      result[i] = options.get(i);
    }
    return result;
  }

  private String getMaxSizeLabel(int size) {
    return size == Integer.MAX_VALUE ? "∞" : size + " GB";
  }

  private int getMaxSizeIndex(int[] options) {
    int idx = -1;
    for (int i = 0; i < options.length; i++) {
      if (options[i] == AyuConfig.getSaveMediaMaxCacheSize()) {
        idx = i;
        break;
      }
    }
    return idx < 0 ? options.length - 1 : idx;
  }

  private String getMaxSizeDescription() {
    boolean noLimit = AyuConfig.getSaveMediaMaxCacheSize() == Integer.MAX_VALUE;
    if (attachmentsSize < 0) {
      return noLimit
          ? LocaleController.formatString("X5SavedUsageNoLimit", R.string.X5SavedUsageNoLimit, "…")
          : LocaleController.formatString(
              "X5SavedUsageLimited", R.string.X5SavedUsageLimited, "…", getMaxSizeLabel(AyuConfig.getSaveMediaMaxCacheSize()));
    }
    String used = AndroidUtilities.formatFileSize(attachmentsSize);
    if (noLimit) {
      return LocaleController.formatString("X5SavedUsageNoLimit", R.string.X5SavedUsageNoLimit, used);
    }
    return LocaleController.formatString(
        "X5SavedUsageLimited",
        R.string.X5SavedUsageLimited,
        used,
        getMaxSizeLabel(AyuConfig.getSaveMediaMaxCacheSize()));
  }

  private CharSequence getDeletedIconValue() {
    var builder = new android.text.SpannableStringBuilder();
    var drawable = AyuMessageUtils.getDeletedIconPreviewDrawable();
    if (drawable != null) {
      var copy = drawable.getConstantState() != null
          ? drawable.getConstantState().newDrawable().mutate()
          : drawable;
      var span = new org.telegram.ui.Components.ColoredImageSpan(copy);
      span.setTranslateX(-dp(7));
      builder.append("\u200B").setSpan(span, 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    return builder;
  }

  private void lockedClick(View view) {
    AndroidUtilities.shakeViewSpring(view);
    BotWebViewVibrationEffect.APP_ERROR.vibrate();
    showDonateBulletin();
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    boolean access = access();
    int id = item.id;

    if (id == CLEAR) {
      confirmClear();
      return;
    }
    if (!access) {
      lockedClick(view);
      return;
    }

    if (page == EXCLUSIONS) {
      if (id == EXCL_MODE_ALL || id == EXCL_MODE_SELECTED) {
        boolean whitelist = id == EXCL_MODE_SELECTED;
        if (AyuSaveExclusions.getSaveExclusionsWhitelist() != whitelist) {
          AyuSaveExclusions.setSaveExclusionsWhitelist(whitelist);
          updateRows(true);
        }
      } else if (id == EXCL_ALWAYS) {
        presentFragment(new SavedMessagesPreferencesEntry(SELECT, true));
      } else if (id == EXCL_NEVER) {
        presentFragment(new SavedMessagesPreferencesEntry(SELECT, false));
      }
      return;
    }
    if (page == SELECT) {
      if (id >= CAT_FIRST && id < CAT_FIRST + CAT_FLAGS.length) {
        int flag = CAT_FLAGS[id - CAT_FIRST];
        int flags =
            selectAlways
                ? AyuSaveExclusions.getSaveExclusionsAlwaysFlags()
                : AyuSaveExclusions.getSaveExclusionsNeverFlags();
        flags = (flags & flag) != 0 ? flags & ~flag : flags | flag;
        if (selectAlways) {
          AyuSaveExclusions.setSaveExclusionsAlwaysFlags(flags);
        } else {
          AyuSaveExclusions.setSaveExclusionsNeverFlags(flags);
        }
        updateRows(true);
      } else if (id == CATS_BTN) {
        selectChats();
      }
      return;
    }

    switch (id) {
      case SAVE_DELETED:
        if (!AyuConfig.getSaveDeletedMessages()
            && !StorageUtils.ensureHasPermissions(getParentActivity())) {
          break;
        }
        AyuConfig.setSaveDeletedMessages(!AyuConfig.getSaveDeletedMessages());
        if (AyuConfig.getSaveDeletedMessages()) {
          AyuInfra.initializeAttachmentsFolder();
        }
        updateRows(true);
        break;
      case SAVE_HISTORY:
        AyuConfig.setSaveMessagesHistory(!AyuConfig.getSaveMessagesHistory());
        updateRows(true);
        break;
      case EXCLUSIONS_BTN:
        presentFragment(new SavedMessagesPreferencesEntry(EXCLUSIONS, true));
        break;
      case SAVE_MEDIA: {
        boolean onSwitch =
            LocaleController.isRTL
                ? x <= dp(76)
                : x >= view.getMeasuredWidth() - dp(76);
        if (onSwitch) {
          if (!AyuConfig.getSaveMedia()
              && !StorageUtils.ensureHasPermissions(getParentActivity())) {
            break;
          }
          AyuConfig.setSaveMedia(!AyuConfig.getSaveMedia());
          if (AyuConfig.getSaveMedia()) {
            AyuInfra.initializeAttachmentsFolder();
          }
          updateRows(true);
        } else if (AyuConfig.getSaveMedia()) {
          showMediaSheet();
        }
        break;
      }
      case SAVE_PATH:
        editSavePath();
        break;
      case SEMI_TRANSPARENT:
        AyuConfig.setSemiTransparentDeletedMessages(
            !AyuConfig.getSemiTransparentDeletedMessages());
        if (preview != null) {
          preview.refresh();
        }
        updateRows(true);
        break;
      case DELETED_ICON:
        showDeletedIconDialog(view);
        break;
    }
  }

  @Override
  public void onResume() {
    super.onResume();
    if (StorageUtils.arePermissionsGranted()) {
      AyuInfra.initializeAttachmentsFolder();
    }
  }

  private void selectChats() {
    Set<String> current =
        selectAlways
            ? AyuSaveExclusions.getSaveExclusionsAlways()
            : AyuSaveExclusions.getSaveExclusionsNever();
    ArrayList<Long> ids = new ArrayList<>();
    for (String s : current) {
      try {
        ids.add(Long.parseLong(s));
      } catch (NumberFormatException ignored) {
      }
    }
    UsersSelectActivity picker = new UsersSelectActivity(true, ids, 0);
    picker.setDelegate(
        (selectedIds, flags) -> {
          Set<String> result = new HashSet<>();
          for (long selectedId : selectedIds) {
            if (selectedId != 0) {
              result.add(String.valueOf(selectedId));
            }
          }
          if (selectAlways) {
            AyuSaveExclusions.setSaveExclusionsAlways(result);
          } else {
            AyuSaveExclusions.setSaveExclusionsNever(result);
          }
          updateRows(true);
        });
    presentFragment(picker);
  }

  private void editSavePath() {
    EditText field = new EditText(getContext());
    field.setSingleLine(true);
    field.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, getResourceProvider()));
    field.setPadding(dp(24), dp(12), dp(24), dp(12));
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(512)});
    field.setText(AyuConfig.getSavePath());
    field.setSelection(field.getText().length());
    showDialog(
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(R.string.X5SavedFolderPathTitle))
            .setView(field)
            .setPositiveButton(
                getString(R.string.OK),
                (d, w) -> {
                  if (!access()) {
                    return;
                  }
                  String path = field.getText().toString().trim();
                  if (path.isEmpty()) {
                    return;
                  }
                  AyuConfig.setSavePathValue(path);
                  AyuInfra.initializeAttachmentsFolder();
                  calculateAttachmentsSize();
                  updateRows(true);
                })
            .setNegativeButton(getString(R.string.Cancel), null)
            .create());
  }

  private void showDeletedIconDialog(View anchor) {
    int[] labels = {
      R.string.X5SavedIconNone,
      R.string.X5SavedIconTrash,
      R.string.X5SavedIconCross,
      R.string.X5SavedIconEye
    };
    LinearLayout layout = new LinearLayout(getContext());
    layout.setOrientation(LinearLayout.VERTICAL);
    layout.setPadding(0, dp(6), 0, dp(6));

    AlertDialog dialog =
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(R.string.X5SavedDeletedIcon))
            .setView(layout)
            .create();

    int iconColor = Theme.getColor(Theme.key_dialogTextBlack, getResourceProvider());
    for (int i = 0; i < labels.length; i++) {
      final int index = i;
      LinearLayout row = new LinearLayout(getContext());
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setPadding(dp(23), dp(12), dp(23), dp(12));
      row.setBackground(
          Theme.createSelectorDrawable(
              Theme.getColor(Theme.key_windowBackgroundWhite, getResourceProvider())));
      if (DELETED_MARK_ICONS[i] != 0) {
        ImageView icon = new ImageView(getContext());
        icon.setImageResource(DELETED_MARK_ICONS[i]);
        icon.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams iconParams =
            new LinearLayout.LayoutParams(dp(24), dp(24));
        iconParams.setMarginEnd(dp(14));
        row.addView(icon, iconParams);
      }
      TextView text = new TextView(getContext());
      text.setText(getString(labels[i]));
      text.setTextSize(16);
      text.setTextColor(iconColor);
      row.addView(text);
      row.setOnClickListener(
          v -> {
            AyuConfig.setDeletedIcon(index);
            AyuMessageUtils.reinitializeIcons();
            dialog.dismiss();
            if (preview != null) {
              preview.refresh();
            }
            updateRows(true);
          });
      layout.addView(row);
    }
    showDialog(dialog);
  }

  private void showMediaSheet() {
    if (!access()) {
      return;
    }
    var activity = getParentActivity();
    if (activity == null) {
      return;
    }
    BottomSheet.Builder builder = new BottomSheet.Builder(activity);
    builder.setApplyTopPadding(false);
    builder.setApplyBottomPadding(false);
    LinearLayout layout = new LinearLayout(activity);
    layout.setOrientation(LinearLayout.VERTICAL);
    builder.setCustomView(layout);

    HeaderCell header = new HeaderCell(activity, Theme.key_dialogTextBlue2, 21, 15, false);
    header.setText(getString(R.string.X5SavedSaveMedia).toUpperCase(LocaleController.getInstance().getCurrentLocale()));
    layout.addView(
        header,
        LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

    int[] labels = {
      R.string.X5SavedCatPrivate,
      R.string.X5SavedCatPublicChannels,
      R.string.X5SavedCatPrivateChannels,
      R.string.X5SavedCatPublicGroups,
      R.string.X5SavedCatPrivateGroups
    };
    boolean[] values = {
      AyuConfig.getSaveMediaInPrivateChats(),
      AyuConfig.getSaveMediaInPublicChannels(),
      AyuConfig.getSaveMediaInPrivateChannels(),
      AyuConfig.getSaveMediaInPublicGroups(),
      AyuConfig.getSaveMediaInPrivateGroups()
    };
    TextCheckBoxCell[] checkCells = new TextCheckBoxCell[labels.length];
    for (int i = 0; i < labels.length; i++) {
      TextCheckBoxCell cell = new TextCheckBoxCell(activity, true, false);
      cell.setTextAndCheck(getString(labels[i]), values[i], true);
      cell.setBackgroundDrawable(Theme.getSelectorDrawable(false));
      cell.setOnClickListener(v -> cell.setChecked(!cell.isChecked()));
      layout.addView(cell, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 50));
      checkCells[i] = cell;
    }

    View divider = new View(activity);
    divider.setBackgroundColor(Theme.getColor(Theme.key_divider, getResourceProvider()));
    layout.addView(
        divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));

    MaxFileSizeCell[] limiterCells = new MaxFileSizeCell[2];
    for (int i = 0; i < 2; i++) {
      MaxFileSizeCell cell = new MaxFileSizeCell(activity);
      if (i == 0) {
        cell.setText(getString(R.string.X5SavedMediaLimitCellular));
        cell.setSize(AyuConfig.getSaveMediaOnCellularDataLimit());
      } else {
        cell.setText(getString(R.string.X5SavedMediaLimitWiFi));
        cell.setSize(AyuConfig.getSaveMediaOnWiFiLimit());
      }
      layout.addView(cell, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 50));
      limiterCells[i] = cell;
    }

    FrameLayout buttons = new FrameLayout(activity);
    buttons.setPadding(dp(8), dp(8), dp(8), dp(8));
    layout.addView(buttons, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));

    TextView cancel = sheetButton(activity, getString(R.string.Cancel));
    buttons.addView(
        cancel,
        LayoutHelper.createFrame(
            LayoutHelper.WRAP_CONTENT, 36, Gravity.TOP | Gravity.LEFT));
    cancel.setOnClickListener(v -> builder.getDismissRunnable().run());

    TextView save = sheetButton(activity, getString(R.string.Save));
    buttons.addView(
        save,
        LayoutHelper.createFrame(
            LayoutHelper.WRAP_CONTENT, 36, Gravity.TOP | Gravity.RIGHT));
    save.setOnClickListener(
        v -> {
          if (!access()) {
            builder.getDismissRunnable().run();
            return;
          }
          AyuConfig.setSaveMediaInPrivateChats(checkCells[0].isChecked());
          AyuConfig.setSaveMediaInPublicChannels(checkCells[1].isChecked());
          AyuConfig.setSaveMediaInPrivateChannels(checkCells[2].isChecked());
          AyuConfig.setSaveMediaInPublicGroups(checkCells[3].isChecked());
          AyuConfig.setSaveMediaInPrivateGroups(checkCells[4].isChecked());
          AyuConfig.setSaveMediaOnCellularDataLimit(limiterCells[0].getSize());
          AyuConfig.setSaveMediaOnWiFiLimit(limiterCells[1].getSize());
          builder.getDismissRunnable().run();
        });
    showDialog(builder.create());
  }

  private TextView sheetButton(android.app.Activity activity, String title) {
    TextView textView = new TextView(activity);
    textView.setTextSize(14);
    textView.setTextColor(Theme.getColor(Theme.key_dialogTextBlue2, getResourceProvider()));
    textView.setGravity(Gravity.CENTER);
    textView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
    textView.setText(title.toUpperCase(LocaleController.getInstance().getCurrentLocale()));
    textView.setPadding(dp(10), 0, dp(10), 0);
    return textView;
  }

  private void confirmClear() {
    showDialog(
        new AlertDialog.Builder(getParentActivity(), getResourceProvider())
            .setTitle(getString(R.string.X5SavedClear))
            .setMessage(getString(R.string.X5SavedClearConfirm))
            .setPositiveButton(
                getString(R.string.OK),
                (d, w) -> {
                  AyuMessagesController.clear();
                  AyuMessagesController.clearAttachments();
                  attachmentsSize = -1;
                  calculateAttachmentsSize();
                  updateRows(true);
                })
            .setNegativeButton(getString(R.string.Cancel), null)
            .create());
  }
}
