package uz.unnarsx.cherrygram.pillstack;

import android.Manifest;
import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.net.TrafficStats;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Stories.recorder.Weather;

import java.io.BufferedReader;
import java.io.FileReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import uz.unnarsx.cherrygram.ghost.X5GhostConfig;
import uz.unnarsx.cherrygram.preferences.GhostPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.PillStackPreferencesEntry;

/** One shared stack, attached to the existing search field; it does not replace its glass. */
public class X5PillStackView extends FrameLayout implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final BaseFragment fragment;
    private final IntSupplier account;
    private final EditText search;
    private final TextView text;
    private final ArrayList<Integer> active=new ArrayList<>();
    private boolean attached, aggregated=true, lastVisible;
    private int selected, generation, observedAccount = -1;
    private float downX,downY;
    private boolean moved,longClick;
    private long prevRx=-1,prevTx,prevNetworkTime,prevTotal=-1,prevIdle;
    private int waitingId=-1;
    private boolean rateNeedsRetry;
    private final Rect visibleRect=new Rect();
    private final Runnable tick=()->{ if (visibleForUpdates()) refresh(false); };
    private final android.view.ViewTreeObserver.OnPreDrawListener visibilityObserver=this::onVisibilityPreDraw;
    private boolean onVisibilityPreDraw() {
        boolean now=visibleForUpdates();
        int currentAccount=account.getAsInt();
        boolean changedAccount=observedAccount!=currentAccount;
        if (now!=lastVisible || changedAccount) {
            if(changedAccount)rateNeedsRetry=false;
            lastVisible=now; observedAccount=currentAccount;
            generation++; waitingId=-1; removeCallbacks(tick);
            if(now) refresh(false);
        }
        return true;
    }
    private final Runnable longPress=()->{ if (!moved && current()!=0) { longClick=true; showMenu(); } };
    private final TextWatcher watcher=new TextWatcher() {
        public void beforeTextChanged(CharSequence s,int a,int c,int f) {}
        public void onTextChanged(CharSequence s,int start,int before,int count) { updateVisibility(); }
        public void afterTextChanged(Editable s) {}
    };
    public X5PillStackView(Context context,BaseFragment fragment,IntSupplier account,EditText search) {
        super(context);this.fragment=fragment;this.account=account;this.search=search;
        setClipChildren(false); setClickable(true);
        text=new TextView(context);text.setGravity(Gravity.CENTER);text.setTextSize(13);text.setSingleLine(true);
        text.setTypeface(AndroidUtilities.bold());text.setMinWidth(AndroidUtilities.dp(48));
        text.setMaxWidth(AndroidUtilities.dp(155));text.setPadding(AndroidUtilities.dp(9),0,AndroidUtilities.dp(9),0);
        addView(text,LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT,28,Gravity.CENTER));
        updateColors();reload();
    }
    public void updateColors() {
        int c=Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        text.setTextColor(c);
        text.setBackground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(14),Theme.multAlpha(c,0.09f),Theme.multAlpha(c,0.17f)));
    }
    private int current() { return active.isEmpty()?0:active.get(Math.min(selected,active.size()-1)); }
    private long interval(int id) {
        switch(id) { case X5PillStore.GHOST:case X5PillStore.SPEED:return 2000;case X5PillStore.RAM:case X5PillStore.CPU:return 3000;case X5PillStore.WEATHER:return 900000;case X5PillStore.GRAM:case X5PillStore.USD:return 300000;default:return 0; }
    }
    private void reload() {
        int prev=current();active.clear();active.addAll(X5PillStore.active());
        int i=active.indexOf(prev);if(i<0)i=active.indexOf(X5PillStore.prefs().getInt("last",0));
        selected=Math.max(0,i); generation++; waitingId=-1; rateNeedsRetry=false; resetMeasurements();updateVisibility();
    }
    private void updateVisibility() {
        boolean show=!active.isEmpty() && (search.getText()==null || search.getText().length()==0);
        if(!show && getVisibility()==VISIBLE){generation++;waitingId=-1;text.animate().cancel();text.setAlpha(1f);text.setTranslationY(0);}
        setVisibility(show?VISIBLE:GONE);removeCallbacks(tick);
        if(show && visibleForUpdates()) refresh(false);
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();attached=true;X5PillStore.prefs().registerOnSharedPreferenceChangeListener(this);search.addTextChangedListener(watcher);getViewTreeObserver().addOnPreDrawListener(visibilityObserver);lastVisible=false;reload();
    }
    @Override protected void onDetachedFromWindow() {
        attached=false;generation++;waitingId=-1;lastVisible=false;observedAccount=-1;text.animate().cancel();if(getViewTreeObserver().isAlive())getViewTreeObserver().removeOnPreDrawListener(visibilityObserver);removeCallbacks(tick);removeCallbacks(longPress);search.removeTextChangedListener(watcher);X5PillStore.prefs().unregisterOnSharedPreferenceChangeListener(this);super.onDetachedFromWindow();
    }
    @Override public void onVisibilityAggregated(boolean visible) { super.onVisibilityAggregated(visible);aggregated=visible;removeCallbacks(tick);if(visible&&visibleForUpdates())refresh(false); }
    @Override protected void onWindowVisibilityChanged(int visibility) { super.onWindowVisibilityChanged(visibility);removeCallbacks(tick);if(visibility==VISIBLE&&visibleForUpdates())refresh(false); }
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key) {
        if (key!=null && (key.startsWith("enabled_")||key.equals("order"))) reload();
        else if (key!=null && (key.startsWith("currency_")||key.startsWith("weather_"))) { generation++;waitingId=-1;rateNeedsRetry=false;if(visibleForUpdates()) refresh(false); }
    }
    private boolean visibleForUpdates() {
        if(!attached||!aggregated||getWindowVisibility()!=VISIBLE||!isShown()||getAlpha()<=0||active.isEmpty())return false;
        View v=this;
        while(v!=null){if(v.getAlpha()<=0.01f)return false;android.view.ViewParent p=v.getParent();v=p instanceof View?(View)p:null;}
        return getGlobalVisibleRect(visibleRect);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();moved=false;longClick=false;postDelayed(longPress,ViewConfiguration.getLongPressTimeout());return true;
            case MotionEvent.ACTION_MOVE:
                if(Math.abs(e.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop()||Math.abs(e.getX()-downX)>ViewConfiguration.get(getContext()).getScaledTouchSlop()){moved=true;removeCallbacks(longPress);}return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPress);
                float dy=e.getY()-downY;
                if(moved&&active.size()>1&&Math.abs(dy)>AndroidUtilities.dp(12)&&Math.abs(dy)>Math.abs(e.getX()-downX)) switchPill(dy<0?1:-1);
                else if(!moved&&!longClick) click();
                return true;
            case MotionEvent.ACTION_CANCEL:removeCallbacks(longPress);return true;
        }
        return true;
    }
    private void switchPill(int delta) {
        int next=(selected+delta+active.size())%active.size();if(next==selected)return;
        generation++;waitingId=-1;rateNeedsRetry=false;removeCallbacks(tick);
        text.animate().cancel();text.animate().alpha(0f).translationY(-delta*AndroidUtilities.dp(12)).setDuration(120).withEndAction(()->{
            selected=next;X5PillStore.prefs().edit().putInt("last",current()).apply();
            text.setTranslationY(delta*AndroidUtilities.dp(12));text.setAlpha(0f);refresh(false);
            text.animate().alpha(1f).translationY(0).setDuration(180).start();
        }).start();
    }
    private void click() {
        int id=current();
        if(id==X5PillStore.GHOST) {
            int a=account.getAsInt();
            if(!X5GhostConfig.hasAccess(a)) {
                fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(),fragment.getResourceProvider()).setTitle(LocaleController.getString(R.string.X5GhostFullSubscription)).setMessage(LocaleController.getString(R.string.X5PillsGhostAccess)).setPositiveButton(LocaleController.getString(R.string.OK),null).create());return;
            }
            X5GhostConfig.set(a,X5GhostConfig.MASTER,!X5GhostConfig.selected(a,X5GhostConfig.MASTER));refresh(true);return;
        }
        if(id==X5PillStore.SPEED||id==X5PillStore.RAM||id==X5PillStore.CPU){refresh(true);return;}
        if(id==X5PillStore.WEATHER && !X5PillStore.prefs().getBoolean("weather_disclosed",false)) {
            if(fragment.getParentActivity()==null)return;
            fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(),fragment.getResourceProvider())
                .setTitle(LocaleController.getString(R.string.X5PillsWeather))
                .setMessage(LocaleController.getString(R.string.X5PillsWeatherDisclosure))
                .setPositiveButton(LocaleController.getString(R.string.OK),(dialog,which)->{
                    X5PillStore.prefs().edit().putBoolean("weather_disclosed",true).apply();
                    if(current()==X5PillStore.WEATHER)click();
                }).setNegativeButton(LocaleController.getString(R.string.Cancel),null).create());
            return;
        }
        if(id==X5PillStore.WEATHER && !locationAllowed() && usesCurrentLocation()) {
            Weather.getUserLocation(true,location->{if(location!=null && current()==X5PillStore.WEATHER)refresh(true);});return;
        }
        if((id==X5PillStore.GRAM||id==X5PillStore.USD)&&rateNeedsRetry){refresh(true);return;}
        showMenu();
    }
    private void showMenu() {
        int id=current(); if(id==0||fragment.getParentActivity()==null)return;
        ArrayList<CharSequence> labels=new ArrayList<>();
        labels.add(LocaleController.getString(R.string.X5PillsRefresh));
        if(id==X5PillStore.GRAM||id==X5PillStore.USD)labels.add(LocaleController.getString(R.string.X5PillsCurrency));
        if(id==X5PillStore.GHOST)labels.add(LocaleController.getString(R.string.X5GhostTitle));
        labels.add(LocaleController.getString(R.string.X5PillsSettings));
        final int updatedIndex;
        if(id==X5PillStore.GRAM||id==X5PillStore.USD){
            ExchangeRates.State cached=ExchangeRates.getCached();
            String updated=cached!=null && cached.time()>0 ? DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(cached.time())) : "—";
            updatedIndex=labels.size();
            labels.add(LocaleController.getString(R.string.X5PillsLastUpdated)+": "+updated);
        } else updatedIndex=-1;
        fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(),fragment.getResourceProvider()).setTitle(PillStackPreferencesEntry.label(id)).setItems(labels.toArray(new CharSequence[0]),(d,w)->{
            if(w==updatedIndex)return;
            if(w==0)refresh(true);
            else if(w==1&&(id==X5PillStore.GRAM||id==X5PillStore.USD)) chooseCurrency(id);
            else if(w==1&&id==X5PillStore.GHOST)fragment.presentFragment(new GhostPreferencesEntry());
            else fragment.presentFragment(new PillStackPreferencesEntry());
        }).setNegativeButton(LocaleController.getString(R.string.Cancel),null).create());
    }
    private void chooseCurrency(int id) {
        String[] choices=id==X5PillStore.USD?PillStackCurrencies.getTargetCurrencies(ExchangeRates.USD):PillStackCurrencies.TARGET_CURRENCIES;
        CharSequence[] labels=new CharSequence[choices.length];
        String current=X5PillStore.currency(id);
        for(int i=0;i<choices.length;i++)labels[i]=(choices[i].equalsIgnoreCase(current)?"✓  ":"")+PillStackCurrencies.getTargetCurrencySubtext(choices[i])+" ("+choices[i]+")";
        fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(),fragment.getResourceProvider()).setTitle(LocaleController.getString(R.string.X5PillsCurrency)).setItems(labels,(d,w)->X5PillStore.setCurrency(id,choices[w])).setNegativeButton(LocaleController.getString(R.string.Cancel),null).create());
    }
    private boolean usesCurrentLocation() {return X5PillStore.prefs().getBoolean("weather_current",true);}
    private boolean locationAllowed() {return getContext().checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||getContext().checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private void schedule(int id){removeCallbacks(tick);long ms=interval(id);if(ms>0&&visibleForUpdates())postDelayed(tick,ms);}
    private void refresh(boolean force) {
        if(!visibleForUpdates())return;
        final int id=current(), a=account.getAsInt();
        schedule(id);
        if(waitingId==id)return;
        final int g=++generation;
        if(id==X5PillStore.GHOST){setText(id,"👻 "+LocaleController.getString(R.string.X5GhostTitle)+(X5GhostConfig.active(a)?" ✓":""));return;}
        if(id==X5PillStore.WEATHER){
            // Weather.fetch uses Telegram’s selected account internally. Never send from a different one.
            if(a!=UserConfig.selectedAccount){setText(id,"—");return;}
            if(!X5PillStore.prefs().getBoolean("weather_disclosed",false)){setText(id,LocaleController.getString(R.string.X5PillsWeather));return;}
            if(usesCurrentLocation()&&!locationAllowed()){setText(id,LocaleController.getString(R.string.X5PillsNoLocation));return;}
            waitingId=id;
            Utilities.Callback<Weather.State> callback=state->{if(g!=generation)return;waitingId=-1;if(current()!=id||a!=account.getAsInt()||!visibleForUpdates())return;setText(id,state==null?"—":(state.getEmoji()==null?"":state.getEmoji()+" ")+state.getTemperature());};
            if(usesCurrentLocation())Weather.fetch(false,callback);
            else try {Weather.fetch(Double.parseDouble(X5PillStore.prefs().getString("weather_lat","")),Double.parseDouble(X5PillStore.prefs().getString("weather_lon","")),callback);}catch(Exception ex){waitingId=-1;setText(id,"—");}
            return;
        }
        if(id==X5PillStore.GRAM||id==X5PillStore.USD){
            waitingId=id;
            String selection=X5PillStore.currency(id);String target=PillStackCurrencies.resolveTargetCurrency(a,selection);
            String cached=formattedRate(id,target,ExchangeRates.getCached());
            if(cached!=null){rateNeedsRetry=false;setText(id,(id==X5PillStore.GRAM?"TON ":"USD ")+cached);}
            if(force)ExchangeRates.clearCache();
            ExchangeRates.fetch(state->{if(g!=generation)return;waitingId=-1;if(current()!=id||a!=account.getAsInt()||!visibleForUpdates())return;
                String formatted=formattedRate(id,target,state);
                if(formatted==null)formatted=formattedRate(id,target,ExchangeRates.getCached());
                rateNeedsRetry=formatted==null;
                setText(id,rateNeedsRetry ? LocaleController.getString(R.string.Retry) : (id==X5PillStore.GRAM?"TON ":"USD ")+formatted);
            });return;
        }
        Utilities.globalQueue.postRunnable(()->{
            String value=id==X5PillStore.SPEED?measureNetwork():id==X5PillStore.RAM?measureRam():measureCpu();
            AndroidUtilities.runOnUIThread(()->{if(g==generation&&current()==id&&visibleForUpdates())setText(id,value==null?"—":value);});
        });
    }
    private String formattedRate(int id,String target,ExchangeRates.State state) {
        if(state==null)return null;
        BigDecimal rate=state.getRate(id==X5PillStore.GRAM?ExchangeRates.GRAM:ExchangeRates.USD,target);
        if(rate==null)return null;
        String value=PillStackCurrencies.formatFiatPrice(rate,target);
        return value!=null?value:rate.setScale(id==X5PillStore.GRAM?3:2,RoundingMode.HALF_UP).toPlainString()+" "+target;
    }
    private void setText(int id,String value) {if(current()==id)text.setText(value);}
    private String measureRam(){try{ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();((ActivityManager)getContext().getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);return info.totalMem<=0?null:"RAM "+((info.totalMem-info.availMem)*100/info.totalMem)+"%";}catch(Exception e){return null;}}
    private synchronized void resetMeasurements(){prevRx=-1;prevTotal=-1;}
    private synchronized String measureNetwork(){long rx=TrafficStats.getTotalRxBytes(),tx=TrafficStats.getTotalTxBytes(),now=SystemClock.elapsedRealtime();if(rx<0||tx<0)return null;if(prevRx<0){prevRx=rx;prevTx=tx;prevNetworkTime=now;return null;}long dt=now-prevNetworkTime;if(dt<=0)return null;long r=Math.max(0,rx-prevRx)*1000/dt,t=Math.max(0,tx-prevTx)*1000/dt;prevRx=rx;prevTx=tx;prevNetworkTime=now;return (r>=t?"↓":"↑")+AndroidUtilities.formatFileSize(Math.max(r,t))+"/s";}
    private synchronized String measureCpu(){try(BufferedReader r=new BufferedReader(new FileReader("/proc/stat"))){String line=r.readLine();if(line==null||!line.startsWith("cpu "))return null;String[] p=line.trim().split("\\s+");if(p.length<8)return null;long total=0;for(int i=1;i<=8&&i<p.length;i++)total+=Long.parseLong(p[i]);long idle=Long.parseLong(p[4])+Long.parseLong(p[5]);if(prevTotal<0){prevTotal=total;prevIdle=idle;return null;}long dt=total-prevTotal,di=idle-prevIdle;prevTotal=total;prevIdle=idle;if(dt<=0)return null;return "CPU "+Math.max(0,Math.min(100,(dt-di)*100/dt))+"%";}catch(Exception e){return null;}}
}
