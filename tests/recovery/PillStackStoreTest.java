package uz.unnarsx.cherrygram.pillstack;

import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;
import java.util.*;

/** Host test of legacy migration and list-only operations, not Android UI. */
public final class PillStackStoreTest {
    static final class Preferences implements SharedPreferences, SharedPreferences.Editor {
        final Map<String,Object> values=new HashMap<>();
        public String getString(String key,String fallback){return (String)values.getOrDefault(key,fallback);}
        public boolean getBoolean(String key,boolean fallback){return (Boolean)values.getOrDefault(key,fallback);}
        public Editor edit(){return this;}
        public Editor putString(String key,String value){values.put(key,value);return this;}
        public Editor putBoolean(String key,boolean value){values.put(key,value);return this;}
        public void apply(){}
    }
    static void check(boolean value){if(!value)throw new AssertionError();}
    static ArrayList<Integer> list(Integer... ids){return new ArrayList<>(Arrays.asList(ids));}
    public static void main(String[] args){
        Preferences prefs=new Preferences();ApplicationLoader.applicationContext.prefs=prefs;
        prefs.putString("order","1,9,10,7,8,2,4").putBoolean("enabled_9",true)
          .putBoolean("enabled_1",true).putBoolean("enabled_7",true)
          .putString("currency_2","IQD").putBoolean("infinite",false).putString("weather_lat","32.6");
        check(X5PillStore.order().equals(list(1,10,7,8,2,4,11)));
        check(X5PillStore.active().equals(list(1,7)));
        X5PillStore.setShown(1,false);
        check(X5PillStore.section(false).equals(list(1,10,8,2,4,11)));
        X5PillStore.setShown(10,true);
        check(X5PillStore.active().equals(list(7,10)));
        X5PillStore.reorderSection(true,list(10,7));
        check(X5PillStore.active().equals(list(10,7)));
        X5PillStore.reorderSection(true,list(10,10));
        check(X5PillStore.active().equals(list(10,7)));
        X5PillStore.setShown(X5PillStore.STORAGE,true);
        check(X5PillStore.active().equals(list(10,7,11)));
        X5PillStore.setShown(X5PillStore.STORAGE,false);
        check(X5PillStore.active().equals(list(10,7)));
        X5PillStore.resetLists();
        check(X5PillStore.active().isEmpty());
        check(X5PillStore.order().equals(list(7,10,1,8,2,4,11)));
        check(!prefs.getBoolean("infinite",true));
        check(prefs.getString("currency_2","").equals("IQD"));
        check(prefs.getString("weather_lat","").equals("32.6"));
        check(prefs.getBoolean("enabled_9",false));
        System.out.println("PASS: legacy CPU, list moves, validation, list-only reset, unrelated preferences");
    }
}
