package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.job.*;
import android.content.*;
import android.net.*;
import android.os.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public final class FolderSync extends JobService {
  static final ExecutorService io = Executors.newSingleThreadExecutor();
  static final Handler main = new Handler(Looper.getMainLooper());
  static final String PREFIX = "mirror/";
  static final long RESERVE = 64L * 1024 * 1024;

  static Set<String> keys() {
    return new HashSet<>(prefs.getStringSet("mirrors", Collections.emptySet()));
  }

  static int job(String k) {
    return prefs.getInt(PREFIX + k, 0);
  }

  static boolean enabled(String k) {
    return job(k) > 0
        && !Drive.user().isEmpty()
        && Drive.user().equals(prefs.getString("owner/" + k, ""));
  }

  static File dir(Context c, int n) {
    return new File(c.getFilesDir(), "mirror-" + n);
  }

  static File local(Context c, String id) {
    if (!id.startsWith("drive:")) return null;
    String k = prefs.getString("source/" + id, "");
    if (k.isEmpty() || !enabled(k)) return null;
    String file = prefs.getString("copy/" + id, "");
    if (file.isEmpty()) return null;
    File f = new File(dir(c, job(k)), file);
    long size = f.length();
    long verified = prefs.getLong("verifiedTime/" + id, 0);
    return size > 0
            && size == prefs.getLong("bytes/" + id, -1)
            && f.isFile()
            && f.canRead()
            && (verified == 0 || f.lastModified() == verified)
        ? f
        : null;
  }

  static void show(Main m, String k) {
    boolean on = enabled(k), mobile = prefs.getBoolean("mobile/" + k, false);
    String title = t("Otomatik eşitleme", "Auto sync") + " · " + Catalog.folders.get(k);
    if (!on) {
      new Sheet(m)
          .setTitle(title)
          .setMessage(
              t(
                  "Bu klasördeki sesleri şimdi ve yaklaşık saatte bir yalnız Wi-Fi ile telefona"
                      + " kopyala. Alt klasörler dahil değil. Drive değişmez.",
                  "Copy audio in this folder now and about hourly over Wi-Fi only. Subfolders"
                      + " excluded. Drive stays unchanged."))
          .setPositiveButton(
              t("Etkinleştir", "Enable"),
              (d, i) -> {
                start(m, k, false);
                show(m, k);
              })
          .setNegativeButton(android.R.string.cancel, null)
          .show();
      return;
    }
    CharSequence[] items = {
      summary(k),
      t("Şimdi eşitle", "Sync now"),
      mobile
          ? t("Yalnız Wi-Fi kullan", "Switch to Wi-Fi only")
          : t("Mobil veriye izin ver", "Allow mobile data"),
      t("İptal et ve kapat", "Cancel and turn off")
    };
    android.app.AlertDialog dialog =
        new Sheet(m)
            .setTitle(title)
            .setItems(
                items,
                (ignored, i) -> {
                  if (i == 3) {
                    new Sheet(m)
                        .setTitle(title)
                        .setMessage(
                            t(
                                "Yalnız eşitleme kopyaları silinir. Manuel indirmeler ve Drive"
                                    + " korunur.",
                                "Only synced copies will be removed. Manual downloads and Drive"
                                    + " stay intact."))
                        .setPositiveButton(
                            android.R.string.ok,
                            (d, j) -> {
                              stop(m, k);
                              save(true);
                            })
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
                    return;
                  }
                  if (i != 0) start(m, k, i == 2 ? !mobile : mobile);
                  show(m, k);
                })
            .setNegativeButton(t("Kapat", "Close"), null)
            .show();
    SharedPreferences.OnSharedPreferenceChangeListener listener =
        (preferences, key) -> {
          if (("state/" + k).equals(key) || ("last/" + k).equals(key)) {
            items[0] = summary(k);
            android.widget.ListAdapter adapter = dialog.getListView().getAdapter();
            if (adapter instanceof android.widget.BaseAdapter)
              ((android.widget.BaseAdapter) adapter).notifyDataSetChanged();
          }
        };
    prefs.registerOnSharedPreferenceChangeListener(listener);
    dialog.setOnDismissListener(d -> prefs.unregisterOnSharedPreferenceChangeListener(listener));
  }

  static String summary(String k) {
    long last = prefs.getLong("last/" + k, 0);
    String status = prefs.getString("state/" + k, "");
    if (status.isEmpty())
      status = t("Ağ ve zamanlama bekleniyor", "Waiting for network and scheduler");
    return t("Son başarı · ", "Last success · ")
        + (last == 0 ? "—" : java.text.DateFormat.getDateTimeInstance(3, 3).format(new Date(last)))
        + "\n"
        + status;
  }

  static void start(Context c, String k, boolean mobile) {
    if (Drive.user().isEmpty() || !k.matches("drive:[a-zA-Z0-9_-]+")) return;
    int n = job(k);
    if (n == 0) n = prefs.getInt("nextMirror", 1000);
    Set<String> all = keys();
    all.add(k);
    prefs
        .edit()
        .putStringSet("mirrors", all)
        .putInt(PREFIX + k, n)
        .putInt("nextMirror", Math.max(n + 2, prefs.getInt("nextMirror", 1000)))
        .putString("owner/" + k, Drive.user())
        .putBoolean("mobile/" + k, mobile)
        .putString("run/" + k, UUID.randomUUID().toString())
        .remove("state/" + k)
        .apply();
    schedule(c, k, true);
  }

  static void schedule(Context c, String k, boolean immediate) {
    JobScheduler s = c.getSystemService(JobScheduler.class);
    int n = job(k);
    try {
      for (int i = 0; i < 2; i++) {
        if (!immediate && (i == 1 || s.getPendingJob(n) != null)) continue;
        PersistableBundle b = new PersistableBundle();
        b.putString("key", k);
        b.putString("run", prefs.getString("run/" + k, ""));
        JobInfo.Builder j =
            new JobInfo.Builder(n + i, new ComponentName(c, FolderSync.class))
                .setPersisted(true)
                .setExtras(b)
                .setRequiresStorageNotLow(true);
        if (prefs.getBoolean("mobile/" + k, false))
          j.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        else
          j.setRequiredNetwork(
              new NetworkRequest.Builder()
                  .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                  .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                  .build());
        if (i == 0) j.setPeriodic(3600000, 900000);
        if (s.schedule(j.build()) != JobScheduler.RESULT_SUCCESS) throw new IllegalStateException();
      }
    } catch (RuntimeException e) {
      prefs
          .edit()
          .putString("state/" + k, t("Planlanamadı. Yeniden dene.", "Scheduling failed. Retry."))
          .apply();
    }
  }

  static void restore(Context c) {
    for (String k : keys())
      if (enabled(k)) {
        schedule(c, k, false);
      } else stop(c, k);
  }

  static void forget(SharedPreferences.Editor e, String k, String id) {
    if (k.equals(prefs.getString("source/" + id, "")))
      e.remove("copy/" + id)
          .remove("source/" + id)
          .remove("bytes/" + id)
          .remove("verifiedTime/" + id);
  }

  static void stop(Context c, String k) {
    int n = job(k);
    if (n == 0) return;
    Set<String> all = keys();
    all.remove(k);
    SharedPreferences.Editor e = prefs.edit().putStringSet("mirrors", all);
    for (String id : prefs.getStringSet("members/" + k, Collections.emptySet())) forget(e, k, id);
    for (String p :
        new String[] {PREFIX, "owner/", "run/", "mobile/", "last/", "state/", "members/"})
      e.remove(p + k);
    e.apply();
    JobScheduler s = c.getSystemService(JobScheduler.class);
    s.cancel(n);
    s.cancel(n + 1);
    File root = dir(c, n);
    io.execute(
        () -> {
          File[] files = root.listFiles();
          if (files != null) for (File f : files) f.delete();
          root.delete();
        });
  }

  static void clear(Context c) {
    for (String k : keys()) stop(c, k);
  }

  final Map<Integer, Run> running = new HashMap<>();

  public boolean onStartJob(JobParameters p) {
    String k = p.getExtras().getString("key", "");
    Run r = new Run(this, k, p.getNetwork());
    if (!r.valid() || !r.token.equals(p.getExtras().getString("run"))) return false;
    running.put(p.getJobId(), r);
    io.execute(
        () -> {
          boolean retry = false;
          try {
            r.execute();
          } catch (Exception ex) {
            retry = !(ex instanceof Drive.Expired);
            String msg =
                ex instanceof Space
                    ? t("Yeterli alan yok", "Not enough space")
                    : ex instanceof Drive.Problem || ex instanceof Drive.Expired
                        ? Drive.describe(ex)
                        : t(
                            "Tamamlanamadı. Ağı ve klasör erişimini kontrol et.",
                            "Incomplete. Check network and folder access.");
            r.status(msg + " · " + r.count());
          }
          boolean again = retry;
          main.post(
              () -> {
                if (running.remove(p.getJobId(), r)) jobFinished(p, again);
              });
        });
    return true;
  }

  static String pauseReason(JobParameters p) {
    int code = Build.VERSION.SDK_INT >= 31 ? p.getStopReason() : -1;
    String why;
    switch (code) {
      case JobParameters.STOP_REASON_CONSTRAINT_CONNECTIVITY:
        why = t("Ağ koşulu değişti", "Network constraint changed");
        break;
      case JobParameters.STOP_REASON_TIMEOUT:
        why = t("Android süre sınırı", "Android time limit");
        break;
      case JobParameters.STOP_REASON_QUOTA:
        why = t("Android arka plan kotası", "Android background quota");
        break;
      case JobParameters.STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW:
        why = t("Depolama alanı az", "Low storage");
        break;
      default:
        why =
            t("Android işi durdurdu", "Android stopped the job")
                + (code < 0 ? "" : " (" + code + ")");
    }
    return why + t(" · tekrar denenecek", " · will retry");
  }

  public boolean onStopJob(JobParameters p) {
    Run r = running.remove(p.getJobId());
    if (r != null) {
      r.cancelled = true;
      if (r.current() && !r.finished)
        prefs.edit().putString("state/" + r.k, pauseReason(p) + " · " + r.count()).apply();
    }
    return r != null && r.current();
  }

  static class Space extends IOException {}

  static class Run {
    final Context c;
    final String k, owner, token;
    final Network net;
    final File root;
    volatile boolean cancelled, finished;
    volatile int completed, total, downloaded, reused;

    String count() {
      return completed + "/" + total;
    }

    String result() {
      return t("Tamamlandı · ", "Complete · ")
          + count()
          + t(" · yeni indirme ", " · downloaded ")
          + downloaded
          + t(" · manuel ", " · manual ")
          + reused;
    }

    Run(Context c, String key, Network network) {
      this.c = c;
      k = key;
      owner = Drive.user();
      token = prefs.getString("run/" + k, "");
      net = network;
      root = dir(c, job(k));
    }

    boolean current() {
      return enabled(k)
          && owner.equals(Drive.user())
          && token.equals(prefs.getString("run/" + k, ""));
    }

    boolean valid() {
      return !cancelled && current();
    }

    void check() throws IOException {
      if (!valid()) throw new InterruptedIOException();
      NetworkCapabilities cap =
          c.getSystemService(ConnectivityManager.class).getNetworkCapabilities(net);
      if (net == null
          || cap == null
          || !cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
          || (!prefs.getBoolean("mobile/" + k, false)
              && (!cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                  || cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))))
        throw new IOException();
    }

    void status(String s) {
      main.post(
          () -> {
            if (valid() && !finished) prefs.edit().putString("state/" + k, s).apply();
          });
    }

    JSONObject get(String url) throws Exception {
      check();
      return new JSONObject(Drive.read(Drive.open(c, owner, url, net)));
    }

    Map<String, JSONObject> scan() throws Exception {
      Map<String, JSONObject> rows = new LinkedHashMap<>();
      String folder = k.substring(6);
      JSONObject parent = get(Drive.API + "/" + folder + "?fields=id,trashed,mimeType");
      if (parent.getBoolean("trashed") || !Drive.FOLDER.equals(parent.getString("mimeType")))
        throw new IOException();
      Set<String> pages = new HashSet<>();
      String next = "";
      do {
        if (!pages.add(next)) throw new IOException();
        Uri.Builder b =
            Uri.parse(Drive.API)
                .buildUpon()
                .appendQueryParameter(
                    "q",
                    "'" + folder + "' in parents and trashed=false and mimeType contains 'audio/'")
                .appendQueryParameter(
                    "fields",
                    "incompleteSearch,nextPageToken,files(id,name,size,version,modifiedTime,md5Checksum,capabilities(canDownload))")
                .appendQueryParameter("pageSize", "500");
        if (!next.isEmpty()) b.appendQueryParameter("pageToken", next);
        JSONObject page = get(b.toString());
        if (page.optBoolean("incompleteSearch")) throw new IOException();
        JSONArray files = page.getJSONArray("files");
        for (int i = 0; i < files.length(); i++) {
          JSONObject f = files.getJSONObject(i);
          String id = f.getString("id");
          if (!id.matches("[A-Za-z0-9_-]+")
              || !f.getJSONObject("capabilities").getBoolean("canDownload")
              || rows.put("drive:" + id, f) != null) throw new IOException();
        }
        next = page.optString("nextPageToken");
      } while (!next.isEmpty());
      return rows;
    }

    long free() {
      return root.getUsableSpace();
    }

    InputStream media(String id) throws Exception {
      check();
      HttpURLConnection h =
          Drive.open(c, owner, Drive.API + "/" + id.substring(6) + "?alt=media", net);
      return new FilterInputStream(h.getInputStream()) {
        public void close() throws IOException {
          try {
            super.close();
          } finally {
            h.disconnect();
          }
        }
      };
    }

    String revision(JSONObject f) throws Exception {
      return f.getString("version") + "-" + f.getString("modifiedTime") + "-" + f.getLong("size");
    }

    boolean matches(InputStream stream, JSONObject f) throws Exception {
      try (InputStream in = stream) {
        if (in == null) return false;
        long size = f.getLong("size"), bytes = 0;
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) != -1) {
          if (!valid()) throw new InterruptedIOException();
          if ((bytes += n) > size) return false;
          md.update(buf, 0, n);
        }
        return bytes == size
            && size > 0
            && String.format(Locale.ROOT, "%032x", new java.math.BigInteger(1, md.digest()))
                .equalsIgnoreCase(f.getString("md5Checksum"));
      }
    }

    String manual(String id, JSONObject f) throws Exception {
      if (!owner.equals(prefs.getString(Offline.OWNER + id, ""))
          || !f.optString("md5Checksum").matches("(?i)[0-9a-f]{32}")) return null;
      String locator = prefs.getString(Offline.PREFIX + id, "");
      File privateFile = Offline.file(c, id);
      Uri uri = Storage.copyUri(id);
      if (privateFile == null && uri == null) return null;
      if (privateFile != null && privateFile.length() != f.getLong("size")) return null;
      try {
        if (matches(
            privateFile != null
                ? new FileInputStream(privateFile)
                : c.getContentResolver().openInputStream(uri),
            f)) return locator;
      } catch (IOException | SecurityException unreadable) {
        check();
      }
      return null;
    }

    void transfer(String id, JSONObject f, File dst) throws Exception {
      long length = f.getLong("size");
      if (length <= 0) throw new IOException();
      if (dst.length() == length && (!f.has("md5Checksum") || matches(new FileInputStream(dst), f)))
        return;
      status(t("İndiriliyor · tamamlanan ", "Downloading · completed ") + count());
      if (free() - RESERVE < length) throw new Space();
      File part = new File(root, "incoming.tmp");
      try {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("MD5");
        try (InputStream in = media(id);
            FileOutputStream out = new FileOutputStream(part)) {
          byte[] buf = new byte[65536];
          long total = 0;
          int n;
          while ((n = in.read(buf)) != -1) {
            if (!valid()) throw new InterruptedIOException();
            if (total % 1048576 < n) check();
            if ((total += n) > length) throw new IOException();
            digest.update(buf, 0, n);
            out.write(buf, 0, n);
          }
          if (total != length) throw new IOException();
          out.getFD().sync();
        }
        if (f.has("md5Checksum")
            && !String.format(Locale.ROOT, "%032x", new java.math.BigInteger(1, digest.digest()))
                .equalsIgnoreCase(f.getString("md5Checksum"))) throw new IOException();
        check();
        if (!revision(f)
            .equals(
                revision(
                    get(Drive.API + "/" + id.substring(6) + "?fields=version,modifiedTime,size"))))
          throw new IOException();
        if (!part.renameTo(dst)) throw new IOException();
        downloaded++;
      } finally {
        part.delete();
      }
    }

    void execute() throws Exception {
      check();
      status(t("Taranıyor…", "Scanning…"));
      Map<String, JSONObject> rows = scan();
      if (!root.mkdirs() && !root.isDirectory()) throw new IOException();
      Map<String, String> names = new LinkedHashMap<>(), paths = new HashMap<>();
      for (String id : rows.keySet()) {
        check();
        JSONObject f = rows.get(id);
        String path =
            UUID.nameUUIDFromBytes(
                    (id + "|" + revision(f)).getBytes(java.nio.charset.StandardCharsets.UTF_8))
                + ".audio";
        names.put(id, f.getString("name"));
        paths.put(id, path);
      }
      // Keep completed staging files across scheduler timeouts, but never prune published copies
      // here.
      Set<String> keep = new HashSet<>(paths.values());
      for (String id : prefs.getStringSet("members/" + k, Collections.emptySet()))
        keep.add(prefs.getString("copy/" + id, ""));
      clean(keep);
      total = rows.size();
      completed = downloaded = reused = 0;
      finished = false;
      Map<String, String> borrowed = new HashMap<>();
      for (String id : rows.keySet()) {
        check();
        status(t("Denetleniyor · tamamlanan ", "Checking · completed ") + count());
        String locator = manual(id, rows.get(id));
        if (locator != null) {
          borrowed.put(id, locator);
          paths.put(id, "");
          reused++;
        } else transfer(id, rows.get(id), new File(root, paths.get(id)));
        completed++;
      }
      check();
      FutureTask<Boolean> publish =
          new FutureTask<>(
              () -> {
                if (!valid()) return false;
                for (Map.Entry<String, String> ref : borrowed.entrySet()) {
                  if (!ref.getValue().equals(prefs.getString(Offline.PREFIX + ref.getKey(), ""))
                      || !owner.equals(prefs.getString(Offline.OWNER + ref.getKey(), "")))
                    throw new IOException();
                }
                SharedPreferences.Editor e = prefs.edit();
                for (String id : prefs.getStringSet("members/" + k, Collections.emptySet()))
                  if (!paths.containsKey(id)) {
                    forget(e, k, id);
                    if (k.equals(Catalog.parents.get(id)) && !Offline.has(id)) {
                      Catalog.parents.remove(id);
                      List<String> order = Catalog.layout.get(k);
                      if (order != null) order.remove(id);
                    }
                  }
                for (String id : rows.keySet()) {

                  e.putString("source/" + id, k)
                      .putString("copy/" + id, paths.get(id))
                      .putLong("bytes/" + id, rows.get(id).getLong("size"))
                      .putLong(
                          "verifiedTime/" + id,
                          borrowed.containsKey(id)
                              ? 0
                              : new File(root, paths.get(id)).lastModified());
                }
                e.putStringSet("members/" + k, new HashSet<>(paths.keySet()))
                    .putLong("last/" + k, System.currentTimeMillis())
                    .putString("state/" + k, result())
                    .apply();
                o.titles.putAll(names);
                Catalog.attach(k, Catalog.folders.getOrDefault(k, "Drive"), names.keySet());
                save(true);
                finished = true;
                return true;
              });
      if (Looper.myLooper() == Looper.getMainLooper()) publish.run();
      else main.post(publish);
      if (publish.get() && prefs.edit().commit()) {

        clean(new HashSet<>(paths.values()));
      }
    }

    void clean(Set<String> keep) {
      File[] files = root.listFiles();
      if (files != null)
        for (File f : files) if (valid() && !keep.contains(f.getName())) f.delete();
    }
  }
}
