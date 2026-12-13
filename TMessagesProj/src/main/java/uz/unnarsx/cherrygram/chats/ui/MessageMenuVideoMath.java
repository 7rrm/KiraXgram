/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram adaptation from the 11.7.0 APK. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

/** Arithmetic isolated from ay5 for JVM regression checks. */
final class MessageMenuVideoMath {
    private MessageMenuVideoMath() {}

    static float textureScale(int videoSize, int roundInset) {
        // DEX converts numerator AND denominator to float before div-float.
        // JADX incorrectly emitted integer division in the recovered expression.
        return ((roundInset << 1) + videoSize) / (float) videoSize;
    }

    static float clampProgress(float progress) {
        return Math.max(0f, Math.min(1f, progress));
    }
}
