package uz.unnarsx.cherrygram.profile;

import java.lang.reflect.Field;

/** Invariant tests on recovered arithmetic, not proof of APK visual parity. */
public class CGProfileGiftPhysicsTest {
    private static int checks;
    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        checks++;
    }
    private static boolean finite(CGProfileGiftPhysics body) throws Exception {
        for (Field field : CGProfileGiftPhysics.class.getFields()) {
            if (field.getType() == float.class && !Float.isFinite(field.getFloat(body))) return false;
            if (field.getType() == float[].class)
                for (float value : (float[]) field.get(body)) if (!Float.isFinite(value)) return false;
        }
        return true;
    }
    public static void main(String[] args) throws Exception {
        check(CGProfileGiftPhysics.m4858(20, 0, 10) == 10, "upper clamp");
        check(CGProfileGiftPhysics.m4858(-2, 0, 10) == 0, "lower clamp");
        CGProfileGiftPhysics a = new CGProfileGiftPhysics(123, 0, 3);
        CGProfileGiftPhysics b = new CGProfileGiftPhysics(123, 0, 3);
        check(a.f4558 == b.f4558 && a.f4551 == b.f4551, "stable gift seed");
        a.f4583 = 300; a.f4559 = 400; a.m4862(100);
        check(Math.abs(Math.hypot(a.f4583, a.f4559) - 100) < 0.001, "velocity cap");
        a.f4565 = 500; a.f4563 = -500; a.m4872(-50, 50, -20, 20);
        check(a.f4565 == 50 && a.f4563 == -20, "bounds projection");
        a.m4868(10, 15); a.m4861();
        check(a.f4581 && a.f4562 == 2, "drag enters foreground");
        a.m4866(300, 400, 100);
        check(!a.f4581 && Math.hypot(a.f4583, a.f4559) <= 100.001, "release caps speed");
        a.m4864();
        check(!a.f4573 && !a.f4581 && a.f4560 == 0, "reset");
        a.m4869(12.5f);
        check(a.f4570.length == 16 && a.f4555.length == 16 && finite(a), "16-point finite bubble");
        a.f4562 = b.f4562 = 0;
        a.f4565 = b.f4565 = 0; a.f4563 = b.f4563 = 0;
        a.m4867(b, 20, 20, 1800);
        check(a.f4565 < b.f4565 && finite(a) && finite(b), "coincident collision separates safely");
        boolean stable = true;
        for (int seed=0; seed<32; seed++) {
            CGProfileGiftPhysics p = new CGProfileGiftPhysics(seed, seed % 12, 12);
            for (int frame=0; frame<600; frame++) {
                float t=frame/60f;
                p.m4875(1f/60, false); p.m4863(t, t*.2f, 100, 56);
                p.m4870(1f/60, 25, false); p.m4861(); p.m4862(1800);
                p.m4872(-150,150,-100,100); p.m4869(t);
                if (!finite(p)) stable=false;
            }
        }
        check(stable, "32 seeds remain finite over 600 frames");
        System.out.println("PASS " + checks + " gift-physics assertions");
    }
}
