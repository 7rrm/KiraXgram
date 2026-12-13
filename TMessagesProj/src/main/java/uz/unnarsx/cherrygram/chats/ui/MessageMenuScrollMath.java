/* Cherrygram / KiraXgram. GPL v3 or later. See LICENSE and APK_RECOVERY.md. */
package uz.unnarsx.cherrygram.chats.ui;

/** APK scroll fade arithmetic; dimensions are converted to pixels by the view. */
final class MessageMenuScrollMath {
    private MessageMenuScrollMath() {}
    /** Keep a short action panel wholly visible, even below a short text preview.
     * Tall menus align to their top and remain scrollable. Clamp to real content.
     */
    static int initialScroll(int popupTop, int popupHeight, int viewportHeight,
            int contentHeight, int padding) {
        if (viewportHeight <= 0) return 0;
        int available = Math.max(0, viewportHeight - 2 * padding);
        int desired = popupHeight <= available
                ? popupTop - (viewportHeight - popupHeight) / 2
                : popupTop - padding;
        return Math.max(0, Math.min(desired, Math.max(0, contentHeight - viewportHeight)));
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
