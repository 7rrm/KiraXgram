package uz.unnarsx.cherrygram.chats.ui;

public final class MessageMenuVideoMathTest {
    private static int assertions;
    private static void check(float actual, float expected) {
        assertions++;
        if (Float.isNaN(actual) || Math.abs(actual - expected) > 0.00001f) {
            throw new AssertionError("expected " + expected + ", got " + actual);
        }
    }
    public static void main(String[] args) {
        check(MessageMenuVideoMath.textureScale(100, 2), 1.04f);
        check(MessageMenuVideoMath.textureScale(200, 2), 1.02f);
        check(MessageMenuVideoMath.textureScale(320, 3), 1.01875f);
        check(MessageMenuVideoMath.textureScale(1, 1), 3f);
        check(MessageMenuVideoMath.textureScale(100, 0), 1f);
        check(MessageMenuVideoMath.clampProgress(-1f), 0f);
        check(MessageMenuVideoMath.clampProgress(0f), 0f);
        check(MessageMenuVideoMath.clampProgress(0.25f), 0.25f);
        check(MessageMenuVideoMath.clampProgress(1f), 1f);
        check(MessageMenuVideoMath.clampProgress(2f), 1f);
        check(MessageMenuVideoMath.clampProgress(Float.NEGATIVE_INFINITY), 0f);
        check(MessageMenuVideoMath.clampProgress(Float.POSITIVE_INFINITY), 1f);
        assertions++;
        if (!Float.isNaN(MessageMenuVideoMath.clampProgress(Float.NaN))) {
            throw new AssertionError("APK clamp preserves NaN");
        }
        System.out.println("PASS " + assertions + " menu-video arithmetic assertions");
    }
}
