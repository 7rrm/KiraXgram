package uz.unnarsx.cherrygram.preferences;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import uz.unnarsx.cherrygram.pillstack.X5PillStore;

/** Built-in pill row only. No custom-pill editor or related dependencies. */
public class PillStackCell extends FrameLayout {
    private final ImageView icon, handle;
    private final TextView title;
    private final Theme.ResourcesProvider resources;
    public PillStackCell(Context context, Theme.ResourcesProvider resources) {
        super(context);
        this.resources=resources;
        icon=new ImageView(context);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        addView(icon,LayoutHelper.createFrame(28,28,Gravity.CENTER_VERTICAL|(LocaleController.isRTL?Gravity.RIGHT:Gravity.LEFT),18,0,18,0));
        title=new TextView(context);
        title.setTextSize(16);
        title.setSingleLine(true);
        title.setGravity(Gravity.CENTER_VERTICAL|(LocaleController.isRTL?Gravity.RIGHT:Gravity.LEFT));
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText,resources));
        addView(title,LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT,LayoutHelper.MATCH_PARENT,Gravity.CENTER_VERTICAL,LocaleController.isRTL?52:65,0,LocaleController.isRTL?65:52,0));
        handle=new ImageView(context);
        handle.setClickable(true);
        handle.setImageResource(R.drawable.list_reorder);
        handle.setScaleType(ImageView.ScaleType.CENTER);
        handle.setContentDescription(LocaleController.getString(R.string.X5PillsReorder));
        handle.setColorFilter(Theme.getColor(Theme.key_stickers_menu,resources),PorterDuff.Mode.MULTIPLY);
        addView(handle,LayoutHelper.createFrame(48,48,Gravity.CENTER_VERTICAL|(LocaleController.isRTL?Gravity.LEFT:Gravity.RIGHT),2,0,2,0));
    }
    @Override protected void onMeasure(int width,int height) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(width),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(50),MeasureSpec.EXACTLY));
    }
    private void bind(int id) {
        title.setText(PillStackPreferencesEntry.label(id));
        int res;
        switch(id){
            case X5PillStore.GHOST:res=R.drawable.x5_ghost;break;
            case X5PillStore.SPEED:res=R.drawable.x5_pill_netspeed;break;
            case X5PillStore.WEATHER:res=R.drawable.x5_extera_weather_cloudy;break;
            case X5PillStore.RAM:res=R.drawable.x5_pill_ram;break;
            case X5PillStore.GRAM:res=R.drawable.x5_extera_settings_gram_24;break;
            case X5PillStore.STORAGE:res=R.drawable.msg2_data;break;
            default:res=R.drawable.x5_extera_pillstack_usd_settings;break;
        }
        icon.setImageResource(res);
        int top,bottom;
        switch(id){
            case X5PillStore.WEATHER: top=0xFF1CA5ED;bottom=0xFF1387E1;break;
            case X5PillStore.GRAM: top=0xFF1BA4ED;bottom=0xFF1488E1;break;
            case X5PillStore.USD: top=0xFF1D8B5D;bottom=0xFF187B59;break;
            case X5PillStore.GHOST: top=0xFF9F77DF;bottom=0xFF8055BD;break;
            case X5PillStore.SPEED: top=0xFF32C0CE;bottom=0xFF1D9CC6;break;
            case X5PillStore.STORAGE: top=0xFF7D8B99;bottom=0xFF5D6B79;break;
            default: top=0xFFF09F1B;bottom=0xFFE18A11;break;
        }
        GradientDrawable badge=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});
        badge.setCornerRadius(AndroidUtilities.dp(9));
        icon.setBackground(badge);
        int padding=AndroidUtilities.dp(4);icon.setPadding(padding,padding,padding,padding);
        icon.setColorFilter(0xFFFFFFFF,PorterDuff.Mode.MULTIPLY);
    }
    public static class Factory extends UItem.UItemFactory<PillStackCell> {
        static { setup(new Factory()); }
        @Override public PillStackCell createView(Context context, RecyclerListView list, int account, int guid, Theme.ResourcesProvider resources) {
            PillStackCell cell=new PillStackCell(context,resources);
            if(list instanceof UniversalRecyclerView){
                UniversalRecyclerView recycler=(UniversalRecyclerView)list;
                cell.handle.setOnTouchListener((v,event)->{
                    if(event.getActionMasked()==MotionEvent.ACTION_DOWN && recycler.isReorderAllowed() && recycler.itemTouchHelper!=null){
                        recycler.itemTouchHelper.startDrag(recycler.getChildViewHolder(cell));
                    }
                    return false;
                });
            }
            return cell;
        }
        @Override public void bindView(View view,UItem item,boolean divider,UniversalAdapter adapter,UniversalRecyclerView list){((PillStackCell)view).bind(item.id);}
        @Override public boolean equals(UItem a,UItem b){return a.id==b.id;}
        @Override public boolean contentsEquals(UItem a,UItem b){return a.id==b.id;}
        public static UItem of(int id){UItem item=UItem.ofFactory(Factory.class);item.id=id;return item;}
    }
}
