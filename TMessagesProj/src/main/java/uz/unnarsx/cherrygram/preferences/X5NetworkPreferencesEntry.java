package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Intent;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import org.telegram.messenger.x5vpn.X5Vpn;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

/**
 * X5 network page — currently holds the VPN switch only.
 *
 * <p>Deliberate choices:
 * <ul>
 *   <li>The row is <b>removed</b> (not merely disabled) when {@link X5Vpn#isSupported()} is false,
 *       because the pinned core library carries one ABI; a dead switch would be worse than no switch.</li>
 *   <li>The switch defaults to off and turning it on never happens without the system consent dialog:
 *       {@link X5Vpn#setEnabled(boolean)} returns the consent Intent and we launch it; the tunnel
 *       starts on the way back via {@link #onFragmentResume()}.</li>
 *   <li>Status text is re-read on resume from the state file written by {@code :x5vpn}, because
 *       SharedPreferences is not coherent across processes.</li>
 * </ul>
 *
 * @see GhostPreferencesEntry for the row/adapter idiom used by this fork.
 */
public class X5NetworkPreferencesEntry extends BaseCGPreferencesEntry {

    private static final int VPN_ROW = 1;
    private static final int VPN_INFO = 2;
    private static final int AUTO_PROXY_ROW = 3;

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.X5NetworkTitle);
    }

    @Override
    protected String getKey() {
        return "x5network";
    }

    @Override
    public void onResume() {
        super.onResume();
        updateRows(true);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (X5Vpn.isSupported()) {
            items.add(SettingsHelper.asSwitchCG(VPN_ROW,
                    getString(R.string.X5VpnSwitch),
                    getString(R.string.X5VpnSwitchInfo))
                    .setChecked(X5Vpn.isWanted()));
            items.add(UItem.asShadow(statusText()));
        }
        // The AutoProxy row appears only once its engine exists in this build; a switch that
        // stores a value nothing reads is exactly the kind of UI this fork should not ship.
    }

    private String statusText() {
        String s = X5Vpn.state();
        if (X5Vpn.STATE_READY.equals(s)) return getString(R.string.X5VpnStatusOn);
        if (X5Vpn.STATE_CONNECTING.equals(s)) {
            String d = X5Vpn.stateDetail();
            return getString(R.string.X5VpnStatusConnecting) + (d == null || d.isEmpty() ? "" : " · " + d);
        }
        if (X5Vpn.STATE_FAILED.equals(s)) {
            String d = X5Vpn.stateDetail();
            return getString(R.string.X5VpnStatusFailed) + (d == null || d.isEmpty() ? "" : ": " + d);
        }
        return getString(R.string.X5VpnStatusOff);
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == VPN_ROW) {
            boolean want = !X5Vpn.isWanted();
            if (!want) {
                X5Vpn.setEnabled(false);
                updateRows(true);
                return;
            }
            Intent consent = X5Vpn.setEnabled(true);
            if (consent != null) {
                // First run: hand the system VPN permission dialog to the user, then start.
                android.app.Activity activity = getParentActivity(); // this fork's BaseFragment accessor
                if (activity == null) {
                    X5Vpn.setEnabled(false);
                    return;
                }
                try {
                    activity.startActivityForResult(consent, 7120);
                    AndroidUtilities.runOnUIThread(() -> X5Vpn.startAfterConsent(activity), 800);
                } catch (Throwable t) {
                    X5Vpn.setEnabled(false);
                }
            }
            updateRows(true);
        }
    }
}
