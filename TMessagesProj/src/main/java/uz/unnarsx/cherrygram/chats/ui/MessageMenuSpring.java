/* Cherrygram / KiraXgram. GPL v3 or later. See LICENSE and APK_RECOVERY.md. */
package uz.unnarsx.cherrygram.chats.ui;

/** APK Lᅴ spring timing used by main MessageMenuHelper's open/close animations. */
final class MessageMenuSpring {
    private MessageMenuSpring() {}
    static float value(float time, float response, float damping) {
        if (time <= 0.0f) return 0.0f;
        double frequency = 2.0d * Math.PI / response;
        if (damping >= 1.0f) {
            return (float) (1.0d - Math.exp(-frequency * time) * (1.0d + frequency * time));
        }
        double dampedFrequency = frequency * Math.sqrt(1.0f - damping * damping);
        return (float) (1.0d - Math.exp(-damping * frequency * time)
                * (Math.cos(dampedFrequency * time)
                + damping * frequency / dampedFrequency * Math.sin(dampedFrequency * time)));
    }
    static long duration(float response, float damping) {
        final float step = 0.02f;
        float time = step;
        while (time < 3.0f) {
            int sample = 0;
            while (sample < 6) {
                if (Math.abs(1.0f - value(time + sample * step, response, damping)) > 0.002f) {
                    time += 0.005f;
                    break;
                }
                sample++;
            }
            if (sample == 6) return (long) (time * 1000.0f);
        }
        return 3000L;
    }
    static long correctedDuration(long duration, boolean fixAnimation, float animatorDurationScale) {
        return fixAnimation && animatorDurationScale > 0.5f ? duration / 2L : duration;
    }
}
