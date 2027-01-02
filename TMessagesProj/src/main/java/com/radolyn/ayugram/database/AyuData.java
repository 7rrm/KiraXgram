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

package com.radolyn.ayugram.database;

import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteDatabaseCorruptException;

import androidx.annotation.NonNull;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.radolyn.ayugram.AyuConfig;
import com.radolyn.ayugram.AyuConstants;
import com.radolyn.ayugram.controllers.AyuMessagesController;
import com.radolyn.ayugram.database.dao.DeletedDialogDao;
import com.radolyn.ayugram.database.dao.DeletedMessageDao;
import com.radolyn.ayugram.database.dao.EditedMessageDao;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import com.radolyn.ayugram.utils.AyuLog;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Lock;
import java.util.function.Supplier;

public class AyuData {
    private static volatile AyuDatabase database;
    private static volatile SupportSQLiteDatabase openedDatabase;
    private static int generation;
    private static final ScheduledExecutorService backgroundExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        var thread = new Thread(r, "ayu-bg");
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static final AtomicBoolean warmedUp = new AtomicBoolean(false);
    static {
        create();
        backgroundExecutor.execute(() -> {
            tidyUpDB();
            tidyUpAttachments();
        });
    }

    public static void warmUp() {
        backgroundExecutor.execute(AyuData::warmUpInternal);
    }

    private static void warmUpInternal() {
        if (!warmedUp.compareAndSet(false, true)) {
            return;
        }
        try {
            var db = getDatabase();
            if (db == null) {
                return;
            }
            db.getOpenHelper().getWritableDatabase();
            try (var cursor = db.query(new SimpleSQLiteQuery("SELECT count(*) FROM deletedmessage"))) {
                if (cursor != null) {
                    cursor.moveToFirst();
                }
            }
        } catch (Throwable e) {
            AyuLog.e(e);
        }
    }

    private static void create() {
        if (database != null) {
            return;
        }

        generation++;
        openedDatabase = null;
        database = Room.databaseBuilder(ApplicationLoader.applicationContext, AyuDatabase.class, AyuConstants.AYU_DATABASE)
                .allowMainThreadQueries()
                .fallbackToDestructiveMigration()
                .addCallback(new RoomDatabase.Callback() {
                    @Override
                    public void onOpen(@NonNull SupportSQLiteDatabase db) {
                        openedDatabase = db;
                    }
                })
                .build();
    }

    private static AyuDatabase getDatabase() {
        return database;
    }

    private static boolean isConnectionClosed() {
        var opened = openedDatabase;
        return opened != null && !opened.isOpen();
    }

    public static <T> T query(Supplier<T> call) {
        var lock = AyuDataLock.LOCK;
        boolean canRecover = lock.getReadHoldCount() == 0 && !lock.isWriteLockedByCurrentThread();
        Lock readLock = lock.readLock();
        int seenGeneration = 0;

        readLock.lock();
        try {
            seenGeneration = generation;
            if (!canRecover || !isConnectionClosed()) {
                return call.get();
            }
        } catch (RuntimeException e) {
            if (!canRecover || e instanceof SQLiteDatabaseCorruptException || !isConnectionClosed()) {
                throw e;
            }
        } finally {
            readLock.unlock();
        }

        recover(seenGeneration);

        readLock.lock();
        try {
            return call.get();
        } finally {
            readLock.unlock();
        }
    }

    private static void recover(int seenGeneration) {
        AyuDataLock.supplyWriteLocked(() -> {
            if (generation != seenGeneration) {
                return null;
            }
            AyuLog.w("AyuData: database connection was closed, recreating");
            closeDatabase();
            create();
            return null;
        });
    }

    private static void closeDatabase() {
        if (database == null) {
            return;
        }
        try {
            if (database.isOpen() && !isConnectionClosed()) {
                checkpointDatabase();
            }
            database.close();
        } catch (Exception e) {
            AyuLog.e(e);
        }
        database = null;
    }

    public static EditedMessageDao getEditedMessageDao() {
        return getDatabase().editedMessageDao();
    }

    public static DeletedMessageDao getDeletedMessageDao() {
        return getDatabase().deletedMessageDao();
    }

    public static DeletedDialogDao getDeletedDialogDao() {
        return getDatabase().deletedDialogDao();
    }

    public static long getAyuDatabaseSize() {
        var file = ApplicationLoader.applicationContext.getDatabasePath(AyuConstants.AYU_DATABASE);
        var shm = new File(file.getAbsolutePath() + "-shm");
        var wal = new File(file.getAbsolutePath() + "-wal");

        long size = 0;

        if (file.exists()) {
            size += file.length();
        }
        if (shm.exists()) {
            size += shm.length();
        }
        if (wal.exists()) {
            size += wal.length();
        }

        return size;
    }

    public static void clearMessageDatabase() {
        getDeletedDialogDao().deleteAll();
        getDeletedMessageDao().deleteAll();
        getEditedMessageDao().deleteAll();
        tidyUpDB(true);
    }

    private static void checkpointDatabase() {
        try (var cursor = database.query(new SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)"))) {
            cursor.moveToFirst();
        } catch (Exception e) {
            AyuLog.e(e);
        }
    }

    static File getDatabaseFile() {
        return ApplicationLoader.applicationContext.getDatabasePath(AyuConstants.AYU_DATABASE);
    }

    static <T> T withClosedDatabase(Callable<T> callable) throws Exception {
        return AyuDataLock.callWriteLocked(() -> {
            closeDatabase();

            try {
                return callable.call();
            } finally {
                create();
            }
        });
    }

    public static void tidyUpDB() {
        tidyUpDB(false);
    }

    private static ScheduledFuture<?> nextTidyUpDBFuture;

    public static void tidyUpDB(boolean force) {
        if (nextTidyUpDBFuture != null) {
            nextTidyUpDBFuture.cancel(false);
        }
        nextTidyUpDBFuture = backgroundExecutor.schedule(() -> tidyUpDB(false), 60, TimeUnit.MINUTES);

        if (!LaunchActivity.isActive) {
            return;
        }

        long currentTimeSeconds = System.currentTimeMillis() / 1000;
        long lastTidyupTime = AyuConfig.getPreferences().getInt("last_db_tidyup", 0);
        long oneDayInSeconds = 24 * 60 * 60;

        if (!force && (currentTimeSeconds - lastTidyupTime) < oneDayInSeconds) {
            return;
        }

        AyuConfig.getPreferences().edit().putInt("last_db_tidyup", (int) (System.currentTimeMillis() / 1000)).apply();

        try (var cursor = getDatabase().query(new SimpleSQLiteQuery("VACUUM"))) {
            cursor.moveToFirst();
        } catch (Exception e) {
            AyuLog.e(e);
        }
    }

    private static ScheduledFuture<?> nextTidyUpAttachmentsFuture;

    public static void tidyUpAttachments() {
        if (nextTidyUpAttachmentsFuture != null) {
            nextTidyUpAttachmentsFuture.cancel(false);
        }
        nextTidyUpAttachmentsFuture = backgroundExecutor.schedule(AyuData::tidyUpAttachments, 60, TimeUnit.MINUTES);

        if (!LaunchActivity.isActive) {
            return;
        }

        long currentTimeSeconds = System.currentTimeMillis() / 1000;
        long lastTidyupTime = AyuConfig.getPreferences().getInt("last_attachments_tidyup", 0);
        long oneDayInSeconds = 24 * 60 * 60;

        if ((currentTimeSeconds - lastTidyupTime) < oneDayInSeconds) {
            return;
        }

        AyuConfig.getPreferences().edit().putInt("last_attachments_tidyup", (int) (System.currentTimeMillis() / 1000)).apply();

        if (AyuConfig.getSaveMediaMaxCacheSize() == Integer.MAX_VALUE) {
            return;
        }

        AyuMessagesController.onAttachmentsCleanUp();
    }
}
