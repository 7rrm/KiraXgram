package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import com.tele.auravpn.AuraVpn;
import java.util.ArrayList;
import org.telegram.messenger.AutoProxyController;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

/**
 * "Aura customization": the automatic proxy switch and the AuraVPN tunnel.
 * Ported from AuraGramX's NekoAuraActivity.
 */
public class AuraPreferencesEntry extends BaseCGPreferencesEntry implements NotificationCenter.NotificationCenterDelegate {
  private static final int AUTO_PROXY_ROW = 1;
  private static final int VPN_ROW = 2;
  private static final int CONSENT_REQUEST = 7117;

  private boolean vpnOn;
  private String vpnText;
  private Runnable unwatch;

  @Override
  protected CharSequence getTitle() {
    return getString(R.string.cg_AuraPage);
  }

  @Override
  protected String getKey() {
    return "aura";
  }

  @Override
  public void onResume() {
    super.onResume();
    NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.proxySettingsChanged);
    this.unwatch =
        AuraVpn.watch(
            getContext(),
            (on, text) -> {
              org.telegram.messenger.FileLog.d("AuraVpn UI: watch on=" + on + " text=" + text);
              this.vpnOn = on;
              this.vpnText = text;
              updateRows(true);
            });
    updateRows(true);
  }

  @Override
  public void onPause() {
    NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.proxySettingsChanged);
    if (this.unwatch != null) {
      this.unwatch.run();
      this.unwatch = null;
    }
    super.onPause();
  }

  @Override
  public void didReceivedNotification(int id, int account, Object... args) {
    if (id == NotificationCenter.proxySettingsChanged) {
      updateRows(true);
    }
  }

  @Override
  protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
    boolean autoProxy = AutoProxyController.isEnabled();
    items.add(
        SettingsHelper.asSwitchCG(
                AUTO_PROXY_ROW,
                getString(R.string.cg_AuraProxyRow),
                getString(autoProxy ? R.string.cg_AuraProxyRowOn : R.string.cg_AuraProxyRowOff))
            .setChecked(autoProxy));
    items.add(UItem.asShadow(null));
    items.add(UItem.asHeader(getString(R.string.cg_auravpn_connection)));
    String vpnValue =
        this.vpnText != null
            ? this.vpnText
            : getString(this.vpnOn ? R.string.cg_auravpn_status_ready : R.string.cg_auravpn_status_off);
    items.add(
        UItem.asButton(VPN_ROW, R.drawable.cg_aura_menu, getString(R.string.cg_auravpn_row_title), vpnValue));
    items.add(UItem.asShadow(null));
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (item.id == AUTO_PROXY_ROW) {
      boolean next = !AutoProxyController.isEnabled();
      AutoProxyController.setEnabled(next);
      updateRows(true);
    } else if (item.id == VPN_ROW) {
      if (!AuraVpn.isSupported()) {
        showUnsupported();
        return;
      }
      if (this.vpnOn) {
        AuraVpn.stop(getContext());
      } else {
        showTermsDialog();
      }
    }
  }

  private void showTermsDialog() {
    Activity activity = getParentActivity();
    if (activity == null) {
      return;
    }
    AlertDialog.Builder builder = new AlertDialog.Builder(activity);
    builder.setTitle(getString(R.string.cg_auravpn_app_name));
    builder.setMessage(getString(R.string.cg_auravpn_terms));
    builder.setPositiveButton(getString(R.string.cg_auravpn_start), (dialog, which) -> startVpn());
    builder.setNeutralButton(
        getString(R.string.cg_auravpn_terms_open),
        (dialog, which) -> Browser.openUrl(getContext(), AuraVpn.TERMS));
    builder.setNegativeButton(getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
    builder.show();
  }

  private void showUnsupported() {
    Activity activity = getParentActivity();
    if (activity == null) {
      return;
    }
    AlertDialog.Builder builder = new AlertDialog.Builder(activity);
    builder.setTitle(getString(R.string.cg_auravpn_app_name));
    builder.setMessage(getString(R.string.cg_auravpn_fail_not_installed));
    builder.setPositiveButton(getString(R.string.OK), (dialog, which) -> dialog.dismiss());
    builder.show();
  }

  private void startVpn() {
    org.telegram.messenger.FileLog.d("AuraVpn UI: startVpn tapped");
    Intent consent = AuraVpn.consent(getContext());
    if (consent != null) {
      startActivityForResult(consent, CONSENT_REQUEST);
    } else {
      AuraVpn.start(getContext(), LocaleController.getInstance().getCurrentLocale().getLanguage());
    }
  }

  @Override
  public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
    super.onActivityResultFragment(requestCode, resultCode, data);
    org.telegram.messenger.FileLog.d("AuraVpn UI: activity result req=" + requestCode + " res=" + resultCode);
    if (requestCode == CONSENT_REQUEST && resultCode == Activity.RESULT_OK) {
      AuraVpn.start(getContext(), LocaleController.getInstance().getCurrentLocale().getLanguage());
    }
  }

  // Kept for parity with sibling entries that theme their dialogs.
  @SuppressWarnings("unused")
  private Theme.ResourcesProvider themeProvider() {
    return getResourceProvider();
  }
}
