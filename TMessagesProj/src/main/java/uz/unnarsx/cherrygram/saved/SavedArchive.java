package uz.unnarsx.cherrygram.saved;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Environment;
import android.text.TextUtils;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

/**
 * Ayu/exteraless-style independent archive, batched on a dedicated IO queue. Integration adapted
 * for this Telegram fork: lossless TL snapshots replace donor Room entities, so no donor plugins,
 * unrelated settings or lossy per-field media mapping are imported.
 */
public final class SavedArchive {
  private static final DispatchQueue IO = new DispatchQueue("x5SavedMessagesIO");
  private static final ConcurrentHashMap<Long, SavedArchive> instances = new ConcurrentHashMap<>();
  private static final ThreadLocal<Boolean> merged = ThreadLocal.withInitial(() -> false);
  private static final Map<TLRPC.messages_Messages, Boolean> moreHistory =
      Collections.synchronizedMap(new WeakHashMap<>());
  private final long owner;
  private volatile long mediaGeneration;
  private final Set<String> known = ConcurrentHashMap.newKeySet();
  private final Set<String> discarded = ConcurrentHashMap.newKeySet();
  private final SQLiteOpenHelper helper;

  private static String key(long did, int mid) {
    return did + ":" + mid;
  }

  private SavedArchive(long uid) {
    owner = uid;
    helper =
        new SQLiteOpenHelper(
            ApplicationLoader.applicationContext, "x5_saved_" + uid + ".db", null, 1) {
          @Override
          public void onCreate(SQLiteDatabase db) {
            db.execSQL(
                "CREATE TABLE deleted(did INTEGER NOT NULL,mid INTEGER NOT NULL,date INTEGER NOT"
                    + " NULL,topic INTEGER NOT NULL,data BLOB NOT NULL,path"
                    + " TEXT,sender BLOB,PRIMARY KEY(did,mid))");
            db.execSQL("CREATE INDEX deleted_history ON deleted(did,date,mid)");
            db.execSQL("CREATE INDEX deleted_topic ON deleted(did,topic,mid)");
          }

          @Override
          public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            throw new IllegalStateException("Unsupported archive schema");
          }
        };
    IO.postRunnable(
        () -> {
          try (Cursor c =
              helper.getReadableDatabase().rawQuery("SELECT did,mid FROM deleted", null)) {
            while (c.moveToNext()) known.add(key(c.getLong(0), c.getInt(1)));
          } catch (Exception e) {
            FileLog.e(e);
          }
        });
  }

  private static SavedArchive get(int a) {
    long uid = SavedConfig.owner(a);
    return instances.computeIfAbsent(uid, SavedArchive::new);
  }

  public static void preload(int a) {
    if (SavedConfig.access(a)) {
      get(a);
      maintain(a, null);
    }
  }

  /** These operations are serialized with archive writes, never on the main/storage queue. */
  /** Logical persisted message payload and copied media, excluding empty SQLite structure. */
  public record Usage(long messages, long media) {
    public long total() {
      return messages + media;
    }
  }

  public static void storageUsage(int account, java.util.function.Consumer<Usage> callback) {
    SavedArchive archive = get(account);
    long owner = archive.owner;
    IO.postRunnable(
        () -> {
          try {
            Usage result = archive.contentUsage();
            AndroidUtilities.runOnUIThread(
                () -> {
                  if (SavedConfig.owner(account) == owner) callback.accept(result);
                });
          } catch (Exception e) {
            FileLog.e(e);
          }
        });
  }

  public static void maintain(int account, Runnable complete) {
    if (!SavedConfig.access(account)) return;
    SavedArchive archive = get(account);
    IO.postRunnable(
        () -> {
          try {
            archive.enforceLimit(account);
          } catch (Exception e) {
            FileLog.e(e);
          } finally {
            AndroidUtilities.runOnUIThread(
                () -> {
                  if (SavedConfig.owner(account) == archive.owner && complete != null)
                    complete.run();
                });
          }
        });
  }

  public static void clear(int account, boolean mediaOnly, Runnable complete) {
    if (!SavedConfig.access(account)) return;
    SavedArchive archive = get(account);
    IO.postRunnable(
        () -> {
          try {
            if (SavedConfig.owner(account) != archive.owner || !SavedConfig.access(account)) return;
            archive.mediaGeneration++;
            SQLiteDatabase db = archive.helper.getWritableDatabase();
            if (!mediaOnly) while (archive.removeOldest(account, 100) > 0) {}
            for (File root : archive.mediaRoots()) archive.walk(root, root, true);
            db.execSQL("UPDATE deleted SET path='' ");
            if (!mediaOnly) db.execSQL("VACUUM");
          } catch (Exception e) {
            FileLog.e(e);
          } finally {
            AndroidUtilities.runOnUIThread(
                () -> {
                  if (SavedConfig.owner(account) == archive.owner && complete != null)
                    complete.run();
                });
          }
        });
  }

  public static boolean hasDeleted(int a, long did) {
    if (did == 0 || !SavedConfig.active(a)) return false;
    String prefix = did + ":";
    for (String key : get(a).known) if (key.startsWith(prefix)) return true;
    return false;
  }

  /** Per-dialog "Clear Deleted": remove this dialog's archive rows and owned files. */
  public static void clearDialog(int a, long did, Runnable complete) {
    if (did == 0) return;
    SavedArchive archive = get(a);
    long uid = archive.owner;
    IO.postRunnable(
        () -> {
          ArrayList<Integer> ids = new ArrayList<>();
          try {
            if (SavedConfig.owner(a) != uid) return;
            SQLiteDatabase db = archive.helper.getWritableDatabase();
            ArrayList<String> paths = new ArrayList<>();
            try (Cursor c =
                db.query(
                    "deleted",
                    new String[] {"mid", "path"},
                    "did=?",
                    new String[] {"" + did},
                    null,
                    null,
                    null)) {
              while (c.moveToNext()) {
                ids.add(c.getInt(0));
                if (!c.isNull(1)) paths.add(c.getString(1));
              }
            }
            if (ids.isEmpty()) return;
            for (String path : paths) {
              try {
                archive.deleteOwned(path);
              } catch (Exception e) {
                FileLog.e(e);
              }
            }
            db.beginTransaction();
            try {
              db.delete("deleted", "did=?", new String[] {"" + did});
              db.setTransactionSuccessful();
            } finally {
              db.endTransaction();
            }
            for (int mid : ids) {
              String k = key(did, mid);
              archive.discarded.add(k);
              archive.known.remove(k);
            }
            postDeletedNotification(a, uid, did, ids);
          } catch (Exception e) {
            FileLog.e(e);
          } finally {
            AndroidUtilities.runOnUIThread(
                () -> {
                  if (SavedConfig.owner(a) == uid && complete != null) complete.run();
                });
          }
        });
  }

  /** Schedules a messagesDeleted notification on the UI thread. */
  private static void postDeletedNotification(
      int a, long uid, long did, ArrayList<Integer> ids) {
    AndroidUtilities.runOnUIThread(
        () -> {
          if (SavedConfig.owner(a) != uid) return;
          TLRPC.Chat chat = did < 0 ? MessagesController.getInstance(a).getChat(-did) : null;
          long channel = org.telegram.messenger.ChatObject.isChannel(chat) ? -did : 0;
          org.telegram.messenger.NotificationCenter.getInstance(a)
              .postNotificationName(
                  org.telegram.messenger.NotificationCenter.messagesDeleted,
                  ids,
                  channel,
                  false,
                  false,
                  false,
                  0);
        });
  }

  /** Snapshot for the separate deleted-messages page: decoded messages in
   * chronological order plus their sender objects. */
  public record DeletedData(
      ArrayList<TLRPC.Message> messages, ArrayList<TLRPC.User> users, ArrayList<TLRPC.Chat> chats) {}

  public static void loadDeleted(
      int a, long did, java.util.function.Consumer<DeletedData> callback) {
    if (did == 0 || callback == null) return;
    SavedArchive archive = get(a);
    long uid = archive.owner;
    IO.postRunnable(
        () -> {
          DeletedData data =
              new DeletedData(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
          try {
            if (SavedConfig.owner(a) == uid && SavedConfig.active(a)) {
              ArrayList<TLRPC.Message> messages = new ArrayList<>();
              ArrayList<TLRPC.User> users = new ArrayList<>();
              ArrayList<TLRPC.Chat> chats = new ArrayList<>();
              HashSet<Long> seenUsers = new HashSet<>();
              HashSet<Long> seenChats = new HashSet<>();
              try (Cursor c =
                  archive.helper
                      .getReadableDatabase()
                      .query(
                          "deleted",
                          new String[] {"data", "path", "sender", "mid"},
                          "did=?",
                          new String[] {"" + did},
                          null,
                          null,
                          "date ASC,mid ASC")) {
                while (c.moveToNext()) {
                  int mid = c.getInt(3);
                  if (archive.discarded.contains(key(did, mid))) continue;
                  TLRPC.Message m = decode(c.getBlob(0), uid);
                  if (m == null) continue;
                  m.dialog_id = did;
                  m.unread = false;
                  m.media_unread = false;
                  if (!c.isNull(1)) m.attachPath = c.getString(1);
                  messages.add(m);
                  if (!c.isNull(2) && m.from_id != null) {
                    SerializedData in = new SerializedData(c.getBlob(2));
                    try {
                      int magic = in.readInt32(false);
                      long senderId = DialogObject.getPeerDialogId(m.from_id);
                      if (senderId > 0) {
                        TLRPC.User u = TLRPC.User.TLdeserialize(in, magic, false);
                        if (u != null && seenUsers.add(u.id)) users.add(u);
                      } else if (senderId < 0) {
                        TLRPC.Chat chat = TLRPC.Chat.TLdeserialize(in, magic, false);
                        if (chat != null && seenChats.add(chat.id)) chats.add(chat);
                      }
                    } finally {
                      in.cleanup();
                    }
                  }
                }
              }
              data = new DeletedData(messages, users, chats);
            }
          } catch (Exception e) {
            FileLog.e(e);
          }
          DeletedData result = data;
          AndroidUtilities.runOnUIThread(
              () -> {
                if (SavedConfig.owner(a) == uid) callback.accept(result);
              });
        });
  }

  /** Remove a single archived deletion (from the deleted-messages page). */
  public static void deleteOne(int a, long did, int mid, Runnable complete) {
    if (did == 0 || mid == 0) return;
    SavedArchive archive = get(a);
    long uid = archive.owner;
    IO.postRunnable(
        () -> {
          try {
            if (SavedConfig.owner(a) != uid) return;
            SQLiteDatabase db = archive.helper.getWritableDatabase();
            String path = null;
            try (Cursor c =
                db.query(
                    "deleted",
                    new String[] {"path"},
                    "did=? AND mid=?",
                    new String[] {"" + did, "" + mid},
                    null,
                    null,
                    null)) {
              if (c.moveToFirst() && !c.isNull(0)) path = c.getString(0);
            }
            if (path != null) {
              try {
                archive.deleteOwned(path);
              } catch (Exception e) {
                FileLog.e(e);
              }
            }
            db.delete("deleted", "did=? AND mid=?", new String[] {"" + did, "" + mid});
            String k = key(did, mid);
            archive.discarded.add(k);
            archive.known.remove(k);
            ArrayList<Integer> ids = new ArrayList<>();
            ids.add(mid);
            postDeletedNotification(a, uid, did, ids);
          } catch (Exception e) {
            FileLog.e(e);
          } finally {
            AndroidUtilities.runOnUIThread(
                () -> {
                  if (SavedConfig.owner(a) == uid && complete != null) complete.run();
                });
          }
        });
  }

  private File[] storageAnchors() {
    return new File[] {
      Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
      ApplicationLoader.applicationContext.getFilesDir()
    };
  }

  private File[] mediaRoots() throws IOException {
    File[] bases = storageAnchors();
    // Android itself may alias /data/user/0 to /data/data. Resolve only the trusted base;
    // custom archive subdirectories and files must still pass the no-symlink checks.
    return new File[] {
      new File(bases[0].getCanonicalFile(), "X5Gram/Saved Attachments/" + owner),
      new File(bases[1].getCanonicalFile(), "saved_media/" + owner)
    };
  }

  private File normalizedArchiveFile(String path) throws IOException {
    File file = new File(path).getAbsoluteFile();
    for (File base : storageAnchors()) {
      String prefix = base.getAbsolutePath() + File.separator;
      if (file.getPath().startsWith(prefix))
        return new File(base.getCanonicalFile(), file.getPath().substring(prefix.length()));
    }
    return file;
  }

  private long walk(File file, File root, boolean delete) throws IOException {
    String path = file.getCanonicalPath(), base = root.getCanonicalPath();
    if (!path.equals(base) && !path.startsWith(base + File.separator)) return 0;
    // Do not follow directory symlinks, including an account-root symlink.
    if (!file.getAbsolutePath().equals(file.getCanonicalPath())) return 0;
    if (!file.exists()) return 0;
    long bytes = 0;
    if (file.isDirectory()) {
      File[] children = file.listFiles();
      if (children != null) for (File child : children) bytes += walk(child, root, delete);
    } else bytes = file.length();
    if (delete && !file.delete() && file.exists())
      FileLog.e(new IOException("Unable to remove an archive-owned file"));
    return bytes;
  }

  private boolean deleteOwned(String path) throws IOException {
    if (TextUtils.isEmpty(path)) return true;
    File file = normalizedArchiveFile(path);
    for (File root : mediaRoots()) {
      if (!root.getAbsolutePath().equals(root.getCanonicalPath())) continue;
      if (file.getCanonicalPath().startsWith(root.getAbsolutePath() + File.separator)) {
        if (!file.getAbsolutePath().equals(file.getCanonicalPath())) return false;
        return !file.exists() || file.delete();
      }
    }
    return false;
  }

  private Usage contentUsage() throws IOException {
    long messages = 0, media = 0;
    try (Cursor cursor =
        helper
            .getReadableDatabase()
            .rawQuery(
                "SELECT COALESCE(SUM(length(data)+COALESCE(length(sender),0)),0) FROM deleted",
                null)) {
      if (cursor.moveToFirst()) messages = cursor.getLong(0);
    }
    for (File root : mediaRoots()) media += walk(root, root, false);
    return new Usage(messages, media);
  }

  private long diskUsage() throws IOException {
    // The quota uses the same content total as the two displayed size rows.
    return contentUsage().total();
  }

  private long lastRemovedBytes;

  private int removeOldest(int account, int limit) throws IOException {
    lastRemovedBytes = 0;
    SQLiteDatabase db = helper.getWritableDatabase();
    ArrayList<long[]> rows = new ArrayList<>();
    ArrayList<String> paths = new ArrayList<>();
    try (Cursor c =
        db.query(
            "deleted",
            new String[] {"did", "mid", "path", "length(data)+coalesce(length(sender),0)"},
            null,
            null,
            null,
            null,
            "date ASC,mid ASC",
            "" + limit)) {
      while (c.moveToNext()) {
        rows.add(new long[] {c.getLong(0), c.getInt(1)});
        String path = c.isNull(2) ? null : c.getString(2);
        paths.add(path);
        lastRemovedBytes += c.getLong(3) + (TextUtils.isEmpty(path) ? 0 : new File(path).length());
      }
    }
    if (rows.isEmpty()) return 0;
    for (int i = 0; i < rows.size(); i++) deleteOwned(paths.get(i));
    db.beginTransaction();
    try {
      for (long[] row : rows) {
        db.delete("deleted", "did=? AND mid=?", new String[] {"" + row[0], "" + row[1]});
      }
      db.setTransactionSuccessful();
    } finally {
      db.endTransaction();
    }
    for (long[] row : rows) {
      String key = key(row[0], (int) row[1]);
      discarded.add(key);
      known.remove(key);
    }
    AndroidUtilities.runOnUIThread(
        () -> {
          if (SavedConfig.owner(account) != owner) return;
          java.util.HashMap<Long, ArrayList<Integer>> dialogs = new java.util.HashMap<>();
          for (long[] row : rows)
            dialogs.computeIfAbsent(row[0], key -> new ArrayList<>()).add((int) row[1]);
          for (java.util.Map.Entry<Long, ArrayList<Integer>> entry : dialogs.entrySet()) {
            long did = entry.getKey();
            TLRPC.Chat chat =
                did < 0 ? MessagesController.getInstance(account).getChat(-did) : null;
            long channel = org.telegram.messenger.ChatObject.isChannel(chat) ? -did : 0;
            org.telegram.messenger.NotificationCenter.getInstance(account)
                .postNotificationName(
                    org.telegram.messenger.NotificationCenter.messagesDeleted,
                    entry.getValue(),
                    channel,
                    false,
                    false,
                    false,
                    0);
          }
        });
    return rows.size();
  }

  private void enforceLimit(int account) throws IOException {
    if (SavedConfig.owner(account) != owner || !SavedConfig.access(account)) return;
    long limit = SavedConfig.sizeLimit(account);
    if (limit <= 0) return;
    SQLiteDatabase db = helper.getWritableDatabase();
    long used = diskUsage();
    while (used > limit) {
      long estimate = used;
      boolean removed = false;
      while (estimate > limit) {
        if (removeOldest(account, 1) == 0) break;
        removed = true;
        estimate -= Math.max(1, lastRemovedBytes);
      }
      if (!removed) break;
      db.execSQL("VACUUM");
      long remaining = diskUsage();
      if (remaining >= used) break;
      used = remaining;
    }
  }

  public static boolean isDeleted(int a, long did, int mid) {
    return SavedConfig.access(a) && get(a).known.contains(key(did, mid));
  }

  public static boolean isDeleted(MessageObject m) {
    return m != null
        && (m.x5SavedPreview || isDeleted(m.currentAccount, m.getDialogId(), m.getId()));
  }

  public static boolean show(MessageObject m) {
    return m != null && (m.x5SavedPreview || SavedConfig.active(m.currentAccount) && isDeleted(m));
  }

  private static byte[] encode(TLRPC.Message m) {
    SerializedData out = new SerializedData();
    m.serializeToStream(out);
    byte[] b = out.toByteArray();
    out.cleanup();
    return b;
  }

  private static TLRPC.Message decode(byte[] b, long uid) {
    SerializedData in = new SerializedData(b);
    try {
      TLRPC.Message m = TLRPC.Message.TLdeserialize(in, in.readInt32(false), false);
      if (m != null) m.readAttachPath(in, uid);
      return m;
    } finally {
      in.cleanup();
    }
  }

  private record Snapshot(
      long did,
      int mid,
      int date,
      long topic,
      byte[] data,
      byte[] sender,
      File source,
      boolean media,
      long generation) {}

  private static Snapshot snapshot(int a, long did, TLRPC.Message m) {
    m.dialog_id = did;
    byte[] sender = null;
    if (m.from_id != null) {
      long id = DialogObject.getPeerDialogId(m.from_id);
      TLObject peer =
          id > 0
              ? MessagesController.getInstance(a).getUser(id)
              : MessagesController.getInstance(a).getChat(-id);
      if (peer != null) {
        SerializedData out = new SerializedData();
        peer.serializeToStream(out);
        sender = out.toByteArray();
        out.cleanup();
      }
    }
    boolean media = SavedConfig.media(a, did, m);
    File file = null;
    if (media) {
      if (!TextUtils.isEmpty(m.attachPath)) file = new File(m.attachPath);
      if (file == null || !file.isFile())
        file = FileLoader.getInstance(a).getPathToMessage(m, false);
    }
    return new Snapshot(
        did,
        m.id,
        m.date,
        MessageObject.getTopicId(a, m, false),
        encode(m),
        sender,
        file,
        media,
        get(a).mediaGeneration);
  }

  private void insert(int a, List<Snapshot> messages) {
    if (SavedConfig.owner(a) != owner || !SavedConfig.active(a)) return;
    SQLiteDatabase db = helper.getWritableDatabase();
    ArrayList<String> committed = new ArrayList<>();
    db.beginTransaction();
    try {
      for (Snapshot s : messages) {
        if (discarded.contains(key(s.did, s.mid))) continue;
        TLRPC.Message message = decode(s.data, owner);
        if (!SavedConfig.accepts(a, s.did, message)) continue;
        ContentValues v = new ContentValues();
        v.put("did", s.did);
        v.put("mid", s.mid);
        v.put("date", s.date);
        v.put("topic", s.topic);
        v.put("data", s.data);
        v.put("sender", s.sender);
        long result = db.insertWithOnConflict("deleted", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        if (result == -1) {
          try (Cursor check =
              db.query(
                  "deleted",
                  new String[] {"mid"},
                  "did=? AND mid=?",
                  new String[] {"" + s.did, "" + s.mid},
                  null,
                  null,
                  null)) {
            if (!check.moveToFirst()) continue;
          }
        }
        committed.add(key(s.did, s.mid));
      }
      db.setTransactionSuccessful();
    } finally {
      db.endTransaction();
    }
    known.addAll(committed);
    IO.postRunnable(() -> copyMedia(a, messages));
  }

  private void copyMedia(int a, List<Snapshot> messages) {
    SQLiteDatabase db = helper.getWritableDatabase();
    // Large copies are outside the transaction and live-deletion completion path.
    for (Snapshot s : messages) {
      if (s.generation != mediaGeneration
          || !s.media
          || s.source == null
          || !s.source.isFile()
          || !known.contains(key(s.did, s.mid))
          || discarded.contains(key(s.did, s.mid))) continue;
      if (SavedConfig.owner(a) != owner
          || !SavedConfig.active(a)
          || !SavedConfig.media(a, s.did, decode(s.data, owner))) break;
      try {
        File[] roots = mediaRoots();
        File root = new File(roots[0], "" + s.did);
        if (!root.isDirectory() && !root.mkdirs()) root = new File(roots[1], "" + s.did);
        if (!root.isDirectory() && !root.mkdirs()) continue;
        if (!root.getAbsolutePath().equals(root.getCanonicalPath()))
          throw new IOException("Archive directory is a symbolic link");
        String original = s.source.getName();
        File target = new File(root, s.mid + "_" + original),
            temp = new File(root, s.mid + "_" + original + ".part");
        if (!target.isFile()) {
          try (InputStream in = new FileInputStream(s.source);
              OutputStream out = new FileOutputStream(temp)) {
            byte[] b = new byte[65536];
            int n;
            while ((n = in.read(b)) != -1) out.write(b, 0, n);
          }
          if (!temp.renameTo(target)) {
            temp.delete();
            continue;
          }
        }
        if (discarded.contains(key(s.did, s.mid))) {
          target.delete();
          continue;
        }
        ContentValues v = new ContentValues();
        v.put("path", target.getAbsolutePath());
        db.update("deleted", v, "did=? AND mid=?", new String[] {"" + s.did, "" + s.mid});
      } catch (Exception e) {
        FileLog.e(e);
      }
    }
    try {
      enforceLimit(a);
    } catch (Exception e) {
      FileLog.e(e);
    }
  }

  /** Called on Telegram's storage queue BEFORE it deletes original message rows. */
  public static void beforeDelete(
      int a, long dialog, List<Integer> ids, org.telegram.SQLite.SQLiteDatabase database) {
    if (!SavedConfig.active(a) || ids == null || ids.isEmpty()) return;
    SavedArchive archive = get(a);
    ArrayList<Snapshot> batch = new ArrayList<>();
    for (int start = 0; start < ids.size(); start += 100) {
      List<Integer> chunk = ids.subList(start, Math.min(start + 100, ids.size()));
      String sql =
          "SELECT uid,data FROM messages_v2 WHERE "
              + (dialog == 0 ? "is_channel=0" : "uid=" + dialog)
              + " AND mid IN("
              + TextUtils.join(",", chunk)
              + ")";
      SQLiteCursor c = null;
      try {
        c = database.queryFinalized(sql);
        while (c.next()) {
          long did = c.longValue(0);
          NativeByteBuffer buffer = c.byteBufferValue(1);
          if (buffer == null) continue;
          try {
            TLRPC.Message m = TLRPC.Message.TLdeserialize(buffer, buffer.readInt32(false), false);
            if (m != null) {
              m.readAttachPath(buffer, archive.owner);
              m.dialog_id = did;
              if (!archive.discarded.contains(key(did, m.id)) && SavedConfig.accepts(a, did, m))
                batch.add(snapshot(a, did, m));
            }
          } finally {
            buffer.reuse();
          }
        }
      } catch (Exception e) {
        FileLog.e(e);
      } finally {
        if (c != null) c.dispose();
      }
    }
    if (!batch.isEmpty())
      IO.postRunnable(
          () -> {
            try {
              archive.insert(a, batch);
            } catch (Exception e) {
              FileLog.e(e);
            }
          });
  }

  public static void beforeRange(
      int a, long channel, int max, org.telegram.SQLite.SQLiteDatabase db) {
    if (!SavedConfig.active(a)) return;
    ArrayList<Integer> ids = new ArrayList<>();
    SQLiteCursor c = null;
    try {
      c =
          db.queryFinalized(
              "SELECT mid FROM messages_v2 WHERE uid=" + (-channel) + " AND mid<=" + max);
      while (c.next()) ids.add(c.intValue(0));
    } catch (Exception e) {
      FileLog.e(e);
    } finally {
      if (c != null) c.dispose();
    }
    beforeDelete(a, -channel, ids, db);
  }

  public static boolean preserveFile(int a, long did, TLRPC.Message m) {
    return SavedConfig.active(a)
        && !get(a).discarded.contains(key(did, m.id))
        && SavedConfig.media(a, did, m);
  }

  /** Explicit user deletion wins over racing update/archive writes. */
  public static void userDelete(int a, long did, List<Integer> ids) {
    if (ids == null || SavedConfig.owner(a) == 0) return;
    SavedArchive archive = get(a);
    for (int mid : ids) {
      String k = key(did, mid);
      archive.discarded.add(k);
      archive.known.remove(k);
    }
    IO.postRunnable(
        () -> {
          try {
            SQLiteDatabase db = archive.helper.getWritableDatabase();
            db.beginTransaction();
            try {
              for (int mid : ids) {
                String[] args = {"" + did, "" + mid};
                try (Cursor c =
                    db.query(
                        "deleted",
                        new String[] {"path"},
                        "did=? AND mid=?",
                        args,
                        null,
                        null,
                        null)) {
                  if (c.moveToFirst() && !c.isNull(0)) archive.deleteOwned(c.getString(0));
                }
                db.delete("deleted", "did=? AND mid=?", args);
              }
              db.setTransactionSuccessful();
            } finally {
              db.endTransaction();
            }
          } catch (Exception e) {
            FileLog.e(e);
          }
        });
  }

  /** Defer live UI deletion until this batch is archived; never block the main/storage queues. */
  public static void saveLive(int a, long did, List<MessageObject> messages, Runnable complete) {
    SavedArchive archive = get(a);
    long uid = archive.owner;
    ArrayList<Snapshot> batch = new ArrayList<>();
    for (MessageObject m : messages)
      if (m != null
          && !archive.discarded.contains(key(did, m.getId()))
          && SavedConfig.accepts(a, did, m.messageOwner))
        try {
          batch.add(snapshot(a, did, m.messageOwner));
        } catch (Exception e) {
          FileLog.e(e);
        }
    IO.postRunnable(
        () -> {
          try {
            archive.insert(a, batch);
          } catch (Exception e) {
            FileLog.e(e);
          } finally {
            AndroidUtilities.runOnUIThread(
                () -> {
                  if (SavedConfig.owner(a) == uid) complete.run();
                });
          }
        });
  }

  public static boolean history(
      int a,
      TLRPC.messages_Messages res,
      long did,
      int count,
      int max,
      int type,
      long topic,
      boolean isTopic,
      boolean serverEnd,
      Runnable resume) {
    if (merged.get() || !SavedConfig.active(a)) return false;
    SavedArchive archive = get(a);
    long uid = archive.owner;
    IO.postRunnable(
        () -> {
          try {
            if (SavedConfig.owner(a) == uid && SavedConfig.active(a))
              archive.merge(a, res, did, count, max, type, topic, isTopic, serverEnd);
          } catch (Exception e) {
            FileLog.e(e);
          }
          Utilities.stageQueue.postRunnable(
              () -> {
                if (SavedConfig.owner(a) != uid) return;
                merged.set(true);
                try {
                  resume.run();
                } finally {
                  merged.set(false);
                }
              });
        });
    return true;
  }

  private void merge(
      int a,
      TLRPC.messages_Messages res,
      long did,
      int count,
      int max,
      int type,
      long topic,
      boolean isTopic,
      boolean serverEnd) {
    int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
    Set<Integer> ids = new HashSet<>();
    for (TLRPC.Message m : res.messages) {
      ids.add(m.id);
      low = Math.min(low, m.id);
      high = Math.max(high, m.id);
    }
    String where = "did=?";
    ArrayList<String> args = new ArrayList<>();
    args.add("" + did);
    if (topic != 0) {
      where += isTopic ? " AND topic=?" : " AND (topic=? OR mid=?)";
      args.add("" + topic);
      if (!isTopic) args.add("" + topic);
    }
    if (!ids.isEmpty()) {
      // Inject only deletions inside this page's own id range, extended to
      // the load anchor (max) when one was given. One-sided bounds let the
      // newest deletions of the whole dialog pile into unrelated pages,
      // surfacing as a grouped block at the beginning / unread position.
      int from = low, to = high;
      if (max != 0) {
        from = Math.min(from, max);
        to = Math.max(to, max);
      }
      where += " AND mid>=? AND mid<=?";
      args.add("" + from);
      args.add("" + to);
    }
    int limit = ids.isEmpty() ? 0 : Math.max(50, Math.min(500, count * 2));
    try (Cursor c =
        helper
            .getReadableDatabase()
            .query(
                "deleted",
                new String[] {"data", "path", "sender", "mid"},
                where,
                args.toArray(new String[0]),
                null,
                null,
                "date DESC,mid DESC",
                "" + limit)) {
      while (c.moveToNext()) {
        int mid = c.getInt(3);
        if (ids.contains(mid) || discarded.contains(key(did, mid))) continue;
        TLRPC.Message m = decode(c.getBlob(0), owner);
        if (m == null) continue;
        m.dialog_id = did;
        m.unread = false;
        m.media_unread = false;
        if (!c.isNull(1)) m.attachPath = c.getString(1);
        known.add(key(did, mid));
        res.messages.add(m);
        ids.add(mid);
        if (!c.isNull(2) && m.from_id != null) {
          SerializedData in = new SerializedData(c.getBlob(2));
          try {
            int magic = in.readInt32(false);
            if (m.from_id.user_id != 0) {
              TLRPC.User u = TLRPC.User.TLdeserialize(in, magic, false);
              if (u != null && res.users.stream().noneMatch(v -> v.id == u.id)) res.users.add(u);
            } else {
              TLRPC.Chat chat = TLRPC.Chat.TLdeserialize(in, magic, false);
              if (chat != null && res.chats.stream().noneMatch(v -> v.id == chat.id))
                res.chats.add(chat);
            }
          } finally {
            in.cleanup();
          }
        }
      }
    }
    res.messages.sort(
        (x, y) -> x.date == y.date ? Integer.compare(y.id, x.id) : Integer.compare(y.date, x.date));
    if (serverEnd && !res.messages.isEmpty()) {
      TLRPC.Message oldest = res.messages.get(res.messages.size() - 1);
      String tail = "did=? AND (date<? OR (date=? AND mid<?))";
      ArrayList<String> tailArgs =
          new ArrayList<>(
              Arrays.asList("" + did, "" + oldest.date, "" + oldest.date, "" + oldest.id));
      if (topic != 0) {
        tail += " AND topic=?";
        tailArgs.add("" + topic);
      }
      try (Cursor c =
          helper
              .getReadableDatabase()
              .query(
                  "deleted",
                  new String[] {"mid"},
                  tail,
                  tailArgs.toArray(new String[0]),
                  null,
                  null,
                  null,
                  "1")) {
        moreHistory.put(res, c.moveToNext());
      }
    }
  }

  /**
   * Post-install injection query (exteraless AyuHistoryHook style): archived deletions
   * whose mid lies inside [from, to]. The page itself is installed by the stock
   * pipeline untouched, so no snapshot can go stale against newer updates.
   */
  public static ArrayList<TLRPC.Message> deletedInRange(
      int a,
      long did,
      long topic,
      boolean isTopic,
      int from,
      int to,
      java.util.Set<Integer> exclude,
      ArrayList<TLRPC.User> users,
      ArrayList<TLRPC.Chat> chats) {
    ArrayList<TLRPC.Message> out = new ArrayList<>();
    if (!SavedConfig.active(a) || from > to || (from == 0 && to == 0)) return out;
    SavedArchive archive = get(a);
    long owner = archive.owner;
    String where = "did=?";
    ArrayList<String> args = new ArrayList<>();
    args.add("" + did);
    if (topic != 0) {
      where += isTopic ? " AND topic=?" : " AND (topic=? OR mid=?)";
      args.add("" + topic);
      if (!isTopic) args.add("" + topic);
    }
    where += " AND mid>=? AND mid<=?";
    args.add("" + from);
    args.add("" + to);
    try (Cursor c =
        archive
            .helper
            .getReadableDatabase()
            .query(
                "deleted",
                new String[] {"data", "path", "sender", "mid"},
                where,
                args.toArray(new String[0]),
                null,
                null,
                "date DESC,mid DESC",
                "200")) {
      while (c.moveToNext()) {
        int mid = c.getInt(3);
        if ((exclude != null && exclude.contains(mid))
            || archive.discarded.contains(key(did, mid))) continue;
        TLRPC.Message m = decode(c.getBlob(0), owner);
        if (m == null) continue;
        m.dialog_id = did;
        m.unread = false;
        m.media_unread = false;
        if (!c.isNull(1)) m.attachPath = c.getString(1);
        archive.known.add(key(did, mid));
        out.add(m);
        if (!c.isNull(2) && m.from_id != null) {
          SerializedData in = new SerializedData(c.getBlob(2));
          try {
            int magic = in.readInt32(false);
            if (m.from_id.user_id != 0) {
              TLRPC.User u = TLRPC.User.TLdeserialize(in, magic, false);
              if (u != null && users.stream().noneMatch(v -> v.id == u.id)) users.add(u);
            } else {
              TLRPC.Chat chat = TLRPC.Chat.TLdeserialize(in, magic, false);
              if (chat != null && chats.stream().noneMatch(v -> v.id == chat.id)) chats.add(chat);
            }
          } finally {
            in.cleanup();
          }
        }
      }
    } catch (Exception e) {
      FileLog.e(e);
    }
    out.sort(
        (x, y) -> x.date == y.date ? Integer.compare(y.id, x.id) : Integer.compare(y.date, x.date));
    return out;
  }

  public static boolean historyEnd(TLRPC.messages_Messages res, boolean serverEnd) {
    Boolean more = moreHistory.remove(res);
    return serverEnd && !Boolean.TRUE.equals(more);
  }

  /** Do not write injected archive rows back into Telegram's cache or history hashes. */
  public static TLRPC.messages_Messages networkOnly(int a, long did, TLRPC.messages_Messages res) {
    if (!SavedConfig.access(a)) return res;
    TLRPC.messages_Messages copy =
        res instanceof TLRPC.TL_messages_channelMessages
            ? new TLRPC.TL_messages_channelMessages()
            : res instanceof TLRPC.TL_messages_messagesSlice
                ? new TLRPC.TL_messages_messagesSlice()
                : new TLRPC.TL_messages_messages();
    copy.users = res.users;
    copy.chats = res.chats;
    copy.topics = res.topics;
    copy.pts = res.pts;
    copy.count = res.count;
    copy.flags = res.flags;
    copy.inexact = res.inexact;
    copy.next_rate = res.next_rate;
    copy.offset_id_offset = res.offset_id_offset;
    for (TLRPC.Message m : res.messages) if (!isDeleted(a, did, m.id)) copy.messages.add(m);
    return copy;
  }
}
