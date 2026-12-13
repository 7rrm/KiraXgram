/* Cherrygram 2022-2026, github.com/arsLan4k1390 and contributors.
 * Recovered from APK class ଔ$ጚ for KiraXgram. GPL-3.0-or-later.
 * See ADDITIONAL_TERMS.md and docs/recovery/controller-dependencies.md.
 */
package uz.unnarsx.cherrygram.camera;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;

/** Real camera lifecycle; not an Activity lifecycle or a fake always-resumed owner. */
public class CameraXLifecycle implements LifecycleOwner {
    private final LifecycleRegistry registry = new LifecycleRegistry(this);

    public CameraXLifecycle() {
        registry.setCurrentState(Lifecycle.State.CREATED);
    }

    public void stop() {
        if (isDestroyed()) return;
        try {
            registry.setCurrentState(Lifecycle.State.CREATED);
        } catch (IllegalStateException ignored) {
            // Matches the APK's protection against asynchronous teardown transitions.
        }
    }

    /** Paused cameras retain their bound use cases but are not RESUMED. */
    public void pause() {
        if (isDestroyed()) return;
        try {
            registry.setCurrentState(Lifecycle.State.STARTED);
        } catch (IllegalStateException ignored) {
        }
    }

    public void start() {
        try {
            registry.setCurrentState(Lifecycle.State.RESUMED);
        } catch (IllegalStateException ignored) {
        }
    }

    public void destroy() {
        try {
            registry.setCurrentState(Lifecycle.State.DESTROYED);
        } catch (IllegalStateException ignored) {
        }
    }

    public boolean isDestroyed() {
        return registry.getCurrentState() == Lifecycle.State.DESTROYED;
    }

    @NonNull
    @Override
    public Lifecycle getLifecycle() {
        return registry;
    }
}
