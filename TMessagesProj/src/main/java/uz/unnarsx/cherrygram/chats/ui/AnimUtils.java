/* GPL v3 or later. See LICENSE. X5: thin public adapter over MessageMenuSpring for the menu previews. */
package uz.unnarsx.cherrygram.chats.ui;

import android.provider.Settings;

import org.telegram.messenger.ApplicationLoader;

import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

public final class AnimUtils {
    private AnimUtils() {}

    public static float spring(float time, float response, float damping) {
        return MessageMenuSpring.value(time, response, damping);
    }

    public static long springDuration(float response, float damping) {
        return MessageMenuSpring.duration(response, damping);
    }

    /** Same correction as MessageMenuHelper applies to the real menu. */
    public static long getAnimDuration(long duration) {
        float scale = Settings.Global.getFloat(ApplicationLoader.applicationContext.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1);
        return MessageMenuSpring.correctedDuration(duration,
                CherrygramMessagesConfig.INSTANCE.getFixMsgMenuAnimation(), scale);
    }
}
