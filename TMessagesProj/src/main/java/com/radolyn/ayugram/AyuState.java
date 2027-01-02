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
 */

package com.radolyn.ayugram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;

public class AyuState {
    private static volatile SharedPreferences preferences;
    private static volatile SharedPreferences.Editor editor;

    private static void ensureLoaded() {
        if (preferences == null) {
            synchronized (AyuState.class) {
                if (preferences == null) {
                    preferences = ApplicationLoader.applicationContext.getSharedPreferences("ayustate", Context.MODE_PRIVATE);
                    editor = preferences.edit();
                }
            }
        }
    }

    public static void setMessageBurned(int currentAccount, long dialogId, int messageId) {
        if (!AyuConfig.getSaveDeletedMessages()) {
            return;
        }

        var userId = UserConfig.getInstance(currentAccount).getClientUserId();
        ensureLoaded();
        editor.putBoolean("messageBurned_" + userId + "_" + dialogId + "_" + messageId, true);
        editor.apply();
    }

    public static boolean isMessageBurned(int currentAccount, long dialogId, int messageId) {
        if (!AyuConfig.getSaveDeletedMessages()) {
            return false;
        }

        var userId = UserConfig.getInstance(currentAccount).getClientUserId();
        ensureLoaded();
        return preferences.getBoolean("messageBurned_" + userId + "_" + dialogId + "_" + messageId, false);
    }
}
