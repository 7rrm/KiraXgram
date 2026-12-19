package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.ItemOptions;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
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
            items.add(SettingsHelper.asSwitchCG(id, label(id)).setChecked(X5PillStore.enabled(id)));
        }
        items.add(UItem.asShadow(getString(R.string.X5PillsOrderHint)));
        items.add(SettingsHelper.asSwitchCG(101, getString(R.string.X5PillsInfinite)).setChecked(X5PillStore.prefs().getBoolean("infinite",true)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asButton(100, R.drawable.x5_pill_weather_cloudy, getString(R.string.X5PillsWeather), weatherValue()));
        items.add(UItem.asShadow(null));
    }
    private static String weatherValue() {
        if(X5PillStore.prefs().getBoolean("weather_current",true)) return getString(R.string.X5PillsCurrentLocation);
        String address=X5PillStore.prefs().getString("weather_address","");
        if(!address.isEmpty()) return address;
        String lat=X5PillStore.prefs().getString("weather_lat", ""),lon=X5PillStore.prefs().getString("weather_lon", "");
        return lat.isEmpty()||lon.isEmpty()?getString(R.string.X5PillsLocationNotSet):lat+", "+lon;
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
        if(id==100){presentFragment(new WeatherLocationPreferences());return;}
        if(id==101){X5PillStore.prefs().edit().putBoolean("infinite",!X5PillStore.prefs().getBoolean("infinite",true)).apply();updateRows(true);return;}
        for(int known:X5PillStore.ALL) if(known==id){X5PillStore.setEnabled(id,!X5PillStore.enabled(id));updateRows(true);return;}
    }
    @Override protected boolean onLongClick(UItem item,View view,int position,float x,float y) {
        final int id=item.id;
        for(int known:X5PillStore.ALL) if(known==id){
            ItemOptions.makeOptions(this,view)
                .add(R.drawable.msg_customize,getString(R.string.X5PillsMoveUp),()->{X5PillStore.move(id,-1);updateRows(true);})
                .add(R.drawable.msg_customize,getString(R.string.X5PillsMoveDown),()->{X5PillStore.move(id,1);updateRows(true);})
                .setDrawScrim(false).setDimAlpha(0).show();
            return true;
        }
        return false;
    }
    @Override public void onResume(){super.onResume();updateRows(false);}

    public static class WeatherLocationPreferences extends BaseCGPreferencesEntry {
        @Override protected CharSequence getTitle(){return getString(R.string.X5PillsWeather);}
        @Override protected String getKey(){return "pill_weather";}
        @Override protected void fillItems(ArrayList<UItem> items,UniversalAdapter adapter){
            boolean current=X5PillStore.prefs().getBoolean("weather_current",true);
            items.add(UItem.asHeader(getString(R.string.X5PillsWeatherLocation)));
            items.add(UItem.asRadio(1,getString(R.string.X5PillsCurrentLocation)).setChecked(current));
            items.add(UItem.asRadio(2,getString(R.string.X5PillsChooseLocation),current?getString(R.string.X5PillsLocationNotSet):weatherValue()).setChecked(!current));
            items.add(UItem.asShadow(getString(R.string.X5PillsWeatherInterval)));
        }
        @Override protected void onClick(UItem item,View view,int position,float x,float y){
            if(item.id==1){X5PillStore.prefs().edit().putBoolean("weather_current",true).apply();updateRows(true);}
            else if(item.id==2){
                LocationActivity picker=new LocationActivity(LocationActivity.LOCATION_TYPE_SEND);
                picker.setDelegate((location,live,notify,date,stars)->{
                    if(location==null||location.geo==null)return;
                    String address=location instanceof TLRPC.TL_messageMediaVenue?((TLRPC.TL_messageMediaVenue)location).address:"";
                    X5PillStore.prefs().edit().putBoolean("weather_current",false)
                        .putString("weather_lat",Double.toString(location.geo.lat)).putString("weather_lon",Double.toString(location.geo._long))
                        .putString("weather_address",address==null?"":address).apply();
                });
                presentFragment(picker);
            }
        }
        @Override public void onResume(){super.onResume();updateRows(false);}
    }
}
