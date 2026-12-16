package uz.unnarsx.cherrygram.core.configs;
import android.content.SharedPreferences;
import android.view.View;
import org.telegram.messenger.ApplicationLoader;
/** Independent UI sizing, unrelated to playback entitlement or status labels. */
public final class CompactSizesConfig {
 private CompactSizesConfig() {}
 private static SharedPreferences prefs(){return ApplicationLoader.applicationContext.getSharedPreferences("x5_compact_sizes",0);}
 public static boolean top(){return prefs().getBoolean("top",true);}
 public static boolean pinned(){return prefs().getBoolean("pinned",true);}
 public static boolean music(){return prefs().getBoolean("music",true);}
 public static void toggle(String key){prefs().edit().putBoolean(key,!prefs().getBoolean(key,true)).apply();}
 public static void watch(View view,Runnable apply){
  SharedPreferences.OnSharedPreferenceChangeListener listener=(p,k)->view.post(apply);
  view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){prefs().registerOnSharedPreferenceChangeListener(listener);apply.run();}
   public void onViewDetachedFromWindow(View v){prefs().unregisterOnSharedPreferenceChangeListener(listener);}
  });
  if(view.isAttachedToWindow()){prefs().registerOnSharedPreferenceChangeListener(listener);view.post(apply);}
 }
}
