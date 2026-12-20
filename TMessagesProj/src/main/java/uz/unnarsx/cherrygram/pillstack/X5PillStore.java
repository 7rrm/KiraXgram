package uz.unnarsx.cherrygram.pillstack;

import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Isolated UI configuration. Never rewrites ghost or other account settings. */
public final class X5PillStore {
    public static final int GHOST=7, SPEED=10, WEATHER=1, RAM=8, GRAM=2, USD=4, STORAGE=11;
    public static final int[] ALL={GHOST,SPEED,WEATHER,RAM,GRAM,USD,STORAGE};
    private X5PillStore() {}
    public static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("x5_pill_stack", 0);
    }
    public static ArrayList<Integer> order() {
        ArrayList<Integer> out=new ArrayList<>();
        Set<Integer> seen=new HashSet<>();
        for (String token:prefs().getString("order", "").split(",")) {
            try {
                int id=Integer.parseInt(token);
                if (known(id) && seen.add(id)) out.add(id);
            } catch (NumberFormatException ignored) {}
        }
        for (int id:ALL) if (seen.add(id)) out.add(id);
        return out;
    }
    private static boolean known(int id) {
        for (int item:ALL) if (item==id) return true;
        return false;
    }
    public static ArrayList<Integer> active() {
        ArrayList<Integer> result=new ArrayList<>();
        for (int id:order()) if (prefs().getBoolean("enabled_"+id,false)) result.add(id);
        return result;
    }
    public static boolean enabled(int id) { return prefs().getBoolean("enabled_"+id,false); }
    public static ArrayList<Integer> section(boolean enabled) {
        ArrayList<Integer> result=new ArrayList<>();
        for (int id:order()) if (enabled(id)==enabled) result.add(id);
        return result;
    }
    private static String serialize(ArrayList<Integer> ids) {
        StringBuilder out=new StringBuilder();
        for (int id:ids) { if(out.length()>0)out.append(','); out.append(id); }
        return out.toString();
    }
    /** Move to the end of active or the beginning of hidden, preserving all other choices. */
    public static void setShown(int id, boolean shown) {
        if(!known(id) || enabled(id)==shown) return;
        ArrayList<Integer> active=section(true), hidden=section(false);
        active.remove(Integer.valueOf(id)); hidden.remove(Integer.valueOf(id));
        if(shown) active.add(id); else hidden.add(0,id);
        active.addAll(hidden);
        prefs().edit().putBoolean("enabled_"+id,shown).putString("order",serialize(active)).apply();
    }
    public static void reorderSection(boolean shown, ArrayList<Integer> ids) {
        ArrayList<Integer> existing=section(shown);
        if(ids.size()!=existing.size() || !new HashSet<>(ids).equals(new HashSet<>(existing))) return;
        ArrayList<Integer> all=new ArrayList<>();
        if(shown){all.addAll(ids);all.addAll(section(false));}
        else {all.addAll(section(true));all.addAll(ids);}
        prefs().edit().putString("order",serialize(all)).apply();
    }
    /** Reset only active/hidden lists, not other feature preferences or cached data. */
    public static void resetLists() {
        ArrayList<Integer> ids=new ArrayList<>();
        SharedPreferences.Editor editor=prefs().edit();
        for(int id:ALL){ids.add(id);editor.putBoolean("enabled_"+id,false);}
        editor.putString("order",serialize(ids)).apply();
    }
    public static String currency(int id) { return prefs().getString("currency_"+id,"AUTO"); }
    public static void setCurrency(int id,String value) { prefs().edit().putString("currency_"+id,value).apply(); }
}
