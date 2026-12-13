/* Cherrygram / KiraXgram. GPL v3 or later. See LICENSE and APK_RECOVERY.md. */
package uz.unnarsx.cherrygram.chats.ui;

/** APK scroll fade arithmetic; dimensions are converted to pixels by the view. */
final class MessageMenuScrollMath {
    private MessageMenuScrollMath() {}
    /** Original APK global-layout centering; ScrollView itself clamps its range. */
    static int initialScroll(int popupTop, int viewportHeight) {
        return Math.max(0, popupTop - viewportHeight / 2);
    }
    static float targetAlpha(float scrollY, float start, float end) {
        float progress = scrollY <= start ? 0.0f : Math.min(1.0f, (scrollY - start) / (end - start));
        return (1.0f - (float) Math.pow(1.0f - progress, 10.0d)) * 255.0f;
    }
    static float approach(float current, float target) { return current + (target - current) * 0.12f; }
    static int paintAlpha(float current, float menuProgress) {
        return (int) (current * Math.max(0.0f, Math.min(1.0f, menuProgress)));
    }
}
