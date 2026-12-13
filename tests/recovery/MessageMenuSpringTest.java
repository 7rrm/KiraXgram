package uz.unnarsx.cherrygram.chats.ui;
public final class MessageMenuSpringTest {
    static int checks;
    static void check(boolean b) { checks++; if (!b) throw new AssertionError("spring assertion "+checks); }
    static void near(float a,float b) {check(Math.abs(a-b)<0.00001f);}
    public static void main(String[] args) {
        near(MessageMenuSpring.value(0,.42f,.82f),0);
        near(MessageMenuSpring.value(-1,.42f,.82f),0);
        double omega=2*Math.PI/.32f;
        near(MessageMenuSpring.value(.16f,.32f,1),(float)(1-Math.exp(-omega*.16f)*(1+omega*.16f)));
        near(MessageMenuSpring.value(.16f,.32f,2),MessageMenuSpring.value(.16f,.32f,1));
        near(MessageMenuSpring.value(3,.42f,.82f),1);
        check(MessageMenuSpring.value(.4f,.42f,.82f)>1);
        check(MessageMenuSpring.value(.1f,.42f,.82f)<1);
        float previous=0;
        for (int step=1;step<=100;step++) {
            float value=MessageMenuSpring.value(step*.01f,.32f,1);
            check(value>=previous && value<=1);
            previous=value;
        }
        for (float damping : new float[]{.82f,1f}) {
            float response=damping<1 ? .42f : .32f;
            long duration=MessageMenuSpring.duration(response,damping);
            check(duration>0 && duration<3000);
            // Duration truncates to milliseconds, so allow its <1ms truncation margin.
            float start=(duration+1)/1000.0f;
            for (int sample=0;sample<6;sample++) check(Math.abs(1-MessageMenuSpring.value(start+sample*.02f,response,damping))<=.0021f);
        }
        check(MessageMenuSpring.duration(.42f,0)==3000);
        check(MessageMenuSpring.correctedDuration(501,true,1)==250);
        check(MessageMenuSpring.correctedDuration(501,false,1)==501);
        check(MessageMenuSpring.correctedDuration(501,true,.5f)==501);
        check(MessageMenuSpring.correctedDuration(501,true,.51f)==250);
        check(MessageMenuSpring.correctedDuration(501,true,0)==501);
        System.out.println("PASS "+checks+" main-menu spring timing assertions");
    }
}
