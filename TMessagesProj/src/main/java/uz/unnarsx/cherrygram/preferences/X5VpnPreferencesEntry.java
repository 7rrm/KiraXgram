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
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

/**
 * "X5Gram customization": the automatic proxy switch and the X5Gram VPN
 * tunnel for calls. Both rows are plain switches; the VPN row shows the
 * live tunnel status as its subtext, inside the same bubble.
 */
public class X5VpnPreferencesEntry extends BaseCGPreferencesEntry implements NotificationCenter.NotificationCenterDelegate {
  private static final int AUTO_PROXY_ROW = 1;
  private static final int VPN_ROW = 2;
  private static final int CONSENT_REQUEST = 7117;

  private boolean vpnOn;
  private String vpnText;
  private Runnable unwatch;

  @Override
  protected CharSequence getTitle() {
    return getString(R.string.cg_X5Page);
  }

  @Override
  protected String getKey() {
    return "x5vpn";
  }

  @Override
  public void onResume() {
    super.onResume();
    NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.proxySettingsChanged);
    this.unwatch =
        AuraVpn.watch(
            getContext(),
            (on, text) -> {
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
                getString(R.string.cg_X5ProxyRow),
                getString(autoProxy ? R.string.cg_X5ProxyRowOn : R.string.cg_X5ProxyRowOff))
            .setChecked(autoProxy));
    items.add(UItem.asShadow(null));

    items.add(UItem.asHeader(getString(R.string.cg_x5vpn_connection)));
    items.add(
        SettingsHelper.asSwitchCG(VPN_ROW, getString(R.string.cg_x5vpn_row_title), vpnStatusText())
            .setChecked(this.vpnOn));
    items.add(UItem.asShadow(null));
  }

  private String vpnStatusText() {
    if (this.vpnText != null) {
      return this.vpnText;
    }
    return getString(this.vpnOn ? R.string.cg_x5vpn_status_ready : R.string.cg_x5vpn_status_off);
  }

  @Override
  protected void onClick(UItem item, View view, int position, float x, float y) {
    if (item.id == AUTO_PROXY_ROW) {
      boolean next = !AutoProxyController.isEnabled();
      AutoProxyController.setEnabled(next);
      updateRows(true);
    } else if (item.id == VPN_ROW) {
      if (!AuraVpn.isSupported()) {
        updateRows(true);
        return;
      }
      if (this.vpnOn) {
        AuraVpn.stop(getContext());
        this.vpnOn = false;
        this.vpnText = getString(R.string.cg_x5vpn_status_stopping);
      } else {
        // Flip optimistically, like the automatic proxy switch; the
        // service confirms with its first state report right after.
        this.vpnOn = true;
        this.vpnText = getString(R.string.cg_x5vpn_status_checking);
        startVpn();
      }
      updateRows(true);
    }
  }

  private void startVpn() {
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
    if (requestCode == CONSENT_REQUEST) {
      if (resultCode == Activity.RESULT_OK) {
        AuraVpn.start(getContext(), LocaleController.getInstance().getCurrentLocale().getLanguage());
      } else {
        this.vpnOn = false;
        this.vpnText = null;
        updateRows(true);
      }
    }
  }
}
