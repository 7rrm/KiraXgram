"""Repair ONLY two malformed decompiler methods; NOT app-ready integration.
Usage: script old-classes6-MessageMenuHelper.decompiled.java OUTPUT
Keeps obfuscated names and requires the remaining class/symbol integration.
Never copy its output into app merely to satisfy required-source presence.
"""
from pathlib import Path
import sys,re
s=Path(sys.argv[1]).read_text();s=re.sub(r'/\*.*?\*/\s*','',s,flags=re.S)
def replace_body(name,body):
 global s
 m=re.search(r'public final [^\n]+\b'+name+r'\([^\n]*\)\s*\{',s);assert m,name
 a=m.end();depth=1;b=a
 while depth:
  if s[b]=='{':depth+=1
  elif s[b]=='}':depth-=1
  b+=1
 s=s[:a]+'\n'+body+'\n    '+s[b-1:]
# Correct type lattice joins: Dalvik 0/1 registers are FLOAT constants here,
# never object/boolean locals. Numeric zero must not become a null video renderer.
a=s.index('    public final void m485(');b=s.index('    public void m486(',a);t=s[a:b]
t=t.replace('?? r17;', 'final float r17 = 0f;').replace('?? r18;', 'final float r18 = 1f;').replace('?? r8;', 'float r8;').replace('?? r3;', 'ay5 r3;').replace('?? r7;', 'float r7;')
t=t.replace('r3 != 0','r3 != null').replace('r18 == true ? 1.0f : 0.0f','r18').replace('r10 == true ? 1.0f : 0.0f','r10')
t=t.replace('?? r9 =','bw5 r9 =').replace('?? r10 =','float r10 =').replace('?? r11 =','View r11 =')
t=t.replace('        } else {\n            r17 = 0;\n            r18 = 1065353216;\n        }','        }')
s=s[:a]+t+s[b:]
replace_body('m492','''        int[] parent = new int[2];
        ((View) view2.getParent()).getLocationOnScreen(parent);
        float left = parent[0] + view2.getLeft();
        float top = parent[1] + view2.getTop();
        Arrays.fill(this.f803, 0f);
        this.f738 = false;
        if (view2 instanceof sv5) {
            int[] location = new int[2];
            ((sv5)view2).㐹(location);
            this.f785 = 1f;
            view2.setPivotX(view2.getWidth()/2f);
            view2.setPivotY(view2.getHeight()/2f);
            return new float[]{location[0]-left,location[1]-top};
        }
        float dx=this.f770[0]-left, dy=this.f770[1]-top;
        float pivotX=view2.getWidth()/2f, pivotY=view2.getHeight()/2f;
        float scale=1f, cropLeft=0f, cropTop=0f;
        float cropRight=view2.getWidth(), cropBottom=view2.getHeight();
        if(view instanceof 㓾 && view2 instanceof 㓾) {
            㓾 source=(㓾)view, target=(㓾)view2;
            ImageReceiver from=source.getPhotoImage(), to=target.getPhotoImage();
            boolean hasImages=from!=null && to!=null && from.Ș()>0f && to.Ș()>0f;
            boolean documentGroup=m425(source);
            if(documentGroup && target.getCurrentPosition()!=null) {
                dx=this.f770[0]+source.getBackgroundDrawableLeft()-left-target.getBackgroundDrawableLeft();
                dy=this.f770[1]+source.getPaddingTop()+source.getBackgroundDrawableTop()-top-target.getPaddingTop()-target.getBackgroundDrawableTop();
            } else if(source.getCurrentMessagesGroup()==null || documentGroup || !hasImages) {
                if(source==this.f769 && this.f755) {
                    scale=source.getScaleX();
                    pivotX=(target.getBackgroundDrawableLeft()+target.getBackgroundDrawableRight())/2f;
                    pivotY=target.getPaddingTop()+target.getBackgroundDrawableBottom();
                    float sourceBottom=source.getPaddingTop()+source.getBackgroundDrawableBottom();
                    dx=this.f770[0]+(source.getBackgroundDrawableLeft()+source.getBackgroundDrawableRight())/2f-left-pivotX;
                    dy=this.f770[1]+source.getPivotY()+(sourceBottom-source.getPivotY())*scale-top-pivotY;
                } else {
                    pivotY=target.getBackgroundDrawableBottom();
                    dy=this.f770[1]+source.getBackgroundDrawableBottom()-top-target.getBackgroundDrawableBottom();
                }
            } else {
                float sourceW=from.Ș(), sourceH=from.ⱗ(), targetW=to.Ș(), targetH=to.ⱗ();
                float imageW=to.ր(), imageH=to.መ();
                if(imageW<=0f || imageH<=0f) {imageW=from.ր();imageH=from.መ();}
                if(imageW>0f && imageH>0f && targetH>0f && sourceH>0f)
                    scale=Math.max(sourceW/imageW,sourceH/imageH)/Math.max(targetW/imageW,targetH/imageH);
                else if(targetH>0f && sourceH>0f) scale=Math.max(sourceW/targetW,sourceH/targetH);
                else scale=sourceW/targetW;
                scale=Math.max(.05f,Math.min(4f,scale));
                pivotX=to.ᣆ();pivotY=to.㜬();
                float halfW=sourceW/scale/2f,halfH=sourceH/scale/2f;
                cropLeft=Math.max(pivotX-halfW,to.ṫ());cropTop=Math.max(pivotY-halfH,to.ⵃ());
                cropRight=Math.min(pivotX+halfW,to.ᕥ());cropBottom=Math.min(pivotY+halfH,to.ၶ());
                this.f738=true;
                int[] radii=from.ᜤ();
                if(radii!=null) for(int i=0;i<4 && i<radii.length;i++) this.f803[i]=radii[i]/scale;
                dx=this.f770[0]+from.ᣆ()-left-to.ᣆ();
                dy=this.f770[1]+from.㜬()-top-to.㜬();
            }
        }
        this.f729=Math.max(0f,cropLeft);this.f758=Math.max(0f,cropTop);
        this.f749=Math.min(view2.getWidth(),cropRight);this.f760=Math.min(view2.getHeight(),cropBottom);
        this.f738=this.f738 || this.f729>0f || this.f758>0f || this.f749<view2.getWidth() || this.f760<view2.getHeight();
        view2.setPivotX(pivotX);view2.setPivotY(pivotY);this.f785=scale;
        return new float[]{dx,dy};''')
assert '??' not in s
import javalang
javalang.parse.parse(s)
Path(sys.argv[2]).write_text(s)
