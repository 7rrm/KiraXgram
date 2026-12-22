package org.telegram.messenger;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;
public final class ApplicationLoader {
    public static final Context applicationContext = new Context();
    public static final class Context {
        private final Map<String, SharedPreferences> prefs = new HashMap<>();
        public SharedPreferences getSharedPreferences(String name, int mode) {
            return prefs.computeIfAbsent(name, key -> new SharedPreferences());
        }
    }
}
