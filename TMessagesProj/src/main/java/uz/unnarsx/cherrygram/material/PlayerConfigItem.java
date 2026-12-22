package uz.unnarsx.cherrygram.material;
public final class PlayerConfigItem {
    public static final int configTypeBool=0, configTypeInt=1, configTypeString=2;
    public final String key;
    public final int type;
    public final Object defaultValue;
    public PlayerConfigItem(String key,int type,Object value) {this.key=key;this.type=type;this.defaultValue=value;}
    public boolean Bool(){return MaterialConfig.preferences().getBoolean(key,(Boolean)defaultValue);}
    public int Int(){return MaterialConfig.preferences().getInt(key,(Integer)defaultValue);}
    public String String(){return MaterialConfig.preferences().getString(key,(String)defaultValue);}
    public void setConfigBool(boolean value){MaterialConfig.preferences().edit().putBoolean(key,value).apply();}
    public void setConfigInt(int value){MaterialConfig.preferences().edit().putInt(key,value).apply();}
    public void setConfigString(String value){MaterialConfig.preferences().edit().putString(key,value).apply();}
}
