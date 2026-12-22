package android.content;
import java.util.HashMap;
import java.util.Map;
public class SharedPreferences {
    private final Map<String, Boolean> data = new HashMap<>();
    public boolean getBoolean(String key, boolean fallback) { return data.getOrDefault(key, fallback); }
    public Editor edit() { return new Editor(); }
    public class Editor {
        public Editor putBoolean(String key, boolean value) { data.put(key, value); return this; }
        public void apply() {}
    }
}
