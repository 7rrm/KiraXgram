/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * KiraXgram APK reconstruction. GPL-3.0-or-later; see ADDITIONAL_TERMS.md.
 */
package uz.unnarsx.cherrygram.camera;

import java.util.ArrayList;
import java.util.List;

/** Dependency-free arithmetic recovered from ଔ and ߐ. Not a camera controller. */
public final class CameraZoomMath {
    private CameraZoomMath() {}

    /** APK ᶂ.₵: both operands are converted to float BEFORE div-float. */
    public static float normalizeExposure(int index, int lower, int upper) {
        return ((float) (index - lower)) / ((float) (upper - lower));
    }

    /** APK ߐ.㠗, including its deliberately asymmetric rounding tolerances. */
    public static float roundLensRatio(float value) {
        if (!Float.isFinite(value) || value <= 0f) return value;
        float threshold = .97f * value;
        float rounded = (float) Math.round(value) >= threshold ? Math.round(value) : (float) Math.ceil(value);
        if (rounded >= 1f && rounded <= 1.12f * value) return rounded;
        float doubled = value * 2f;
        float half = (((float) Math.round(doubled)) / 2f >= threshold ? Math.round(doubled) : (float) Math.ceil(doubled)) / 2f;
        return half <= 1.04f * value ? half : ((float) Math.ceil(value * 10f - .001f)) / 10f;
    }

    /** APK ଔ.㒟. Factors are supplied in descending field-of-view order. */
    public static float[] lensSwitchRatios(List<Float> factors, float minimum, boolean roundUp) {
        double bestDistance = Double.MAX_VALUE;
        int main = 0;
        for (int i=0; i<factors.size(); i++) {
            double distance = Math.abs(Math.log((factors.get(0) * minimum) / factors.get(i)));
            if (distance < bestDistance) { main=i; bestDistance=distance; }
        }
        float mainFactor = factors.get(main);
        float[] ratios = new float[factors.size()];
        for (int i=0; i<ratios.length; i++) ratios[i]=mainFactor / factors.get(i);
        ratios[0] = main > 0 ? minimum : 1f;
        for (int i=main > 0 ? 1 : 0; i<ratios.length; i++) {
            float rounded=roundLensRatio(ratios[i]);
            if (roundUp || rounded < ratios[i]) ratios[i]=rounded;
        }
        return ratios;
    }

    /** APK ߐ.ᓈ sorted insertion, de-duplicating within 1e-4. */
    public static void insertPreset(ArrayList<Float> values, float value) {
        for(int i=0; i<values.size(); i++) {
            float existing=values.get(i);
            if(Math.abs(existing-value) <= 1e-4f) return;
            if(existing>value) { values.add(i,value); return; }
        }
        values.add(value);
    }

    /** APK ߐ.ṫ: optionally include endpoints; invalid source values are omitted. */
    public static float[] filterPresets(float[] source, float minimum, float maximum, boolean endpoints) {
        ArrayList<Float> values=new ArrayList<>(source.length+2);
        if(endpoints) insertPreset(values,minimum);
        for(float value:source) {
            if(value>0 && Float.isFinite(value)) {
                if(value<minimum-1e-4f) { if(!endpoints) insertPreset(values,minimum); }
                else if(value<=maximum+1e-4f) insertPreset(values,Math.max(minimum,Math.min(maximum,value)));
            }
        }
        if(endpoints) insertPreset(values,maximum);
        return array(values);
    }

    /** APK ߐ.ⵃ. */
    public static float[] defaultPresets(float minimum,float maximum,float mainRatio) {
        float[] values=filterPresets(new float[]{minimum,mainRatio,2*mainRatio,5*mainRatio,10*mainRatio,30*mainRatio},minimum,maximum,false);
        return values.length==0 || values[values.length-1]*1.15f<maximum ? filterPresets(values,minimum,maximum,true):values;
    }

    /** APK ߐ.㥹: null, rather than an empty array, means no usable physical stops. */
    public static float[] physicalPresets(float[] source,float minimum,float maximum) {
        if(source==null || source.length==0)return null;
        ArrayList<Float> values=new ArrayList<>(source.length);
        for(float value:source)
            if(Float.isFinite(value) && value>0 && .96f*value>minimum && value<maximum) insertPreset(values,value);
        return values.isEmpty()?null:array(values);
    }
    private static float[] array(ArrayList<Float> values) {
        float[] result=new float[values.size()];
        for(int i=0;i<result.length;i++)result[i]=values.get(i);
        return result;
    }
}
