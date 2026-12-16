package uz.unnarsx.cherrygram.preferences;
import static org.telegram.messenger.LocaleController.getString;
import android.view.View;
import java.util.ArrayList;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import uz.unnarsx.cherrygram.material.*;
public class MaterialPlayerStylePreferencesEntry extends BaseCGPreferencesEntry {
    private PlayerStyleEditor editor;
    @Override protected CharSequence getTitle(){return getString(R.string.OEPlayerCustomize);}
    @Override protected String getKey(){return "player_style";}
    @Override protected void fillItems(ArrayList<UItem> items,UniversalAdapter adapter){
        if(editor==null){
            PlayerColors colors=PlayerColors.fromSeed(PlayerColors.fallbackSeed(getResourceProvider()),PlayerColors.isDark(getResourceProvider()));
            editor=new PlayerStyleEditor(getContext(),colors,PlayerMiniView::styleChanged);
        }
        items.add(UItem.asFullyCustom(editor));
        items.add(UItem.asButton(1,getString(R.string.OEPlayerStyleReset)));
        items.add(UItem.asShadow(null));
    }
    @Override protected void onClick(UItem item,View view,int position,float x,float y){
        if(item.id==1){PlayerStyle.reset();editor.refresh();PlayerMiniView.styleChanged();}
    }
}
