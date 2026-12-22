package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.content.Context;
import org.telegram.ui.ActionBar.AlertDialog;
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
    @Override public View createView(Context context) {
        View result=super.createView(context);
        listView.listenReorder((section,rows)->{
            if(rows.isEmpty())return;
            boolean shown=X5PillStore.enabled(rows.get(0).id);
            ArrayList<Integer> ids=new ArrayList<>();
            for(UItem row:rows)ids.add(row.id);
            X5PillStore.reorderSection(shown,ids);
        });
        listView.setReorderLongPressEnabled(false);
        listView.allowReorder(true);
        if(simpleActionBar!=null) {
            View reset=simpleActionBar.createMenu().addItem(501,R.drawable.msg_retry);
            reset.setContentDescription(getString(R.string.X5PillsReset));
            reset.setOnClickListener(v->showDialog(new AlertDialog.Builder(getParentActivity(),getResourceProvider())
                .setTitle(getString(R.string.X5PillsReset))
                .setMessage(getString(R.string.X5PillsResetInfo))
                .setPositiveButton(getString(R.string.Reset),(dialog,which)->{X5PillStore.resetLists();updateRows(true);})
                .setNegativeButton(getString(R.string.Cancel),null).create()));
        }
        return result;
    }
    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asShadow(getString(R.string.X5PillsHint)));
        items.add(SettingsHelper.asSwitchCG(101,getString(R.string.X5PillsInfinite)).setChecked(X5PillStore.prefs().getBoolean("infinite",true)));
        addSection(items,adapter,true);
        if(!X5PillStore.section(false).isEmpty()) items.add(UItem.asShadow(null));
        addSection(items,adapter,false);
        items.add(UItem.asShadow(null));
    }
    private void addSection(ArrayList<UItem> items,UniversalAdapter adapter,boolean shown) {
        ArrayList<Integer> ids=X5PillStore.section(shown);
        if(ids.isEmpty())return;
        items.add(UItem.asHeader(getString(shown?R.string.X5PillsActive:R.string.X5PillsHidden)));
        adapter.reorderSectionStart();
        for(int id:ids)items.add(PillStackCell.Factory.of(id));
        adapter.reorderSectionEnd();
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
            case X5PillStore.GRAM: return "GRAM / TON";
            case X5PillStore.USD: return "USD";
            case X5PillStore.STORAGE: res=R.string.X5PillsStorage; break;
            default: return "";
        }
        return getString(res);
    }
    @Override protected void onClick(UItem item, View view, int position,float x,float y) {
        int id=item.id;
        if(id==101){X5PillStore.prefs().edit().putBoolean("infinite",!X5PillStore.prefs().getBoolean("infinite",true)).apply();updateRows(true);return;}
        for(int known:X5PillStore.ALL) if(known==id){
            boolean shown=X5PillStore.enabled(id);
            ItemOptions options=ItemOptions.makeOptions(this,view)
                .add(shown?R.drawable.menu_hide_gift:R.drawable.msg_view_file,shown?getString(R.string.X5PillsHide):getString(R.string.X5PillsShow),()->{X5PillStore.setShown(id,!shown);updateRows(true);});
            if(id==X5PillStore.WEATHER) options.add(R.drawable.msg_settings,getString(R.string.X5PillsWeatherLocation),()->presentFragment(new WeatherLocationPreferences()));
            options.setScrimViewBackground(listView.getClipBackground(view)).show();
            return;
        }
    }
    @Override public void onResume(){super.onResume();updateRows(false);}

    public static class WeatherLocationPreferences extends BaseCGPreferencesEntry {
        @Override protected CharSequence getTitle(){return getString(R.string.X5PillsWeather);}
        @Override protected String getKey(){return "pill_weather";}
        @Override protected void fillItems(ArrayList<UItem> items,UniversalAdapter adapter){
            boolean current=X5PillStore.prefs().getBoolean("weather_current",true);
            items.add(UItem.asButton(3,R.drawable.msg_settings,getString(R.string.X5PillsWeatherToStack)));
            items.add(UItem.asShadow(null));
            items.add(UItem.asHeader(getString(R.string.X5PillsWeatherLocation)));
            items.add(UItem.asRadio(1,getString(R.string.X5PillsCurrentLocation)).setChecked(current));
            items.add(UItem.asRadio2(2,getString(R.string.X5PillsChooseLocation),current?getString(R.string.X5PillsLocationNotSet):weatherValue()).setChecked(!current));
            items.add(UItem.asShadow(getString(R.string.X5PillsWeatherInterval)));
        }
        @Override protected void onClick(UItem item,View view,int position,float x,float y){
            if(item.id==3){presentFragment(new PillStackPreferencesEntry());return;}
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
