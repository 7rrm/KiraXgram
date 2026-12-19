package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LocationActivity;
import org.telegram.tgnet.TLRPC;
import java.util.ArrayList;
import uz.unnarsx.cherrygram.pillstack.X5PillStore;

/** Settings for the single search-field pill stack. */
public class PillStackPreferencesEntry extends BaseCGPreferencesEntry {
    @Override protected CharSequence getTitle() { return getString(R.string.X5PillsTitle); }
    @Override protected String getKey() { return "pillstack"; }
    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asShadow(getString(R.string.X5PillsHint)));
        for (int id:X5PillStore.order()) {
            items.add(UItem.asButton(id, 0, label(id), getString(X5PillStore.enabled(id) ? R.string.X5PillsEnabled : R.string.X5PillsDisabled)));
        }
        items.add(UItem.asShadow(getString(R.string.X5PillsOrderHint)));
        items.add(UItem.asButton(100, getString(R.string.X5PillsWeatherLocation)));
        items.add(UItem.asShadow(null));
    }
    public static String label(int id) {
        int res;
        switch (id) {
            case X5PillStore.GHOST: res=R.string.X5GhostTitle; break;
            case X5PillStore.SPEED: res=R.string.X5PillsSpeed; break;
            case X5PillStore.WEATHER: res=R.string.X5PillsWeather; break;
            case X5PillStore.RAM: res=R.string.X5PillsRam; break;
            case X5PillStore.CPU: res=R.string.X5PillsCpu; break;
            case X5PillStore.GRAM: return "GRAM / TON";
            case X5PillStore.USD: return "USD";
            default: return "";
        }
        return getString(res);
    }
    @Override protected void onClick(UItem item, View view, int position,float x,float y) {
        int id=item.id;
        if (id==100) { chooseLocation(); return; }
        CharSequence[] options={getString(X5PillStore.enabled(id)?R.string.X5PillsHide:R.string.X5PillsShow),getString(R.string.X5PillsMoveUp),getString(R.string.X5PillsMoveDown)};
        showDialog(new AlertDialog.Builder(getParentActivity(),getResourceProvider()).setTitle(label(id)).setItems(options,(dialog,which)->{
            if (which==0) X5PillStore.setEnabled(id,!X5PillStore.enabled(id));
            else X5PillStore.move(id,which==1?-1:1);
            updateRows(true);
        }).setNegativeButton(getString(R.string.Cancel),null).create());
    }
    private void chooseLocation() {
        CharSequence[] options={getString(R.string.X5PillsCurrentLocation),getString(R.string.X5PillsChooseLocation)};
        showDialog(new AlertDialog.Builder(getParentActivity(),getResourceProvider()).setTitle(getString(R.string.X5PillsWeatherLocation)).setItems(options,(d,w)->{
            if (w==0) X5PillStore.prefs().edit().putBoolean("weather_current",true).apply();
            else {
                LocationActivity picker=new LocationActivity(LocationActivity.LOCATION_TYPE_SEND);
                picker.setDelegate((location,live,notify,date,stars)->{
                    if (location==null || location.geo==null) return;
                    String address=location instanceof TLRPC.TL_messageMediaVenue ? ((TLRPC.TL_messageMediaVenue)location).address : "";
                    X5PillStore.prefs().edit().putBoolean("weather_current",false)
                        .putString("weather_lat",Double.toString(location.geo.lat))
                        .putString("weather_lon",Double.toString(location.geo._long))
                        .putString("weather_address",address==null?"":address).apply();
                });
                presentFragment(picker);
            }
        }).setNegativeButton(getString(R.string.Cancel),null).create());
    }
}
