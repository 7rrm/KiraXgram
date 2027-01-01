/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2026
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 *
 * Ported to X5Gram: only the attachments-folder initialization is kept;
 * the signature/package anti-modification checks of the original are omitted.
 */

package com.radolyn.ayugram;

import android.content.Context;
import android.media.MediaScannerConnection;

import com.radolyn.ayugram.utils.AyuLog;
import com.radolyn.ayugram.utils.AyuUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;

import java.io.File;

public class AyuInfra {
    private static final String PREF_LAST_NOMEDIA_SCANNED_PATH = "last_nomedia_scanned_path";

    public static void initializeAttachmentsFolder() {
        var saveDir = AyuConfig.getSavePathJava();
        var nomedia = new File(saveDir, ".nomedia");

        try {
            saveDir.mkdirs();
            if (!saveDir.isDirectory()) {
                return;
            }
            var created = false;
            if (!nomedia.exists()) {
                AndroidUtilities.createEmptyFile(nomedia);
                if (!nomedia.exists()) {
                    var tmpNomedia = new File(saveDir, "nomedia_tmp" + AyuUtils.generateRandomString(3));
                    AndroidUtilities.createEmptyFile(tmpNomedia);
                    if (tmpNomedia.exists()) {
                        if (!tmpNomedia.renameTo(nomedia)) {
                            if (!tmpNomedia.delete()) {
                                tmpNomedia.deleteOnExit();
                            }
                        }
                    }
                }
                created = nomedia.exists();
            }
            if (nomedia.exists() && ApplicationLoader.applicationContext != null) {
                var savePath = saveDir.getAbsolutePath();
                var prefs = ApplicationLoader.applicationContext.getSharedPreferences("ayuconfig", Context.MODE_PRIVATE);
                if (created || !savePath.equals(prefs.getString(PREF_LAST_NOMEDIA_SCANNED_PATH, null))) {
                    prefs.edit().putString(PREF_LAST_NOMEDIA_SCANNED_PATH, savePath).apply();
                    MediaScannerConnection.scanFile(
                            ApplicationLoader.applicationContext,
                            new String[]{nomedia.getAbsolutePath(), savePath},
                            null,
                            null
                    );
                }
            }
        } catch (Throwable e) {
            AyuLog.e(e);
        }
    }
}
