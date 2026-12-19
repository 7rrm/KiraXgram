package uz.unnarsx.cherrygram.pillstack;
public final class PillSwipeMathTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(PillSwipeMath.next(0,6,-1,true)==5);
        check(PillSwipeMath.next(5,6,1,true)==0);
        check(PillSwipeMath.next(0,6,-1,false)==-1);
        check(PillSwipeMath.next(5,6,1,false)==-1);
        check(PillSwipeMath.next(1,6,1,false)==2);
        check(PillSwipeMath.next(0,1,1,true)==-1);
        check(PillSwipeMath.next(0,0,1,true)==-1);
        check(!PillSwipeMath.shouldCommit(.25f,true,1));
        check(PillSwipeMath.shouldCommit(.26f,true,1));
        check(!PillSwipeMath.shouldCommit(1f,false,1));
        check(!PillSwipeMath.shouldCommit(1f,true,-1));
        check(PillSwipeMath.edgeProgress(0)==0);
        check(PillSwipeMath.edgeProgress(1)>0 && PillSwipeMath.edgeProgress(1)<1);
        System.out.println("PASS: swipe boundaries, wrapping, threshold, cancellation and edge damping");
    }
}
