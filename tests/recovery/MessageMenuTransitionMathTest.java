package uz.unnarsx.cherrygram.chats.ui;

public final class MessageMenuTransitionMathTest {
    static int checks;
    static void check(boolean b) { checks++; if (!b) throw new AssertionError("transition assertion "+checks); }
    static void equal(float actual,float expected) { check(Math.abs(actual-expected)<0.001f); }
    static MessageMenuTransitionMath.Cell cell() {
        MessageMenuTransitionMath.Cell c=new MessageMenuTransitionMath.Cell();
        c.width=300;c.height=200;c.backgroundLeft=10;c.backgroundRight=290;
        c.backgroundTop=5;c.backgroundBottom=190;c.paddingTop=4;
        return c;
    }
    static MessageMenuTransitionMath.Image image(float x,float y,float w,float h) {
        MessageMenuTransitionMath.Image i=new MessageMenuTransitionMath.Image();
        i.x=x;i.y=y;i.width=w;i.height=h;return i;
    }
    public static void main(String[] args) {
        MessageMenuTransitionMath.Cell source=cell(),target=cell();
        MessageMenuTransitionMath.Result r=MessageMenuTransitionMath.compute(source,target,100,200,50,70,false);
        equal(r.dx,50);equal(r.dy,130);equal(r.scale,1);equal(r.pivotX,150);equal(r.pivotY,190);
        check(!r.clip);equal(r.right,300);equal(r.bottom,200);equal(r.radii[0],0);
        source.documentGroup=true;source.grouped=true;target.positioned=true;
        source.backgroundLeft=30;source.backgroundTop=8;source.paddingTop=9;
        r=MessageMenuTransitionMath.compute(source,target,100,200,50,70,true);
        equal(r.dx,70);equal(r.dy,138);equal(r.scale,1);equal(r.pivotY,100);check(!r.clip);
        source=cell();target=cell();source.scale=.9f;source.pivotY=100;
        r=MessageMenuTransitionMath.compute(source,target,100,200,50,70,true);
        equal(r.scale,.9f);equal(r.pivotY,194);equal(r.dy,120.60001f);equal(r.dx,50);
        source=cell();target=cell();source.grouped=true;
        // Grouped media lacking an image still follows the bubble/bottom path.
        r=MessageMenuTransitionMath.compute(source,target,100,200,50,70,false);
        equal(r.scale,1);equal(r.pivotY,190);check(!r.clip);
        source.image=image(10,20,100,50);target.image=image(20,30,200,100);
        source.image.bitmapWidth=400;source.image.bitmapHeight=200;
        source.image.radii=new int[]{10,20};
        r=MessageMenuTransitionMath.compute(source,target,100,200,50,70,false);
        equal(r.scale,.5f);equal(r.pivotX,120);equal(r.pivotY,80);
        equal(r.left,20);equal(r.top,30);equal(r.right,220);equal(r.bottom,130);
        equal(r.dx,-10);equal(r.dy,95);equal(r.radii[0],20);equal(r.radii[1],40);
        equal(r.radii[2],0);check(r.clip);
        // Prefer target bitmap dimensions; aspect-fill scale ratio, not width ratio.
        target.image.bitmapWidth=100;target.image.bitmapHeight=100;
        source.image.height=200;
        r=MessageMenuTransitionMath.compute(source,target,0,0,0,0,false);
        equal(r.scale,1);equal(r.left,70);equal(r.right,170);equal(r.top,30);equal(r.bottom,130);
        // No bitmap: use max image-axis ratio when both heights are usable.
        target.image.bitmapWidth=0;target.image.bitmapHeight=0;
        source.image.bitmapWidth=0;source.image.bitmapHeight=0;
        r=MessageMenuTransitionMath.compute(source,target,0,0,0,0,false);
        equal(r.scale,2);
        // Height unavailable: width-ratio fallback and both scale clamps.
        source.image.height=0;target.image.height=0;
        source.image.width=1;target.image.width=100;
        r=MessageMenuTransitionMath.compute(source,target,0,0,0,0,false);
        equal(r.scale,.05f);
        source.image.width=10000;
        r=MessageMenuTransitionMath.compute(source,target,0,0,0,0,false);
        equal(r.scale,4);
        // Empty receiver width must not enter the divide/crop branch.
        target.image.width=0;
        r=MessageMenuTransitionMath.compute(source,target,0,0,0,0,false);
        equal(r.scale,1);check(!r.clip);
        // Snapshot objects are inputs only; geometry must not mutate source radius data.
        check(source.image.radii[0]==10 && source.image.radii[1]==20);
        source=cell();target=cell();source.grouped=true;
        source.image=image(5,10,100,80);target.image=image(25,30,200,160);
        MessageMenuTransitionMath.Result base=MessageMenuTransitionMath.compute(source,target,10,20,30,40,false);
        for (int shift=-5;shift<=5;shift++) {
            r=MessageMenuTransitionMath.compute(source,target,10+shift,20+shift,30+shift,40+shift,false);
            equal(r.dx,base.dx);equal(r.dy,base.dy);equal(r.scale,base.scale);
            equal(r.left,base.left);equal(r.top,base.top);
        }
        equal(MessageMenuTransitionMath.clamp(-1),0);equal(MessageMenuTransitionMath.clamp(2),1);
        equal(MessageMenuTransitionMath.smooth(0),0);equal(MessageMenuTransitionMath.smooth(1),1);
        equal(MessageMenuTransitionMath.smooth(.5f),.5f);equal(MessageMenuTransitionMath.smooth(.25f),.15625f);
        equal(MessageMenuTransitionMath.lerp(10,20,.5f),15);
        System.out.println("PASS "+checks+" main-menu transition-geometry assertions");
    }
}
