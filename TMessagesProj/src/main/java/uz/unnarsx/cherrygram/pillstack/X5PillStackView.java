package uz.unnarsx.cherrygram.pillstack;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.transition.ChangeBounds;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.ViewGroup;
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
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.util.SparseArray;
import android.util.TypedValue;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.CacheControlActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.LoadingDrawable;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Stories.recorder.Weather;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.function.IntSupplier;

import uz.unnarsx.cherrygram.core.ui.CGBulletinCreator;
import uz.unnarsx.cherrygram.ghost.X5GhostConfig;
import uz.unnarsx.cherrygram.preferences.GhostPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.PillStackPreferencesEntry;

/** One shared stack, attached to the existing search field; it does not replace its glass.
 * LoadingDrawable/ChangeBounds behavior follows exteraless pillstack BasePill at
 * 0a2820e71d0b59993eac9d018912518b751636f1 (GPL-3.0).
 * Swipe and pill appearance also follow exteraGram b4d852f48f2734a0bee1a74a0939be621612262a.
 * Copyright exteraGram contributors, GPL-3.0-or-later; see third_party/exteragram/ADDITIONAL_TERMS.md.
 */
public class X5PillStackView extends FrameLayout implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final BaseFragment fragment;
    private final IntSupplier account;
    private final EditText search;
    private AnimatedTextView text;
    private LinearLayout pillContent;
    private ImageView icon;
    private final ArrayList<Integer> active=new ArrayList<>();
    private boolean attached, aggregated=true, lastVisible;
    private int selected, generation, observedAccount = -1;
    private float downX,downY;
    private boolean moved,longClick,swiping;
    private float swipeProgress;
    private int swipeDirection;
    private ValueAnimator swipeAnimator;
    private LinearLayout previewContent;
    private AnimatedTextView previewText;
    private ImageView previewIcon;
    private final HashMap<Integer,String> lastTexts=new HashMap<>();
    private final HashMap<Integer,Integer> lastIcons=new HashMap<>();
    private static class PillViews {
        final LinearLayout content;
        final ImageView icon;
        final AnimatedTextView text;
        PillViews(LinearLayout content, ImageView icon, AnimatedTextView text) {
            this.content=content; this.icon=icon; this.text=text;
        }
    }
    private final HashMap<Integer,PillViews> pillViews = new HashMap<>();
    private int currentIcon;
    private long prevRx=-1,prevTx,prevNetworkTime;
    private long weatherUpdatedAt;
    private int waitingId=-1;
    private static final SparseArray<Long> successfulMeasurements = new SparseArray<>();
    private static long lastKnownCacheSize=-1,lastStorageUpdatedAt;
    private static float lastStorageProgress;
    private static boolean calculatingStorage;
    private boolean rateNeedsRetry, loading;
    private LoadingDrawable loadingDrawable;
    private final RectF loadingRect=new RectF();
    private final Runnable loadingTimeout=this::onLoadingTimeout;
    private void onLoadingTimeout(){
        if(!loading)return;
        generation++; waitingId=-1; stopLoading();
        if(current()==X5PillStore.USD||current()==X5PillStore.GRAM){
            String target=PillStackCurrencies.resolveTargetCurrency(account.getAsInt(),X5PillStore.currency(current()));
            String cached=formattedRate(current(),target,ExchangeRates.getCached());
            rateNeedsRetry=cached==null;
            setText(current(),cached==null?LocaleController.getString(R.string.Retry):cached);
        } else if(current()==X5PillStore.WEATHER) setText(current(),LocaleController.getString(R.string.Retry));
    }
    private final Rect visibleRect=new Rect();
    private final Runnable tick=()->{ if (visibleForUpdates()) refresh(false); };
    private final android.view.ViewTreeObserver.OnPreDrawListener visibilityObserver=this::onVisibilityPreDraw;
    private boolean onVisibilityPreDraw() {
        boolean now=visibleForUpdates();
        int currentAccount=account.getAsInt();
        boolean changedAccount=observedAccount!=currentAccount;
        if (now!=lastVisible || changedAccount) {
            if(changedAccount){
                rateNeedsRetry=false;weatherUpdatedAt=0;lastTexts.clear();lastIcons.clear();
                // Do not retain account-specific display state in the per-pill views.
                cancelSwipeAnimation();resetSwipe();
                for(PillViews views:pillViews.values()){
                    views.text.setText("",false);views.text.setVisibility(GONE);
                    views.icon.setVisibility(GONE);
                }
            }
            lastVisible=now; observedAccount=currentAccount;
            generation++; waitingId=-1; stopLoading(); removeCallbacks(tick);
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
        bindPill(0);
        updateColors();reload();
    }
    private PillViews viewsFor(int id) {
        PillViews views=pillViews.get(id);
        if(views!=null)return views;
        LinearLayout content=new LinearLayout(getContext());
        content.setOrientation(LinearLayout.HORIZONTAL);content.setGravity(Gravity.CENTER);
        content.setMinimumWidth(AndroidUtilities.dp(48));content.setPadding(AndroidUtilities.dp(8),0,AndroidUtilities.dp(8),0);
        ImageView image=new ImageView(getContext());image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        content.addView(image,LayoutHelper.createLinear(16,16,Gravity.CENTER_VERTICAL,0,0,4,0));
        AnimatedTextView label=new AnimatedTextView(getContext(),true,true,true);
        label.setTextSize(AndroidUtilities.dp(13));label.setTypeface(AndroidUtilities.bold());
        label.setIncludeFontPadding(false);label.adaptWidth=true;
        content.addView(label,LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT,LayoutHelper.WRAP_CONTENT,Gravity.CENTER_VERTICAL));
        addView(content,LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT,28,Gravity.CENTER_VERTICAL | (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT)));
        content.setVisibility(GONE);ScaleStateListAnimator.apply(content);
        views=new PillViews(content,image,label);pillViews.put(id,views);return views;
    }
    private void bindPill(int id) {
        if(pillContent!=null)pillContent.setVisibility(GONE);
        PillViews views=viewsFor(id);
        pillContent=views.content;icon=views.icon;text=views.text;
        pillContent.setTranslationY(0);pillContent.setAlpha(1f);
        pillContent.setScaleX(1f);pillContent.setScaleY(1f);
        pillContent.setVisibility(VISIBLE);
        currentIcon=lastIcons.containsKey(id)?lastIcons.get(id):0;
    }
    public void updateColors() { applyPillStyle(current()); }
    private boolean isRate(int id){return id==X5PillStore.GRAM||id==X5PillStore.USD;}
    private Drawable pillBackground(int id,int color){
        if(isRate(id)){
            int top=id==X5PillStore.GRAM?0xFF1BA4ED:0xFF1D8B5D;
            int bottom=id==X5PillStore.GRAM?0xFF1488E1:0xFF187B59;
            GradientDrawable background=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});
            background.setCornerRadius(AndroidUtilities.dp(14));
            return background;
        }
        return Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(14),Theme.multAlpha(color,0.09f),Theme.multAlpha(color,0.17f));
    }
    private void applyPillStyle(int id){
        int color=isRate(id)?0xFFFFFFFF:Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        text.setTextColor(color);pillContent.setBackground(pillBackground(id,color));
        if(icon.getDrawable()!=null)icon.setColorFilter(color);
    }
    private int current() { return active.isEmpty()?0:active.get(Math.min(selected,active.size()-1)); }
    private long interval(int id) {
        switch(id) { case X5PillStore.GHOST:case X5PillStore.SPEED:return 2000;case X5PillStore.RAM:return 3000;case X5PillStore.WEATHER:return 1200000;case X5PillStore.GRAM:case X5PillStore.USD:return 300000;case X5PillStore.STORAGE:return 180000;default:return 0; }
    }
    private void reload() {
        cancelSwipeAnimation();resetSwipe();
        int prev=current();active.clear();active.addAll(X5PillStore.active());
        int i=active.indexOf(prev);if(i<0)i=active.indexOf(X5PillStore.prefs().getInt("last",0));
        selected=Math.max(0,i); if(prev!=current())bindPill(current()); generation++; waitingId=-1; stopLoading(); rateNeedsRetry=false; resetMeasurements();updateVisibility();
    }
    private void updateVisibility() {
        boolean show=!active.isEmpty() && (search.getText()==null || search.getText().length()==0);
        if(!show && getVisibility()==VISIBLE){cancelSwipeAnimation();resetSwipe();generation++;waitingId=-1;stopLoading();}
        setVisibility(show?VISIBLE:GONE);removeCallbacks(tick);
        if(show && visibleForUpdates()) refresh(false);
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();attached=true;X5PillStore.prefs().registerOnSharedPreferenceChangeListener(this);search.addTextChangedListener(watcher);getViewTreeObserver().addOnPreDrawListener(visibilityObserver);lastVisible=false;reload();
    }
    @Override protected void onDetachedFromWindow() {
        attached=false;cancelSwipeAnimation();resetSwipe();generation++;waitingId=-1;stopLoading();lastVisible=false;observedAccount=-1;if(getViewTreeObserver().isAlive())getViewTreeObserver().removeOnPreDrawListener(visibilityObserver);removeCallbacks(tick);removeCallbacks(longPress);search.removeTextChangedListener(watcher);X5PillStore.prefs().unregisterOnSharedPreferenceChangeListener(this);super.onDetachedFromWindow();
    }
    @Override public void onVisibilityAggregated(boolean visible) { super.onVisibilityAggregated(visible);aggregated=visible;removeCallbacks(tick);if(visible&&visibleForUpdates())refresh(false); }
    @Override protected void onWindowVisibilityChanged(int visibility) { super.onWindowVisibilityChanged(visibility);removeCallbacks(tick);if(visibility==VISIBLE&&visibleForUpdates())refresh(false); }
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key) {
        if (key!=null && (key.startsWith("enabled_")||key.equals("order"))) reload();
        else if (key!=null && (key.startsWith("currency_")||key.startsWith("weather_"))) { if(key.startsWith("weather_")){weatherUpdatedAt=0;lastTexts.remove(X5PillStore.WEATHER);lastIcons.remove(X5PillStore.WEATHER);} else {lastTexts.remove(X5PillStore.GRAM);lastTexts.remove(X5PillStore.USD);} generation++;waitingId=-1;stopLoading();rateNeedsRetry=false;if(visibleForUpdates()) refresh(false); }
    }
    private boolean visibleForUpdates() {
        if(!attached||!aggregated||getWindowVisibility()!=VISIBLE||!isShown()||getAlpha()<=0||active.isEmpty())return false;
        View v=this;
        while(v!=null){if(v.getAlpha()<=0.01f)return false;android.view.ViewParent p=v.getParent();v=p instanceof View?(View)p:null;}
        return getGlobalVisibleRect(visibleRect);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelSwipeAnimation(); resetSwipe();
                downX=e.getX();downY=e.getY();moved=false;longClick=false;swiping=false;
                postDelayed(longPress,ViewConfiguration.getLongPressTimeout());return true;
            case MotionEvent.ACTION_MOVE: {
                float dx=e.getX()-downX,dy=e.getY()-downY;
                int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
                if(Math.abs(dy)>slop||Math.abs(dx)>slop){moved=true;removeCallbacks(longPress);}
                if(!longClick && active.size()>1 && Math.abs(dy)>slop && Math.abs(dy)>Math.abs(dx)){
                    swiping=true;
                    if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
                    int direction=dy<0?1:-1;
                    if(direction!=swipeDirection)preparePreview(direction);
                    swipeProgress=Math.abs(dy)/Math.max(1f,getHeight());
                    applySwipe(swipeProgress,direction);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                if(swiping){
                    boolean commit=PillSwipeMath.shouldCommit(swipeProgress,e.getActionMasked()==MotionEvent.ACTION_UP,nextIndex(swipeDirection));
                    animateSwipe(commit);
                } else if(e.getActionMasked()==MotionEvent.ACTION_UP && !moved&&!longClick) click();
                swiping=false;return true;
        }
        return true;
    }
    private int nextIndex(int direction){
        // With one visible pill, wrapping would animate the same View as both the
        // outgoing and incoming capsule. Treat it as an edge instead.
        if(active.size()<2)return -1;
        return PillSwipeMath.next(selected,active.size(),direction,X5PillStore.prefs().getBoolean("infinite",true));
    }
    /** Use only data already known for this account/selection; never invent a measurement. */
    private String availableText(int id) {
        if(id==X5PillStore.GHOST) return LocaleController.getString(R.string.X5GhostTitle)+(X5GhostConfig.active(account.getAsInt())?" ✓":"");
        if(id==X5PillStore.STORAGE && lastKnownCacheSize>=0) return AndroidUtilities.formatFileSize(lastKnownCacheSize);
        if(id==X5PillStore.GRAM||id==X5PillStore.USD){
            String target=PillStackCurrencies.resolveTargetCurrency(account.getAsInt(),X5PillStore.currency(id));
            String price=formattedRate(id,target,ExchangeRates.getCached());
            if(price!=null)return price;
        }
        return lastTexts.get(id);
    }
    private void preparePreview(int direction){
        swipeDirection=direction;
        int next=nextIndex(direction);
        if(next<0){if(previewContent!=null)previewContent.setVisibility(GONE);return;}
        if(previewContent!=null && previewContent!=pillContent)previewContent.setVisibility(GONE);
        PillViews preview=viewsFor(active.get(next));
        previewContent=preview.content;previewIcon=preview.icon;previewText=preview.text;
        int previewId=active.get(next);
        int color=isRate(previewId)?0xFFFFFFFF:Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        previewContent.setBackground(pillBackground(previewId,color));
        String previewValue=availableText(previewId);
        previewText.setTextColor(color);previewText.setText(previewValue==null?"":previewValue,false);
        previewText.setVisibility(previewValue==null?GONE:VISIBLE);
        if(previewId==X5PillStore.STORAGE) previewIcon.setImageDrawable(new StorageProgressDrawable(color,lastStorageProgress));
        else previewIcon.setImageResource(lastIcons.containsKey(previewId)?lastIcons.get(previewId):iconFor(previewId));
        previewIcon.setVisibility(previewValue==null?GONE:VISIBLE);
        previewIcon.setColorFilter(color);previewContent.setVisibility(VISIBLE);
    }
    private void applySwipe(float progress,int direction){
        if(nextIndex(direction)<0){
            float damped=PillSwipeMath.edgeProgress(progress);
            pillContent.setTranslationY(-direction*getHeight()*damped);
            pillContent.setAlpha(1f);pillContent.setScaleX(1f);pillContent.setScaleY(1f);return;
        }
        float p=Math.min(progress,1f);
        pillContent.setTranslationY(-direction*getHeight()*p);pillContent.setAlpha(1f-p);
        pillContent.setScaleX(1f-.2f*p);pillContent.setScaleY(1f-.2f*p);
        if(previewContent!=null){
            previewContent.setTranslationY(direction*getHeight()*(1f-p));previewContent.setAlpha(p);
            previewContent.setScaleX(.8f+.2f*p);previewContent.setScaleY(.8f+.2f*p);
        }
    }
    private void animateSwipe(boolean commit){
        cancelSwipeAnimation();
        final int direction=swipeDirection;
        float target=commit?1f:0f;
        swipeAnimator=ValueAnimator.ofFloat(swipeProgress,target);
        swipeAnimator.setDuration(commit?250:200);
        if(commit)swipeAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        swipeAnimator.addUpdateListener(a->applySwipe((Float)a.getAnimatedValue(),direction));
        swipeAnimator.addListener(new AnimatorListenerAdapter(){
            private boolean cancelled;
            @Override public void onAnimationCancel(Animator animation){cancelled=true;}
            @Override public void onAnimationEnd(Animator animation){
                swipeAnimator=null;
                if(cancelled)return;
                if(commit){
                    int next=nextIndex(direction);
                    if(next>=0){
                        stopLoading();generation++;waitingId=-1;rateNeedsRetry=false;removeCallbacks(tick);
                        selected=next;X5PillStore.prefs().edit().putInt("last",current()).apply();
                        int id=current();
                        // Keep the incoming view itself, rather than copying its text into
                        // the outgoing AnimatedTextView after the swipe finishes.
                        bindPill(id);
                        previewContent=null;previewIcon=null;previewText=null;
                        applyPillStyle(id);
                        refresh(false);
                    }
                }
                resetSwipe();
            }
        });
        swipeAnimator.start();
    }
    private void cancelSwipeAnimation(){if(swipeAnimator!=null){ValueAnimator a=swipeAnimator;swipeAnimator=null;a.cancel();}}
    private void resetSwipe(){
        swipeProgress=0;swipeDirection=0;
        pillContent.setTranslationY(0);pillContent.setAlpha(1f);pillContent.setScaleX(1f);pillContent.setScaleY(1f);
        if(previewContent!=null){
            previewContent.setVisibility(GONE);previewContent.setTranslationY(0);
            previewContent.setAlpha(1f);previewContent.setScaleX(1f);previewContent.setScaleY(1f);
        }
    }
    private void click() {
        int id=current();
        if(id==X5PillStore.STORAGE) { openCacheControl(); return; }
        if(id==X5PillStore.GHOST) {
            int a=account.getAsInt();
            if(!X5GhostConfig.hasAccess(a)) {
                CGBulletinCreator.INSTANCE.createRequireDonateBulletin(fragment);return;
            }
            X5GhostConfig.set(a,X5GhostConfig.MASTER,!X5GhostConfig.selected(a,X5GhostConfig.MASTER));refresh(true);return;
        }
        if(id==X5PillStore.SPEED||id==X5PillStore.RAM){refresh(true);return;}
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
        if(id==X5PillStore.WEATHER&&android.text.TextUtils.equals(text.getText(),LocaleController.getString(R.string.Retry))){refresh(true);return;}
        if((id==X5PillStore.GRAM||id==X5PillStore.USD)&&rateNeedsRetry){refresh(true);return;}
        showMenu();
    }
    private void showMenu() {
        int id=current(); if(id==0||fragment.getParentActivity()==null)return;
        ItemOptions options=ItemOptions.makeOptions(fragment,this)
            .add(R.drawable.msg_retry,LocaleController.getString(R.string.X5PillsRefresh),()->refresh(true));
        if(id==X5PillStore.GRAM||id==X5PillStore.USD)
            options.add(R.drawable.msg_language,LocaleController.getString(R.string.X5PillsCurrency),()->chooseCurrency(id));
        if(id==X5PillStore.GHOST)
            options.add(R.drawable.x5_ghost,LocaleController.getString(R.string.X5GhostTitle),()->fragment.presentFragment(new GhostPreferencesEntry()));
        if(id==X5PillStore.STORAGE)
            options.add(R.drawable.msg2_data,LocaleController.getString(R.string.StorageUsage),this::openCacheControl);
        if(id==X5PillStore.WEATHER)
            options.add(R.drawable.msg_settings,LocaleController.getString(R.string.X5PillsSettings),()->fragment.presentFragment(new PillStackPreferencesEntry.WeatherLocationPreferences()));
        else options.add(R.drawable.msg_settings,LocaleController.getString(R.string.X5PillsSettings),()->fragment.presentFragment(new PillStackPreferencesEntry()));
        long updatedAt=0;
        if(id==X5PillStore.GRAM||id==X5PillStore.USD){
            ExchangeRates.State cached=ExchangeRates.getCached();
            String target=PillStackCurrencies.resolveTargetCurrency(account.getAsInt(),X5PillStore.currency(id));
            if(cached!=null && formattedRate(id,target,cached)!=null) updatedAt=cached.time();
        } else if(id==X5PillStore.WEATHER) {
            updatedAt=weatherUpdatedAt;
        } else if(id==X5PillStore.SPEED||id==X5PillStore.RAM) {
            updatedAt=successfulMeasurements.get(id,0L);
        } else if(id==X5PillStore.STORAGE) {
            updatedAt=lastStorageUpdatedAt;
        }
        if(updatedAt>0){
            TextView updated=new TextView(options.getContext());
            updated.setTextSize(TypedValue.COMPLEX_UNIT_DIP,13);
            updated.setTextColor(Theme.getColor(Theme.key_groupcreate_sectionText,fragment.getResourceProvider()));
            updated.setGravity(LocaleController.isRTL?Gravity.RIGHT:Gravity.LEFT);
            updated.setPadding(AndroidUtilities.dp(18),AndroidUtilities.dp(9),AndroidUtilities.dp(18),AndroidUtilities.dp(9));
            updated.setTag(R.id.fit_width_tag,1);
            updated.setText(LocaleController.getString(R.string.X5PillsLastUpdated)+": "+DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(updatedAt)));
            options.addGap().addView(updated,LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,LayoutHelper.WRAP_CONTENT));
        }
        options.setDrawScrim(false).setDimAlpha(0).show();
    }
    private void openCacheControl() {
        if(fragment.getParentActivity()!=null) fragment.presentFragment(new CacheControlActivity());
    }
    private void chooseCurrency(int id) {
        if(fragment.getParentActivity()==null)return;
        String[] choices=id==X5PillStore.USD?PillStackCurrencies.getTargetCurrencies(ExchangeRates.USD):PillStackCurrencies.TARGET_CURRENCIES;
        String selected=X5PillStore.currency(id);
        ItemOptions options=ItemOptions.makeOptions(fragment,this);
        for(String choice:choices){
            String label=(choice.equalsIgnoreCase(selected)?"✓  ":"")+PillStackCurrencies.getTargetCurrencySubtext(choice)+" ("+choice+")";
            options.add(label,()->X5PillStore.setCurrency(id,choice));
        }
        options.setDrawScrim(false).setDimAlpha(0).show();
    }
    private boolean usesCurrentLocation() {return X5PillStore.prefs().getBoolean("weather_current",true);}
    private boolean locationAllowed() {return getContext().checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||getContext().checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private void schedule(int id){removeCallbacks(tick);long ms=interval(id);if(ms>0&&visibleForUpdates())postDelayed(tick,ms);}
    private void refresh(boolean force) {
        if(!visibleForUpdates())return;
        final int id=current(), a=account.getAsInt();
        schedule(id);
        if(waitingId==id||loading)return;
        final int g=++generation;
        if(id==X5PillStore.GHOST){setText(id,LocaleController.getString(R.string.X5GhostTitle)+(X5GhostConfig.active(a)?" ✓":""));return;}
        if(id==X5PillStore.STORAGE){refreshStorage(force,g);return;}
        if(id==X5PillStore.WEATHER){
            if(!loading && waitingId!=id && android.text.TextUtils.isEmpty(text.getText()))setIcon(R.drawable.x5_extera_weather_cloudy);
            // Weather.fetch uses Telegram’s selected account internally. Never send from a different one.
            if(a!=UserConfig.selectedAccount){setText(id,"—");return;}
            if(!X5PillStore.prefs().getBoolean("weather_disclosed",false)){setText(id,LocaleController.getString(R.string.X5PillsWeather));return;}
            if(usesCurrentLocation()&&!locationAllowed()){setText(id,LocaleController.getString(R.string.X5PillsNoLocation));return;}
            String cachedWeather=lastTexts.get(id);
            if(!force && cachedWeather==null){
                Weather.State cachedState=Weather.getCached();
                long cachedAt=Weather.getCachedUpdatedAt(cachedState);
                boolean sameLocation=usesCurrentLocation();
                if(!sameLocation && cachedState!=null){
                    try{
                        sameLocation=Math.round(Double.parseDouble(X5PillStore.prefs().getString("weather_lat",""))*1000)==Math.round(cachedState.lat*1000)
                                && Math.round(Double.parseDouble(X5PillStore.prefs().getString("weather_lon",""))*1000)==Math.round(cachedState.lng*1000);
                    }catch(Exception ignored){}
                }
                if(sameLocation && cachedState!=null && cachedAt>0 && System.currentTimeMillis()-cachedAt<interval(id)){
                    weatherUpdatedAt=cachedAt;setWeatherIcon(cachedState.getEmoji());
                    cachedWeather=(weatherIcon(cachedState.getEmoji())==0&&cachedState.getEmoji()!=null?cachedState.getEmoji()+" ":"")+cachedState.getTemperature();
                }
            }
            if(!force && cachedWeather!=null && weatherUpdatedAt>0 && System.currentTimeMillis()-weatherUpdatedAt<interval(id)){setText(id,cachedWeather);return;}
            waitingId=id;startLoading();
            Utilities.Callback<Weather.State> callback=state->postDelayed(()->{if(g!=generation)return;waitingId=-1;stopLoading();if(current()!=id||a!=account.getAsInt()||!visibleForUpdates())return;
                if(state==null)setText(id,LocaleController.getString(R.string.Retry));
                else {weatherUpdatedAt=Weather.getCachedUpdatedAt(state);setWeatherIcon(state.getEmoji());setText(id,(weatherIcon(state.getEmoji())==0&&state.getEmoji()!=null?state.getEmoji()+" ":"")+state.getTemperature());}
            },300);
            // Weather's underlying cache is hourly, while the pill refresh cadence is
            // twenty minutes. Force a new request once the last successful result ages
            // past that cadence; a failed refresh keeps the prior success timestamp.
            boolean forceWeather=force || weatherUpdatedAt>0 &&
                    System.currentTimeMillis()-weatherUpdatedAt>=interval(id);
            if(usesCurrentLocation())Weather.fetch(false,forceWeather,callback);
            else try {Weather.fetch(Double.parseDouble(X5PillStore.prefs().getString("weather_lat","")),Double.parseDouble(X5PillStore.prefs().getString("weather_lon","")),forceWeather,callback);}catch(Exception ex){waitingId=-1;stopLoading();setText(id,"—");}
            return;
        }
        if(id==X5PillStore.GRAM||id==X5PillStore.USD){
            waitingId=id;
            String selection=X5PillStore.currency(id);String target=PillStackCurrencies.resolveTargetCurrency(a,selection);
            ExchangeRates.State cachedState=ExchangeRates.getCached();
            String cached=formattedRate(id,target,cachedState);
            if(cached!=null){
                rateNeedsRetry=false;setText(id,cached);
                if(!force && cachedState.time()>0 && System.currentTimeMillis()-cachedState.time()<interval(id))return;
            }
            startLoading();
            if(force)ExchangeRates.clearCache();
            ExchangeRates.fetch(state->{if(g!=generation)return;waitingId=-1;stopLoading();if(current()!=id||a!=account.getAsInt()||!visibleForUpdates())return;
                String formatted=formattedRate(id,target,state);
                if(formatted==null)formatted=formattedRate(id,target,ExchangeRates.getCached());
                rateNeedsRetry=formatted==null;
                setText(id,rateNeedsRetry ? LocaleController.getString(R.string.Retry) : formatted);
            });return;
        }
        if(force||android.text.TextUtils.isEmpty(text.getText()))startLoading();
        Utilities.globalQueue.postRunnable(()->{
            String value=id==X5PillStore.SPEED?measureNetwork():id==X5PillStore.RAM?measureRam():null;
            AndroidUtilities.runOnUIThread(()->{if(g==generation&&current()==id&&visibleForUpdates()){stopLoading();if(value!=null){successfulMeasurements.put(id,System.currentTimeMillis());setText(id,value);}else if(id==X5PillStore.SPEED&&prevRx>=0&&android.text.TextUtils.isEmpty(text.getText())){removeCallbacks(tick);postDelayed(tick,1000);}else if(android.text.TextUtils.isEmpty(text.getText())){setText(id,LocaleController.getString(R.string.Retry));}}});
        });
    }
    private void refreshStorage(boolean force,int g){
        long now=System.currentTimeMillis();
        if(!force && lastKnownCacheSize>=0 && lastStorageUpdatedAt>0 && now-lastStorageUpdatedAt<interval(X5PillStore.STORAGE)){
            setText(X5PillStore.STORAGE,AndroidUtilities.formatFileSize(lastKnownCacheSize));
            return;
        }
        if(calculatingStorage){
            if(lastKnownCacheSize>=0)setText(X5PillStore.STORAGE,AndroidUtilities.formatFileSize(lastKnownCacheSize));
            else startLoading();
            return;
        }
        calculatingStorage=true;
        if(force)CacheControlActivity.resetCalculatedTotalSIze();
        startLoading();
        try{
            CacheControlActivity.calculateTotalSize(cacheSize->CacheControlActivity.getDeviceTotalSize((totalSize,freeSize)->AndroidUtilities.runOnUIThread(()->{
                lastKnownCacheSize=Math.max(0,cacheSize);
                lastStorageProgress=totalSize>0?Math.max(.05f,Math.min(1f,(float)(totalSize-freeSize)/totalSize)):0f;
                lastStorageUpdatedAt=System.currentTimeMillis();
                calculatingStorage=false;
                if(g!=generation||current()!=X5PillStore.STORAGE||!visibleForUpdates())return;
                stopLoading();
                setText(X5PillStore.STORAGE,AndroidUtilities.formatFileSize(lastKnownCacheSize));
            })));
        }catch(Exception error){
            calculatingStorage=false;
            if(g==generation&&current()==X5PillStore.STORAGE&&visibleForUpdates()){
                stopLoading();setText(X5PillStore.STORAGE,LocaleController.getString(R.string.Retry));
            }
        }
    }
    private void setStorageProgressIcon(float progress){
        if(icon==null)return;
        Drawable currentDrawable=icon.getDrawable();
        StorageProgressDrawable drawable=currentDrawable instanceof StorageProgressDrawable?(StorageProgressDrawable)currentDrawable:null;
        int color=isRate(current())?0xFFFFFFFF:Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        if(drawable==null){drawable=new StorageProgressDrawable(color,progress);icon.setImageDrawable(drawable);}
        else drawable.setProgress(progress,color);
    }
    private static class StorageProgressDrawable extends Drawable{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arc=new RectF();
        private float progress;
        StorageProgressDrawable(int color,float progress){paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);setProgress(progress,color);}
        void setProgress(float value,int color){progress=Math.max(.05f,Math.min(1f,value));paint.setColor(color);invalidateSelf();}
        @Override public void draw(Canvas canvas){
            float size=Math.min(getBounds().width(),getBounds().height())-AndroidUtilities.dp(2);
            float left=(getBounds().width()-size)/2f,top=(getBounds().height()-size)/2f;
            arc.set(left,top,left+size,top+size);paint.setStrokeWidth(AndroidUtilities.dp(2));paint.setAlpha(55);
            canvas.drawCircle(getBounds().width()/2f,getBounds().height()/2f,size/2f,paint);paint.setAlpha(255);
            canvas.drawArc(arc,-90,360*progress,false,paint);
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @SuppressWarnings("deprecation") @Override public int getOpacity(){return PixelFormat.TRANSPARENT;}
    }
    private String formattedRate(int id,String target,ExchangeRates.State state) {
        if(state==null)return null;
        BigDecimal rate=state.getRate(id==X5PillStore.GRAM?ExchangeRates.GRAM:ExchangeRates.USD,target);
        if(rate==null)return null;
        String value=PillStackCurrencies.formatFiatPrice(rate,target);
        return value!=null?value:rate.setScale(id==X5PillStore.GRAM?3:2,RoundingMode.HALF_UP).toPlainString()+" "+target;
    }
    private void setText(int id,String value) {
        if(current()!=id)return;
        applyPillStyle(id);
        boolean hasText=!android.text.TextUtils.isEmpty(value);
        text.setVisibility(hasText?VISIBLE:GONE);icon.setVisibility(hasText?VISIBLE:GONE);
        if(id==X5PillStore.STORAGE) setStorageProgressIcon(lastStorageProgress);
        else if(id!=X5PillStore.WEATHER) setIcon(iconFor(id));
        else if(icon.getDrawable()==null) setIcon(R.drawable.x5_extera_weather_cloudy);
        if(hasText){lastTexts.put(id,value);if(currentIcon!=0)lastIcons.put(id,currentIcon);}
        if(!android.text.TextUtils.equals(text.getText(),value)){
            if(isLaidOut()&&getParent() instanceof ViewGroup){
                TransitionManager.beginDelayedTransition((ViewGroup)getParent(),new TransitionSet().addTransition(new ChangeBounds()).setDuration(300).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT));
            }
            text.setText(value,true);
        }
    }
    private int iconFor(int id){switch(id){case X5PillStore.STORAGE:return R.drawable.msg2_data;case X5PillStore.GHOST:return R.drawable.x5_ghost;case X5PillStore.SPEED:return R.drawable.x5_pill_netspeed;case X5PillStore.RAM:return R.drawable.x5_pill_ram;case X5PillStore.USD:return R.drawable.x5_extera_pillstack_usd;case X5PillStore.GRAM:return R.drawable.x5_extera_mini_gram_14;default:return R.drawable.x5_extera_weather_cloudy;}}
    private void setIcon(int resource){
        if(current()==X5PillStore.STORAGE){setStorageProgressIcon(lastStorageProgress);return;}
        currentIcon=resource;
        Drawable d=getContext().getDrawable(resource);if(d==null)return;d=d.mutate();d.setTint(isRate(current())?0xFFFFFFFF:Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));icon.setImageDrawable(d);
    }
    private void setWeatherIcon(String emoji){int icon=weatherIcon(emoji);setIcon(icon==0?R.drawable.x5_extera_weather_cloudy:icon);}
    private int weatherIcon(String e){if(e==null)return 0;switch(e.replace("\uFE0F","")){
        case "☀":return R.drawable.x5_extera_weather_sunny;case "☁":return R.drawable.x5_extera_weather_cloudy;
        case "⚡":case "⛈":return R.drawable.x5_extera_weather_thunderstorm;case "⛅":case "🌤":return R.drawable.x5_extera_weather_partly_cloudy;
        case "❄":case "🌨":return R.drawable.x5_extera_weather_snowy;case "🌦":case "🌧":return R.drawable.x5_extera_weather_rainy;
        case "😶‍🌫":return R.drawable.x5_extera_weather_foggy;case "🌓":case "🌔":case "🌖":case "🌗":case "🌚":case "🌛":case "🌜":case "🌝":return R.drawable.x5_extera_weather_night;default:return 0;}}
    private void startLoading(){
        if(loadingDrawable==null){loadingDrawable=new LoadingDrawable(fragment.getResourceProvider());loadingDrawable.setCallback(this);loadingDrawable.setGradientScale(2f);loadingDrawable.setRadiiDp(14);}
        int c=isRate(current())?0xFFFFFFFF:Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        if(isRate(current()))loadingDrawable.setColors(Theme.multAlpha(c,.10f),Theme.multAlpha(c,.30f),Theme.multAlpha(c,.20f),Theme.multAlpha(c,.45f));
        else loadingDrawable.setColors(Theme.multAlpha(c,.05f),Theme.multAlpha(c,.15f),Theme.multAlpha(c,.10f),Theme.multAlpha(c,.25f));
        loading=true;loadingDrawable.reset();loadingDrawable.resetDisappear();loadingDrawable.setAlpha(255);removeCallbacks(loadingTimeout);postDelayed(loadingTimeout,20000);invalidate();
    }
    private void stopLoading(){removeCallbacks(loadingTimeout);loading=false;if(loadingDrawable!=null)loadingDrawable.disappear();}
    @Override protected void dispatchDraw(Canvas canvas){super.dispatchDraw(canvas);if(loadingDrawable!=null&&(loading||loadingDrawable.isDisappearing())){loadingRect.set(pillContent.getLeft(),pillContent.getTop(),pillContent.getRight(),pillContent.getBottom());if(loadingDrawable.stroke){float half=loadingDrawable.strokePaint.getStrokeWidth()/2f;loadingRect.inset(half,half);}loadingDrawable.setBounds(loadingRect);loadingDrawable.draw(canvas);invalidate();}}
    @Override protected boolean verifyDrawable(Drawable who){return who==loadingDrawable||super.verifyDrawable(who);}

    private String measureRam(){try{ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();((ActivityManager)getContext().getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);return info.totalMem<=0?null:"RAM "+((info.totalMem-info.availMem)*100/info.totalMem)+"%";}catch(Exception e){return null;}}
    private synchronized void resetMeasurements(){prevRx=-1;}
    private synchronized String measureNetwork(){long rx=TrafficStats.getTotalRxBytes(),tx=TrafficStats.getTotalTxBytes(),now=SystemClock.elapsedRealtime();if(rx<0||tx<0)return null;if(prevRx<0){prevRx=rx;prevTx=tx;prevNetworkTime=now;return null;}long dt=now-prevNetworkTime;if(dt<=0)return null;long r=Math.max(0,rx-prevRx)*1000/dt,t=Math.max(0,tx-prevTx)*1000/dt;prevRx=rx;prevTx=tx;prevNetworkTime=now;return (r>=t?"↓":"↑")+AndroidUtilities.formatFileSize(Math.max(r,t))+"/s";}
}
