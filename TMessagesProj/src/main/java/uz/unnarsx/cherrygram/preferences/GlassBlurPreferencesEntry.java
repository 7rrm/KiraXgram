package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.utils.glass.GlassEngine;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig;
import uz.unnarsx.cherrygram.preferences.cells.ChatHeaderPreviewView;
import uz.unnarsx.cherrygram.preferences.cells.ChatInputPreviewView;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

/**
 * "Liquid Glass & Blur": choose the liquid glass effect (off / medium
 * devices / strong devices / auto by device performance class) and the
 * frosted blur fallback, with live header and input bar previews.
 * On low-end devices both controls are dimmed and locked.
 *
 * <p>The blur switch is the old Lite Mode blur checkbox and a non-off
 * resolved mode is the old liquid-glass checkbox (medium = the light
 * main-branch glass, strong = the full glass with backing/highlight):
 * both are mirrored into the legacy LiteMode flags so every surface
 * reading GlassSettings follows this page exactly as before.
 */
public class GlassBlurPreferencesEntry extends BaseCGPreferencesEntry {
  private static final int BLUR_ROW = 1;

  @Override
  protected CharSequence getTitle() {
    return getString(R.string.cg_X5GlassPage);
  }

  @Override
  protected String getKey() {
    return "liquidGlass";
  }

  private boolean isWeakDevice() {
    return SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_LOW;
  }

  private boolean isMediumDevice() {
    return SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_AVERAGE;
  }

  @Override
  public void onResume() {
    super.onResume();
    syncLegacyGlassFlags();
    updateRows(true);
  }

  private int resolvedGlassMode() {
    int mode = CherrygramAppearanceConfig.INSTANCE.getGlassMode();
    if (mode != CherrygramAppearanceConfig.GLASS_MODE_AUTO) {
      return mode;
    }
    int deviceClass = SharedConfig.getDevicePerformanceClass();
    if (deviceClass >= SharedConfig.PERFORMANCE_CLASS_HIGH) {
      return CherrygramAppearanceConfig.GLASS_MODE_STRONG;
    }
    if (deviceClass <= SharedConfig.PERFORMANCE_CLASS_LOW) {
      return CherrygramAppearanceConfig.GLASS_MODE_OFF;
    }
    return CherrygramAppearanceConfig.GLASS_MODE_MEDIUM;
  }

  /**
   * Mirror the page state into the legacy LiteMode flags, the same way the
   * old Power Saving checkboxes drove GlassEngine: blur switch =
   * FLAG_CHAT_BLUR, any resolved non-off mode = FLAG_LIQUID_GLASS, then
   * rebuild GlassSettings so all glass surfaces refresh instantly.
   */
  private void syncLegacyGlassFlags() {
    if (isWeakDevice()) {
      return;
    }
    boolean liquid = resolvedGlassMode() != CherrygramAppearanceConfig.GLASS_MODE_OFF;
    if (LiteMode.isEnabledSetting(LiteMode.FLAG_LIQUID_GLASS) != liquid) {
      LiteMode.toggleFlag(LiteMode.FLAG_LIQUID_GLASS, liquid);
    }
    boolean blur = CherrygramAppearanceConfig.INSTANCE.getGlassBlurEnabled();
    if (LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_BLUR) != blur) {
      LiteMode.toggleFlag(LiteMode.FLAG_CHAT_BLUR, blur);
    }
    GlassEngine.getCurrentGlassSettings();
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean weak = isWeakDevice();

    ChatHeaderPreviewView headerPreviewView = new ChatHeaderPreviewView(getContext(), this, getResourceProvider());
    headerPreviewView.setTitleCentered(CherrygramChatsConfig.INSTANCE.getCenterChatTitle());
    headerPreviewView.updateIOSUnreadBadge();
    items.add(SettingsHelper.asCustomWithBackground(headerPreviewView, 70));
    items.add(UItem.asShadow(null));

    ChatInputPreviewView inputPreviewView = new ChatInputPreviewView(getContext(), this, getResourceProvider());
    items.add(SettingsHelper.asCustomWithBackground(inputPreviewView, 62));
    items.add(UItem.asShadow(null));

    items.add(UItem.asHeader(getString(R.string.cg_X5GlassHeader)));
    UItem slide =
        UItem.asSlideView(
            new String[] {
              getString(R.string.cg_X5GlassOff),
              getString(R.string.cg_X5GlassMedium),
              getString(R.string.cg_X5GlassStrong),
              getString(R.string.cg_X5GlassAuto)
            },
            CherrygramAppearanceConfig.INSTANCE.getGlassMode(),
            this::onGlassModeChosen);
    slide.slug("liquidGlassMode");
    if (weak) {
      slide.enabled = false;
      slide.onBind(view -> view.setAlpha(0.45f));
    }
    items.add(slide);
    items.add(UItem.asShadow(null));

    items.add(UItem.asHeader(getString(R.string.cg_X5BlurHeader)));
    UItem blur =
        SettingsHelper.asSwitchCG(
                BLUR_ROW,
                getString(R.string.cg_X5GlassBlur),
                getString(R.string.cg_X5GlassBlurDesc))
            .setChecked(CherrygramAppearanceConfig.INSTANCE.getGlassBlurEnabled());
    blur.slug("liquidGlassBlur");
    if (weak) {
      blur.enabled = false;
      blur.onBind(view -> view.setAlpha(0.45f));
    }
    items.add(blur);
    items.add(UItem.asShadow(null));
  }

  private void onGlassModeChosen(int value) {
    if (isWeakDevice()) {
      updateRows(true);
      return;
    }
    if (value == CherrygramAppearanceConfig.GLASS_MODE_STRONG
        && isMediumDevice()
        && CherrygramAppearanceConfig.INSTANCE.getGlassMode() != CherrygramAppearanceConfig.GLASS_MODE_STRONG) {
      showStrongWarning();
      updateRows(true);
      return;
    }
    boolean changed = value != CherrygramAppearanceConfig.INSTANCE.getGlassMode();
    CherrygramAppearanceConfig.INSTANCE.setGlassMode(value);
    syncLegacyGlassFlags();
    updateRows(true);
    if (changed) {
      showRestartBulletin();
    }
  }

  private void showStrongWarning() {
    Activity activity = getParentActivity();
    if (activity == null) {
      return;
    }
    AlertDialog.Builder builder = new AlertDialog.Builder(activity);
    builder.setTitle(getString(R.string.cg_X5GlassWarnTitle));
    builder.setMessage(getString(R.string.cg_X5GlassWarnText));
    builder.setPositiveButton(
        getString(R.string.cg_X5GlassContinue),
        (dialog, which) -> {
          CherrygramAppearanceConfig.INSTANCE.setGlassMode(CherrygramAppearanceConfig.GLASS_MODE_STRONG);
          syncLegacyGlassFlags();
          updateRows(true);
          showRestartBulletin();
        });
    builder.setNegativeButton(getString(R.string.Cancel), (dialog, which) -> updateRows(true));
    builder.show();
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (item.id == BLUR_ROW) {
      if (isWeakDevice()) {
        updateRows(true);
        return;
      }
      CherrygramAppearanceConfig.INSTANCE.setGlassBlurEnabled(
          !CherrygramAppearanceConfig.INSTANCE.getGlassBlurEnabled());
      syncLegacyGlassFlags();
      updateRows(true);
    }
  }
}
