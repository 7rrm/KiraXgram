package uz.unnarsx.cherrygram.preferences;
import static org.telegram.messenger.LocaleController.getString;
import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.ui.Cells.NotificationsCheckCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.material.MaterialConfig;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
public class MaterialPreferencesEntry extends BaseCGPreferencesEntry {
    private static final int ENABLE=1, PLAYER=2, MINI=3, CUSTOMIZE=4, LOADING=5;
    @Override public View createView(Context context){
        View view=super.createView(context);
        listView.setIgnoreDisabledItemInteractions(true);
        return view;
    }
    @Override protected CharSequence getTitle(){return getString(R.string.X5_MaterialStyles);}
    @Override protected String getKey(){return "material";}
    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter){
        boolean access=MaterialConfig.fullAccess();
        boolean active=MaterialConfig.masterEnabled();
        items.add(UItem.asHeader(getString(R.string.General)));
        items.add(SettingsHelper.asSwitchCG(ENABLE, SettingsHelper.applyProSpan(getString(R.string.X5_MaterialEnable),getResourceProvider()),getString(R.string.X5_MaterialEnableDesc))
                .setChecked(active).setLocked(!access).slug("enabled"));
        items.add(UItem.asShadow(null));
        items.add(SettingsHelper.asSwitchCG(PLAYER,getString(R.string.X5_MaterialPlayer))
                .setChecked(MaterialConfig.selected(false)).setEnabled(active).slug("musicPlayer"));
        items.add(SettingsHelper.asSwitchCG(MINI,getString(R.string.X5_MaterialMini))
                .setChecked(MaterialConfig.selected(true)).setEnabled(active).slug("miniPlayer"));
        items.add(UItem.asShadow(null));
        items.add(UItem.asButton(CUSTOMIZE,R.drawable.msg_customize,getString(R.string.OEPlayerCustomize)).slug("playerStyle"));
        items.add(UItem.asShadow(null));
        items.add(SettingsHelper.asSwitchCG(LOADING,getString(R.string.X5_MD3Loading),getString(R.string.X5_MD3LoadingInfo))
                .setChecked(MaterialConfig.loadingSelected()).setEnabled(access && active).slug("md3Loading"));
        items.add(UItem.asShadow(null));
    }
    @Override protected void onClick(UItem item,View view,int position,float x,float y){
        if(item.id==CUSTOMIZE){uz.unnarsx.cherrygram.material.PlayerSheet.openStyleEditor(this);return;}
        boolean access=MaterialConfig.fullAccess();
        boolean active=MaterialConfig.masterEnabled();
        // Keep this subordinate setting inert even if a stale adapter row reaches the callback.
        if(item.id==LOADING && (!item.enabled || !access || !active))return;
        if(!access){
            if(item.id==ENABLE){AndroidUtilities.shakeViewSpring(view);BotWebViewVibrationEffect.APP_ERROR.vibrate();showDonateBulletin();}
            return;
        }
        if(item.id==ENABLE){MaterialConfig.setMasterEnabled(!MaterialConfig.masterEnabled());}
        else {
            if(!MaterialConfig.masterEnabled())return;
            if(item.id==LOADING){
                boolean enabled=!MaterialConfig.loadingSelected();
                MaterialConfig.setLoadingEnabled(enabled);
                // Animate the same Switch as miniPlayer; it handles vibration preferences itself.
                if(view instanceof NotificationsCheckCell)((NotificationsCheckCell)view).setChecked(enabled);
            }
            else if(item.id==PLAYER || item.id==MINI){boolean mini=item.id==MINI;MaterialConfig.setEnabled(!MaterialConfig.selected(mini),mini);}
        }
        updateRows(true);
    }
}
