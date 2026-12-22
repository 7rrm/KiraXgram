package uz.unnarsx.cherrygram.preferences;
import static org.telegram.messenger.LocaleController.getString;
import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.core.configs.CompactSizesConfig;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
public class CompactSizesPreferencesEntry extends BaseCGPreferencesEntry {
 @Override protected CharSequence getTitle(){return getString(R.string.X5_CompactSizes);}
 @Override protected String getKey(){return "compactSizes";}
 @Override protected void fillItems(ArrayList<UItem> items,UniversalAdapter adapter){
  items.add(SettingsHelper.asSwitchCG(1,getString(R.string.X5_CompactTop)).setChecked(CompactSizesConfig.top()));
  items.add(UItem.asShadow(getString(R.string.X5_CompactTopInfo)));
  items.add(SettingsHelper.asSwitchCG(2,getString(R.string.X5_CompactPinned)).setChecked(CompactSizesConfig.pinned()));
  items.add(UItem.asShadow(getString(R.string.X5_CompactPinnedInfo)));
  items.add(SettingsHelper.asSwitchCG(3,getString(R.string.X5_CompactMusic)).setChecked(CompactSizesConfig.music()));
  items.add(UItem.asShadow(getString(R.string.X5_CompactMusicInfo)));
 }
 @Override protected void onClick(UItem item,View view,int position,float x,float y){
  if(item.id<1 || item.id>3)return;
  CompactSizesConfig.toggle(item.id==1?"top":item.id==2?"pinned":"music");updateRows(true);
 }
}
