"""Restore classes6-only C0375 raw slider. Usage: script RAW OUTPUT.
Requires javalang; see docs/recovery/camera-slider.md for exact symbol evidence.
"""
from pathlib import Path
import re,json,javalang,sys
s=Path(sys.argv[1]).read_text()
s=re.sub(r'/\*.*?\*/\s*','',s,flags=re.S)
s=s.replace('package defpackage;', '''package uz.unnarsx.cherrygram.camera;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import uz.unnarsx.cherrygram.helpers.ui.FontHelper;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
''')
s=s.replace('import org.telegram.messenger.㔃;','').replace('import org.telegram.ui.ActionBar.ѥ;','')
m={'ǝ':'key_chat_messagePanelText','ặ':'key_chat_messagePanelBackground','ছ':'key_chat_recordedVoiceBackground','㙜':'key_dialogTextGray','㖕':'key_chats_actionIcon'}
for key in ['ǝ','ặ','ছ','㙜','㖕']:s=s.replace('ѥ.'+key,'Theme.'+m[key])
repl={'ѥ.ᒌ':'Theme.ResourcesProvider','ѥ.ᗧ':'Theme.getColor','㔃.ᙯ':'AndroidUtilities.dp',
'C0375':'CherryZoomSliderView','InterfaceC0384':'ZoomController','InterfaceC0381':'OnPresetSelectedListener','m3594':'onPresetSelected',
'mo3599':'getLensRatios','mo3600':'setSelectedPreset','mo3601':'isLensSwitching','mo3602':'setOnZoomStateChanged','mo3603':'isFrontface','mo3604':'getZoomPresets',
'C0791.f4503.m4792()':'CherrygramCameraConfig.INSTANCE.getFixZoomSlider()',
'㟩.㝫':'ContextCompat.getDrawable','ሓ.㜬':'ColorUtils.setAlphaComponent','㗡':'CubicBezierInterpolator',
'wb1.㝫':'FontHelper.createTypeface2',
'ॿ':'BlurredBackgroundDrawableViewFactory','ቄ':'BlurredBackgroundColorProvider','ژ':'BlurredBackgroundDrawable',
'.ᵄ(this,':'.create(this,','.ខ(':'.setRadius(',
'd71':'FloatPropertyCompat<CherryZoomSliderView>','bnd':'SpringAnimation','cnd':'SpringForce',
'.ࢽ(':'.setSpring(','.ⷊ(f)':'.setDampingRatio(f)','.㝫(f2)':'.setStiffness(f2)',
'.လ(f3)':'.setMinimumVisibleChange(f3)','.ᨧ(':'.animateToFinalPosition(','.ⷊ()':'.cancel()',
'm3593':'getValue','m3590':'setValue','m3598':'getValue','m3595':'setValue',
'm3512':'bindCamera','m3557':'unbindCamera','m3559':'prepareForCameraChange','m3562':'scaleZoom','m3566':'setLiquidGlassBackground','m3579':'setZoom','m3584':'collapse','m3539':'hideImmediately',
}
for a,b in repl.items():
 if a in ['d71','bnd','cnd']:s=re.sub(r'\b'+a+r'\b',b,s)
 else:s=s.replace(a,b)
s=s.replace('C0738.f4306.m4582()', 'uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig.INSTANCE.getDisableVibration()')
original=javalang.parse.parse(Path(sys.argv[1]).read_text()).types[0]
fields={v.name for f in original.fields for v in f.declarators}
s=re.sub(r'this\.(f\d+)\.(?=m\d+\()',lambda m:m.group(0) if m.group(1) in fields else 'CherryZoomSliderView.this.',s)
# Properties are instantiated by static fields.
s=s.replace('public class C0377','public static class C0377').replace('public class C0382','public static class C0382')
# Resolve resources against actual APK table before integration.
s=s.replace('nqa.τ','R.drawable.zoom_minus').replace('nqa.ข','R.drawable.zoom_plus')
Path(sys.argv[2]).write_text(s)
javalang.parse.parse(s)
