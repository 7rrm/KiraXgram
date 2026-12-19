package uz.unnarsx.cherrygram.pillstack;

import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Isolated UI configuration. Never rewrites ghost or other account settings. */
public final class X5PillStore {
    public static final int GHOST=7, SPEED=10, WEATHER=1, RAM=8, CPU=9, GRAM=2, USD=4;
    public static final int[] ALL={GHOST,SPEED,WEATHER,RAM,CPU,GRAM,USD};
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
    public static void setEnabled(int id,boolean value) { if (known(id)) prefs().edit().putBoolean("enabled_"+id,value).apply(); }
    public static void move(int id,int direction) {
        ArrayList<Integer> ids=order(); int from=ids.indexOf(id), to=from+direction;
        if (from<0 || to<0 || to>=ids.size()) return;
        java.util.Collections.swap(ids,from,to);
        StringBuilder s=new StringBuilder(); for (int item:ids) { if (s.length()>0) s.append(','); s.append(item); }
        prefs().edit().putString("order",s.toString()).apply();
    }
    public static String currency(int id) { return prefs().getString("currency_"+id,"AUTO"); }
    public static void setCurrency(int id,String value) { prefs().edit().putString("currency_"+id,value).apply(); }
}
