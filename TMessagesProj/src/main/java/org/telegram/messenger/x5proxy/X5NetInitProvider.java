package org.telegram.messenger.x5proxy;

import android.app.ActivityManager;
import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.database.Cursor;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.X5AutoProxyController;

/**
 * Starts AutoProxy at app start without editing {@code ApplicationLoader} (whose init order is
 * delicate and merge-sensitive). A ContentProvider is created before any activity, in the process
 * that starts the app, so we simply ignore every process but the main one — notably {@code :x5vpn},
 * where the chat connection layer does not exist and must not be touched.
 */
public final class X5NetInitProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        try {
            Context c = getContext();
            if (c == null || !isMainProcess(c)) return true;
            // Android installs content providers *before* Application.onCreate(), and this fork
            // assigns ApplicationLoader.applicationContext inside onCreate() (ApplicationLoader.java:327).
            // Touching preferences here would read a null context and AutoProxy would never start,
            // silently. So wait for the application to be up instead.
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (ApplicationLoader.applicationContext == null) {
                        retry();
                        return;
                    }
                    try {
                        X5AutoProxyController.init();
                    } catch (Throwable ignored) {
                        // a failed optional feature must never abort app start
                    }
                }

                private void retry() {
                    new Handler(Looper.getMainLooper()).postDelayed(this, 2000);
                }
            }, 1500);
        } catch (Throwable ignored) {
            // a failed optional feature must never abort app start
        }
        return true;
    }

    private static boolean isMainProcess(Context c) {
        String pkg = c.getPackageName();
        String name = currentProcessName(c);
        return TextUtils.isEmpty(name) || pkg.equals(name);
    }

    private static String currentProcessName(Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                return Application.getProcessName();
            }
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                for (ActivityManager.RunningAppProcessInfo i : am.getRunningAppProcesses()) {
                    if (i.pid == android.os.Process.myPid()) return i.processName;
                }
            }
        } catch (Throwable ignored) {}
        return "";
    }

    public Cursor query(android.net.Uri u, String[] p, String s, String[] a, String o) { return null; }
    public String getType(android.net.Uri u) { return null; }
    public android.net.Uri insert(android.net.Uri u, ContentValues v) { return null; }
    public int delete(android.net.Uri u, String s, String[] a) { return 0; }
    public int update(android.net.Uri u, ContentValues v, String s, String[] a) { return 0; }
}
