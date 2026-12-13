package uz.unnarsx.cherrygram.chats.ui;
public final class MessageMenuScrollMathTest {
    private static int checks;
    private static void check(boolean value) {
        checks++;
        if (!value) throw new AssertionError("scroll fade assertion " + checks);
    }
    private static boolean near(float a,float b) {return Math.abs(a-b)<0.0001f;}
    public static void main(String[] args) {
        check(MessageMenuScrollMath.targetAlpha(-10,125,200)==0);
        check(MessageMenuScrollMath.targetAlpha(0,125,200)==0);
        check(MessageMenuScrollMath.targetAlpha(125,125,200)==0);
        check(MessageMenuScrollMath.targetAlpha(200,125,200)==255);
        check(MessageMenuScrollMath.targetAlpha(1000,125,200)==255);
        check(near(MessageMenuScrollMath.targetAlpha(162.5f,125,200),255f*(1f-1f/1024f)));
        check(near(MessageMenuScrollMath.targetAlpha(325,250,400),MessageMenuScrollMath.targetAlpha(162.5f,125,200)));
        float previous=0;
        for (int y=126;y<200;y++) {
            float current=MessageMenuScrollMath.targetAlpha(y,125,200);
            check(current>=previous && current<=255);
            previous=current;
        }
        check(near(MessageMenuScrollMath.approach(0,255),30.6f));
        check(near(MessageMenuScrollMath.approach(255,0),224.4f));
        check(MessageMenuScrollMath.approach(42,42)==42);
        check(MessageMenuScrollMath.paintAlpha(200,-1)==0);
        check(MessageMenuScrollMath.paintAlpha(200,0)==0);
        check(MessageMenuScrollMath.paintAlpha(200,.5f)==100);
        check(MessageMenuScrollMath.paintAlpha(200,1)==200);
        check(MessageMenuScrollMath.paintAlpha(200,2)==200);
        check(MessageMenuScrollMath.paintAlpha(1.9f,1)==1);
        // Direct operands/results from the original APK global-layout formula.
        check(MessageMenuScrollMath.initialScroll(950, 1000) == 450);
        check(MessageMenuScrollMath.initialScroll(200, 1000) == 0);
        check(MessageMenuScrollMath.initialScroll(1200, 1000) == 700);
        check(MessageMenuScrollMath.initialScroll(200, 1000) == 0);
        check(MessageMenuScrollMath.initialScroll(300, 0) == 300);
        check(MessageMenuScrollMath.initialScroll(-20, 1000) == 0);
        check(MessageMenuScrollMath.initialScroll(501, 1001) == 1);
        System.out.println("PASS "+checks+" menu scroll-fade assertions");
    }
}
