package uz.unnarsx.cherrygram.camera;
import java.util.Arrays;
import java.util.ArrayList;
public final class CameraZoomMathTest {
 private static int count;
 private static void check(boolean b,String name){if(!b)throw new AssertionError(name);count++;}
 private static void eq(float a,float b,String name){check(Math.abs(a-b)<1e-5f,name+": "+a+" != "+b);}
 private static void arr(float[] a,float... b){check(Arrays.equals(a,b),Arrays.toString(a)+" != "+Arrays.toString(b));}
 public static void main(String[] args){
  eq(CameraZoomMath.normalizeExposure(0,-3,3),.5f,"neutral exposure must not truncate");
  eq(CameraZoomMath.normalizeExposure(-3,-3,3),0,"minimum exposure");
  eq(CameraZoomMath.normalizeExposure(3,-3,3),1,"maximum exposure");
  eq(CameraZoomMath.normalizeExposure(-1,-3,3),1f/3,"fractional exposure");
  check(Float.isNaN(CameraZoomMath.roundLensRatio(Float.NaN)),"preserve NaN");
  check(CameraZoomMath.roundLensRatio(Float.POSITIVE_INFINITY)==Float.POSITIVE_INFINITY,"preserve infinity");
  eq(CameraZoomMath.roundLensRatio(0),0,"preserve zero");
  eq(CameraZoomMath.roundLensRatio(-1),-1,"preserve negative");
  eq(CameraZoomMath.roundLensRatio(.51f),.5f,"half stop tolerance");
  eq(CameraZoomMath.roundLensRatio(.91f),1f,"integer rounding");
  eq(CameraZoomMath.roundLensRatio(1.32f),1.4f,"tenth ceiling");
  eq(CameraZoomMath.roundLensRatio(1.48f),1.5f,"half rounding");
  arr(CameraZoomMath.lensSwitchRatios(Arrays.asList(4f,2f,1f),.5f,true),.5f,1f,2f);
  arr(CameraZoomMath.lensSwitchRatios(Arrays.asList(4f,2f,1f),1f,true),1f,2f,4f);
  arr(CameraZoomMath.filterPresets(new float[]{2,1,Float.NaN,2,Float.POSITIVE_INFINITY,-1,.1f},.5f,3,false),.5f,1,2);
  arr(CameraZoomMath.filterPresets(new float[]{2,1},.5f,3,true),.5f,1,2,3);
  arr(CameraZoomMath.defaultPresets(.5f,8,1),.5f,1,2,5,8);
  check(CameraZoomMath.physicalPresets(null,.5f,8)==null,"null physical stops");
  check(CameraZoomMath.physicalPresets(new float[]{.5f,8},.5f,8)==null,"strict physical bounds");
  arr(CameraZoomMath.physicalPresets(new float[]{4,1,2,1,Float.NaN},.5f,8),1,2,4);
  ArrayList<Float> sorted=new ArrayList<>();CameraZoomMath.insertPreset(sorted,2);CameraZoomMath.insertPreset(sorted,1);CameraZoomMath.insertPreset(sorted,1.00001f);
  check(sorted.equals(Arrays.asList(1f,2f)),"sorted epsilon deduplication");
  System.out.println("PASS "+count+" camera-zoom assertions");
 }
}
