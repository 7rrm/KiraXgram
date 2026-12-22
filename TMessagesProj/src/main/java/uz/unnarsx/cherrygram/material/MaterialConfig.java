package uz.unnarsx.cherrygram.material;
import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import uz.unnarsx.cherrygram.donates.DonatesManager;
public final class MaterialConfig {
    private MaterialConfig(){}
    public static SharedPreferences preferences(){return ApplicationLoader.applicationContext.getSharedPreferences("x5_material_player",0);}
    public static boolean fullAccess(){return DonatesManager.INSTANCE.didUserDonateForMarketplace(UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId());}
    public static boolean masterEnabled(){return fullAccess() && preferences().getBoolean("master_enabled",false);}
    public static boolean selected(boolean mini){return preferences().getBoolean(mini?"mini_enabled":"enabled",false);}
    public static void setMasterEnabled(boolean enabled){preferences().edit().putBoolean("master_enabled",enabled && fullAccess()).apply();X5GramMusicBubble.styleChanged();}
    public static boolean md3Player(){return masterEnabled() && selected(false);}
    public static boolean md3MiniPlayer(){return masterEnabled() && selected(true);}
    public static void setEnabled(boolean enabled,boolean mini){preferences().edit().putBoolean(mini?"mini_enabled":"enabled",enabled && fullAccess()).apply();X5GramMusicBubble.styleChanged();}
    // Independent choice under the existing licensed Material master switch.
    public static boolean loadingSelected(){return preferences().getBoolean("md3_loading",false);}
    public static boolean md3Loading(){return masterEnabled() && loadingSelected();}
    public static void setLoadingEnabled(boolean enabled){preferences().edit().putBoolean("md3_loading",enabled && fullAccess()).apply();}
    public static android.content.Context loadingContext(android.content.Context context){
        if(context==null) context=ApplicationLoader.applicationContext;
        return new android.view.ContextThemeWrapper(context,com.google.android.material.R.style.Theme_Material3_DayNight_NoActionBar);
    }
    public static void ensureLoaded(){}
    public static final PlayerConfigItem playerShowSeekFive=new PlayerConfigItem("playerShowSeekFive",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerMiniSeekFive=new PlayerConfigItem("playerMiniSeekFive",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem lrclibAllowed=new PlayerConfigItem("lrclibAllowed",PlayerConfigItem.configTypeBool,false);
    public static final PlayerConfigItem playerCoverStyle=new PlayerConfigItem("playerCoverStyle",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerCoverSize=new PlayerConfigItem("playerCoverSize",PlayerConfigItem.configTypeInt,100);
    public static final PlayerConfigItem playerCoverRadius=new PlayerConfigItem("playerCoverRadius",PlayerConfigItem.configTypeInt,28);
    public static final PlayerConfigItem playerDiscSpin=new PlayerConfigItem("playerDiscSpin",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerCoverSwipe=new PlayerConfigItem("playerCoverSwipe",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerTitleAlign=new PlayerConfigItem("playerTitleAlign",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerTitleSize=new PlayerConfigItem("playerTitleSize",PlayerConfigItem.configTypeInt,1);
    public static final PlayerConfigItem playerTitleAbove=new PlayerConfigItem("playerTitleAbove",PlayerConfigItem.configTypeBool,false);
    public static final PlayerConfigItem playerOrder=new PlayerConfigItem("playerOrder",PlayerConfigItem.configTypeString,"");
    public static final PlayerConfigItem playerShowActions=new PlayerConfigItem("playerShowActions",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerShowModes=new PlayerConfigItem("playerShowModes",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerShowLike=new PlayerConfigItem("playerShowLike",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerShowSource=new PlayerConfigItem("playerShowSource",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerWavy=new PlayerConfigItem("playerWavy",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerControlsSize=new PlayerConfigItem("playerControlsSize",PlayerConfigItem.configTypeInt,1);
    public static final PlayerConfigItem playerActionsStyle=new PlayerConfigItem("playerActionsStyle",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerColors=new PlayerConfigItem("playerColors",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerBackground=new PlayerConfigItem("playerBackground",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerCoverExtend=new PlayerConfigItem("playerCoverExtend",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerMiniCover=new PlayerConfigItem("playerMiniCover",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerMiniShape=new PlayerConfigItem("playerMiniShape",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerMiniProgress=new PlayerConfigItem("playerMiniProgress",PlayerConfigItem.configTypeInt,0);
    public static final PlayerConfigItem playerMiniColors=new PlayerConfigItem("playerMiniColors",PlayerConfigItem.configTypeInt,1);
    public static final PlayerConfigItem playerMiniCompact=new PlayerConfigItem("playerMiniCompact",PlayerConfigItem.configTypeBool,false);
    public static final PlayerConfigItem playerMiniArtist=new PlayerConfigItem("playerMiniArtist",PlayerConfigItem.configTypeBool,true);
    public static final PlayerConfigItem playerMiniPrevious=new PlayerConfigItem("playerMiniPrevious",PlayerConfigItem.configTypeBool,false);
    public static final PlayerConfigItem playerMiniNext=new PlayerConfigItem("playerMiniNext",PlayerConfigItem.configTypeBool,true);
    public static java.util.List<PlayerConfigItem> playerStyleItems(){return java.util.Arrays.asList(playerShowSeekFive,playerMiniSeekFive,playerCoverStyle,playerCoverSize,playerCoverRadius,playerDiscSpin,playerCoverSwipe,playerTitleAlign,playerTitleSize,playerTitleAbove,playerOrder,playerShowActions,playerShowModes,playerShowLike,playerShowSource,playerWavy,playerControlsSize,playerActionsStyle,playerColors,playerBackground,playerCoverExtend,playerMiniCover,playerMiniShape,playerMiniProgress,playerMiniColors,playerMiniCompact,playerMiniArtist,playerMiniPrevious,playerMiniNext);}
}
