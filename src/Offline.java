package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

final class Offline {
  static final ExecutorService jobs = Executors.newSingleThreadExecutor();
  static final AtomicInteger epoch = new AtomicInteger();
  static final long RESERVE = 32L * 1024 * 1024;
  static final String PREFIX = "offline/";

  static final String OWNER = "offlineOwner/";

  // Earlier releases supported one connected account and cleared Drive entries on disconnect.
  // Bind only existing entries at upgrade, never infer ownership later from the active session.
  static void migrateOwners() {
    if (prefs.getBoolean("offlineOwnersBound", false)) return;
    String active = Drive.user();
    SharedPreferences.Editor edit = prefs.edit();
    for (String key : prefs.getAll().keySet())
      if (key.startsWith(PREFIX + "drive:")) {
        String id = key.substring(PREFIX.length());
        if (!prefs.contains(OWNER + id)) edit.putString(OWNER + id, active);
      }
    edit.putBoolean("offlineOwnersBound", true).apply();
  }

  static File dir(Context c) {
    return new File(c.getFilesDir(), "audio");
  }

  static File file(Context c, String id) {
    String uuid = prefs.getString(PREFIX + id, "");
    return uuid.matches("[a-f0-9-]{36}") ? new File(dir(c), uuid) : null;
  }

  static boolean has(String id) {
    return prefs.contains(PREFIX + id);
  }

  // Ownership stays separate: only explicit downloads may be deleted by the track action.
  static boolean manual(Context c, String id) {
    if (!has(id)) return false;
    if (!id.startsWith("drive:")) return true;
    if (!Drive.user().equals(prefs.getString(OWNER + id, ""))) return false;
    File f = file(c, id);
    if (f == null) return Storage.copyUri(id) != null;
    return f.isFile() && f.canRead() && f.length() > 0;
  }

  static boolean available(Context c, String id) {
    return manual(c, id) || FolderSync.local(c, id) != null;
  }

  static String label(Context c, String id) {
    if (manual(c, id))
      return t("İndirildi · Manuel kopyayı sil", "Downloaded · Remove manual copy");
    return FolderSync.local(c, id) != null
        ? t("İndirildi · Otomatik eşitleme", "Downloaded · Auto sync")
        : t("Çevrimdışı indir", "Save offline");
  }

  static void move(String old, String id) {
    if (!old.equals(id) && has(old))
      prefs
          .edit()
          .putString(PREFIX + id, prefs.getString(PREFIX + old, ""))
          .remove(PREFIX + old)
          .apply();
  }

  static void remove(Context c, String id) {
    File f = file(c, id);
    prefs.edit().remove(PREFIX + id).remove(OWNER + id).apply();
    if (f != null) jobs.execute(() -> f.delete());
  }

  static void clear(Context c, boolean driveOnly) {
    synchronized (epoch) {
      epoch.incrementAndGet();
      for (String k : prefs.getAll().keySet())
        if (k.startsWith(driveOnly ? "folderJob/drive:" : "folderJob/"))
          prefs.edit().remove(k).apply();
      for (String id : o.titles.keySet()) if (!driveOnly || id.startsWith("drive:")) remove(c, id);
    }
  }

  static void clean(Context c) {
    jobs.execute(
        () -> {
          File[] files = dir(c).listFiles();
          if (files == null) return;
          Set<String> used = new HashSet<>();
          for (Map.Entry<String, ?> e : prefs.getAll().entrySet())
            if (e.getKey().startsWith(PREFIX)) used.add(String.valueOf(e.getValue()));
          for (File f : files) if (!used.contains(f.getName())) f.delete();
        });
  }

  interface Progress {
    void tick(long bytes, long size) throws IOException;
  }

  static void copy(InputStream input, File target, long size, Progress progress)
      throws IOException {
    long free = target.getParentFile().getUsableSpace() - RESERVE;
    if (size > free) throw new Drive.Problem(t("Yeterli alan yok.", "Not enough free space."));
    try (FileOutputStream out = new FileOutputStream(target)) {
      byte[] block = new byte[65536];
      long total = 0;
      int n;
      while ((n = input.read(block)) != -1) {
        total += n;
        if (total > free) throw new Drive.Problem(t("Boş alan yetersiz.", "Low storage."));
        progress.tick(total, size);
        out.write(block, 0, n);
      }
      if (total == 0 || (size > 0 && size != total)) throw new EOFException();
      out.getFD().sync();
    }
  }

  static void start(Main m, List<String> tracks) {
    if (tracks.isEmpty()) return;
    ArrayList<String> ids = new ArrayList<>(tracks);
    String target = Storage.location();
    Map<String, String> labels = new HashMap<>();
    for (String id : ids) labels.put(id, o.titles.get(id));
    AtomicBoolean cancelled = new AtomicBoolean();
    int generation = epoch.get();
    String account = Drive.user();
    ProgressBar bar = new ProgressBar(m, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    AlertDialog d =
        new Sheet(m)
            .setTitle(t("Çevrimdışı kaydet", "Save offline"))
            .setMessage(t("Alan kontrol ediliyor…", "Checking storage…"))
            .setView(bar)
            .setNegativeButton(t("İptal", "Cancel"), (x, i) -> cancelled.set(true))
            .setOnCancelListener(x -> cancelled.set(true))
            .show();
    Context app = m.getApplicationContext();
    jobs.execute(
        () -> {
          int added = 0, skipped = 0, failed = 0;
          String error = "";
          File root = dir(app);
          root.mkdirs();
          for (int index = 0; index < ids.size(); index++) {
            if (cancelled.get() || generation != epoch.get() || m.isDestroyed()) break;
            String id = ids.get(index);
            File old = file(app, id);
            if (Storage.copyUri(id) != null || old != null && old.length() > 0) {
              skipped++;
              continue;
            }
            String uuid = UUID.randomUUID().toString();
            File tmp = new File(root, uuid + ".part"), done = new File(root, uuid);
            HttpURLConnection h = null;
            String label = (index + 1) + " / " + ids.size();
            long[] last = {0};
            try {
              long expected = -1;
              InputStream in;
              if (id.startsWith("drive:")) {
                h =
                    Drive.open(
                        app, account, Drive.API + "/" + Uri.encode(id.substring(6)) + "?alt=media");
                expected = h.getContentLengthLong();
                in = h.getInputStream();
              } else in = app.getContentResolver().openInputStream(Uri.parse(id));
              if (in == null) throw new FileNotFoundException();
              try (InputStream stream = in) {
                copy(
                    stream,
                    tmp,
                    expected,
                    (size, total) -> {
                      if (cancelled.get() || generation != epoch.get() || m.isDestroyed())
                        throw new InterruptedIOException();
                      long now = SystemClock.elapsedRealtime();
                      if (now - last[0] > 200 || size == total) {
                        last[0] = now;
                        String state =
                            label
                                + "  •  "
                                + (size / 1024)
                                + " KiB\n"
                                + root.getUsableSpace() / 1048576
                                + t(" MiB boş", " MiB free");
                        m.runOnUiThread(
                            () -> {
                              if (d.isShowing()) {
                                d.setMessage(state);
                                bar.setIndeterminate(total <= 0);
                                if (total > 0) bar.setProgress((int) (100 * size / total));
                              }
                            });
                      }
                    });
              }
              if (cancelled.get() || generation != epoch.get() || m.isDestroyed()) break;
              String locator = uuid;
              if (target.isEmpty()) {
                if (!tmp.renameTo(done)) throw new IOException();
              } else
                try (FileInputStream staged = new FileInputStream(tmp)) {
                  locator =
                      Storage.write(
                              app.getContentResolver(),
                              Storage.root(Uri.parse(target)),
                              Storage.unique(labels.get(id)),
                              staged,
                              tmp.length(),
                              () -> cancelled.get() || generation != epoch.get() || m.isDestroyed(),
                              true)
                          .toString();
                }
              synchronized (epoch) {
                if (generation != epoch.get() || cancelled.get()) {
                  done.delete();
                  break;
                }
                SharedPreferences.Editor entry = prefs.edit().putString(PREFIX + id, locator);
                if (id.startsWith("drive:")) entry.putString(OWNER + id, account);
                entry.apply();
              }
              added++;
            } catch (Exception e) {
              if (cancelled.get() || generation != epoch.get()) break;
              failed++;
              error =
                  e instanceof Drive.Problem || id.startsWith("drive:")
                      ? Drive.describe(e)
                      : t(
                          "Kaynak veya depolama erişimini kontrol et.",
                          "Check source access and storage.");
            } finally {
              if (h != null) h.disconnect();
              tmp.delete();
            }
          }
          String result =
              t("Kaydedilen ", "Saved ")
                  + added
                  + t(" · Mevcut ", " · Existing ")
                  + skipped
                  + t(" · Hata ", " · Failed ")
                  + failed
                  + "\n"
                  + error;
          m.runOnUiThread(
              () -> {
                if (!m.isDestroyed() && !m.isFinishing()) {
                  d.dismiss();
                  m.refreshList();
                  if (!cancelled.get())
                    new Sheet(m)
                        .setTitle(t("İndirilenler", "Downloads"))
                        .setMessage(result)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
                }
              });
        });
  }
}
