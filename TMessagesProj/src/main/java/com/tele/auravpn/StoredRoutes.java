package com.tele.auravpn;

import android.content.Context;
import android.content.SharedPreferences;

/** Persists the last good transport key for a day, in private prefs. */
public final class StoredRoutes implements RouteMemory {
    public static final long DAY_MS = 86400000L;
    private static final String KEY_LAST_GOOD = "lastGood";
    private static final String KEY_LAST_GOOD_AT = "lastGoodAt";
    private static final String PREFS = "auravpn_routes";

    private final SharedPreferences prefs;

    public StoredRoutes(Context context) {
        this.prefs = context.getSharedPreferences(PREFS, 0);
    }

    @Override
    public String getLastGood() {
        long age = System.currentTimeMillis() - this.prefs.getLong(KEY_LAST_GOOD_AT, 0L);
        if (age < 0 || age >= DAY_MS + 1) {
            return null;
        }
        return this.prefs.getString(KEY_LAST_GOOD, null);
    }

    @Override
    public void saveLastGood(String key) {
        this.prefs.edit().putString(KEY_LAST_GOOD, key).putLong(KEY_LAST_GOOD_AT, System.currentTimeMillis()).apply();
    }
}
