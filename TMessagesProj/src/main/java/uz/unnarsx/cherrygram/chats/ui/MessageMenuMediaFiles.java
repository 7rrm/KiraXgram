/* Cherrygram / KiraXgram. GPL v3 or later. See LICENSE and APK_RECOVERY.md. */
package uz.unnarsx.cherrygram.chats.ui;

import java.io.File;
import java.util.function.Supplier;

/** Preserve the two different file lookup paths in the APK menu media callback. */
final class MessageMenuMediaFiles {
    private MessageMenuMediaFiles() {}
    static File existing(String attachPath, Supplier<File> fallback) {
        if (attachPath != null && !attachPath.isEmpty()) {
            File file = new File(attachPath);
            if (file.exists()) return file;
        }
        File file = fallback.get();
        return file != null && file.exists() ? file : null;
    }
    static File forExternalVideo(String attachPath, Supplier<File> fallback) {
        if (attachPath != null && !attachPath.isEmpty()) {
            File file = new File(attachPath);
            if (file.exists()) return file;
        }
        // Unlike theme/import lookup, the original passes the fallback through;
        // URI construction / launch failure is reported by the caller's catch.
        return fallback.get();
    }
}
