/*
 * Cherrygram for Android — original work by github.com/arsLan4k1390 and contributors.
 * KiraXgram adaptation from APK nw5$ᾀ todo callback. See LICENSE and APK_RECOVERY.md.
 */
package uz.unnarsx.cherrygram.chats.ui;

import java.util.function.BooleanSupplier;

/** Preserves the original ordered, short-circuit permission/Premium checks. */
final class MessageMenuTodoPolicy {
    enum Decision { FORWARDED, NOT_ALLOWED, PREMIUM_REQUIRED, ALLOWED }
    private MessageMenuTodoPolicy() {}

    static Decision evaluate(boolean forwarded, BooleanSupplier canComplete, BooleanSupplier premium) {
        if (forwarded) return Decision.FORWARDED;
        if (!canComplete.getAsBoolean()) return Decision.NOT_ALLOWED;
        if (!premium.getAsBoolean()) return Decision.PREMIUM_REQUIRED;
        return Decision.ALLOWED;
    }
}
