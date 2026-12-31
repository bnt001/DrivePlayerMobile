package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.accounts.*;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import com.google.android.gms.auth.api.identity.*;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Tasks;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.*;

final class Drive {
  static final String SCOPE = "https://www.googleapis.com/auth/drive.readonly";
  static final String API = "https://www.googleapis.com/drive/v3/files";
  static final List<Scope> scopes = Collections.singletonList(new Scope(SCOPE));
  static final int CHOOSE = 210, CONSENT = 211;
  static final String FOLDER = "application/vnd.google-apps.folder";
  final Main m;
  String pending;
  AlertDialog checking;

  boolean checkingPermission() {
    return checking != null && checking.isShowing();
  }

  void interrupted() {
    explain(
        t(
            "Google izin kontrolü kesildi. Tekrar dene.",
            "Google authorization was interrupted. Please retry."));
  }

  static String diagnosis(Throwable error, String step) {
    return describe(error) + "\n" + t("Adım", "Step") + " · " + step;
  }

  Drive(Main activity) {
    m = activity;
  }

  static String user() {
    return prefs.getString("account", "");
  }

  static Account account(String name) {
    return new Account(name, "com.google");
  }

  static AuthorizationRequest request(String name) {
    return AuthorizationRequest.builder()
        .setOptOutIncludingGrantedScopes(true)
        .setAccount(account(name))
        .setRequestedScopes(scopes)
        .build();
  }

  void connect() {
    if (!user().isEmpty()) {
      authorize(user());
      return;
    }
    new Sheet(m)
        .setTitle("Google Drive")
        .setMessage(
            t(
                "Google, tüm Drive dosyalarını okuma ve indirme izni isteyecek. Uygulama yalnızca"
                    + " gezdiğin klasörleri listeler ve çaldığın sesleri ayarlanabilir önbellekte"
                    + " geçici olarak tutar. Yazma izni istemez.",
                "Google will ask to view and download all Drive files. The app only lists folders"
                    + " you browse and temporarily retains played audio in an adjustable cache. No"
                    + " write access."))
        .setPositiveButton(
            t("Hesap seç", "Choose account"),
            (d, i) -> {
              try {
                m.startActivityForResult(
                    AccountManager.newChooseAccountIntent(
                        null, null, new String[] {"com.google"}, null, null, null, null),
                    CHOOSE);
              } catch (Exception e) {
                explain(describe(e));
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  static final String setup = "https://github.com/bnt001/DrivePlayerMobile/blob/main/docs/DRIVE.md";

  static class Problem extends IOException {
    final String detail;

    Problem(String safe) {
      detail = safe;
    }
  }

  static String oauth() {
    return t(
        "Drive erişimi bu hesap için henüz hazır olmayabilir. Uygulama yayıncısının OAuth"
            + " ayarlarını ve test erişimini kontrol etmesi gerekir.",
        "Drive may not be available for this account yet. The publisher must check Google"
            + " registration and test access.");
  }

  static String scope() {
    return t(
        "Drive okuma izni eksik. Tekrar dene ve Google izin ekranında okuma erişimini onayla.",
        "Drive read permission is missing. Retry and approve read access on Google's consent"
            + " screen.");
  }

  static String status(int code) {
    String hint;
    switch (code) {
      case 8:
        hint =
            t(
                "Google yetkilendirmesinde iç hata (INTERNAL_ERROR). Tekrar dene. Ağını ve Google"
                    + " Play Hizmetleri güncellemelerini kontrol et. Sürerse yayıncıya Google 8"
                    + " kodunu bildir. Drive test aşamasında.",
                "Google authorization returned INTERNAL_ERROR. Retry, check your network and Play"
                    + " services updates. If it persists, report Google 8 to the publisher."
                    + " Drive access is in testing.");
        break;
      case 10:
      case 12500:
        hint = oauth();
        break;
      case 7:
      case 15:
        hint = t("Ağı kontrol edip tekrar dene.", "Check your network and retry.");
        break;
      case 16:
      case 12501:
        hint = t("Google izin işlemi iptal edildi.", "Google authorization was cancelled.");
        break;
      case 4:
        hint = t("Google hesabını yeniden seç.", "Select your Google account again.");
        break;
      case 5:
      case 6:
        hint =
            t(
                "İzin verdiğin hesabı seç veya yayıncıdan test erişimi iste.",
                "Choose the authorized account or ask the publisher for test access.");
        break;
      default:
        hint =
            t(
                "Play Hizmetleri’ni kontrol et. Sorun sürerse hata kodunu yayıncıya bildir.",
                "Check Play services. If this persists, send the code to the publisher.");
    }
    return "Google " + code + " · " + hint;
  }

  static String describe(Throwable e) {
    if (e instanceof java.util.concurrent.ExecutionException && e.getCause() != null)
      e = e.getCause();
    if (e instanceof Problem) return ((Problem) e).detail;
    if (e instanceof com.google.android.gms.common.api.ApiException)
      return status(((com.google.android.gms.common.api.ApiException) e).getStatusCode());
    if (e instanceof Expired)
      return t(
          "Oturum yenilenemedi. Google Drive'a tekrar bağlan.",
          "Session expired. Reconnect Google Drive.");
    if (e instanceof java.net.SocketTimeoutException
        || e instanceof UnknownHostException
        || e instanceof java.util.concurrent.TimeoutException)
      return t(
          "Bağlantı zaman aşımı. İnterneti kontrol et.",
          "Connection timed out. Check your network.");
    return t(
        "İşlem tamamlanamadı. Bağlantı ve Play Hizmetleri'ni kontrol et.",
        "Request failed. Check network and Play services.");
  }

  static String apiError(int code, String reason) {
    String hint;
    if (reason.contains("accessNotConfigured") || reason.contains("SERVICE_DISABLED"))
      hint =
          t(
              "Drive API kapalı. Yayıncı hizmeti etkinleştirmeli.",
              "The publisher must enable Google Drive API.");
    else if (reason.contains("insufficientPermissions")
        || reason.contains("ACCESS_TOKEN_SCOPE_INSUFFICIENT")) hint = scope();
    else if (code == 401)
      hint = t("Yetki süresi doldu. Tekrar bağlan.", "Authorization expired. Reconnect.");
    else if (code == 429 || reason.contains("rateLimit") || reason.contains("RateLimit"))
      hint = t("İstek sınırı doldu. Daha sonra dene.", "Request limit reached. Retry later.");
    else if (reason.contains("storageQuotaExceeded"))
      hint = t("Drive depolama alanı dolu.", "Drive storage is full.");
    else if (reason.contains("appNotAuthorizedToFile"))
      hint =
          t(
              "Uygulamaya klasör izni verilmedi. Google seçicisinde hedef klasörün kendisini seç.",
              "App access missing. Select the target folder itself in Google Picker.");
    else if (reason.contains("insufficientFilePermissions"))
      hint =
          t("Klasör sahibinden düzenleme izni iste.", "Ask the folder owner for editing access.");
    else if (code == 403)
      hint =
          t(
              "Erişim reddedildi. Dosyaya erişebilen hesabı seç veya yayıncıdan yardım al.",
              "Access denied. Use an account with access to this file or contact the publisher.");
    else if (code == 404)
      hint =
          t(
              "Öğe yok veya erişim kaldırıldı. Klasörü yeniden aç.",
              "Item missing or unavailable. Reopen the folder.");
    else hint = t("Drive isteği başarısız. Tekrar dene.", "Drive request failed. Retry.");
    return "Drive API · HTTP " + code + "\n" + hint;
  }

  boolean alive() {
    return !m.isDestroyed() && !m.isFinishing();
  }

  void explain(String message) {
    pending = null;
    if (!alive()) return;
    new Sheet(m)
        .setTitle("Google Drive")
        .setMessage(
            message
                + "\n\n"
                + t(
                    "Kendi Google Cloud projen gerekmez. Yerel dosyaları hesap olmadan"
                        + " çalabilirsin.",
                    "No personal Google Cloud project is needed. Local files work without an"
                        + " account."))
        .setPositiveButton(t("Tekrar dene", "Retry"), (d, i) -> connect())
        .setNegativeButton(t("Kapat", "Close"), null)
        .setNeutralButton(
            t("Yardım", "Help"),
            (d, i) -> {
              try {
                m.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(setup)));
              } catch (ActivityNotFoundException e) {
                Toast.makeText(m, setup, Toast.LENGTH_LONG).show();
              }
            })
        .show();
  }

  void authorize(String name) {
    pending = name;
    AlertDialog progress =
        new Sheet(m)
            .setTitle("Google Drive")
            .setMessage(t("Google izni kontrol ediliyor…", "Checking Google authorization…"))
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    checking = progress;
    Runnable timeout =
        () -> {
          if (alive() && progress.isShowing()) {
            progress.dismiss();
            explain(describe(new java.util.concurrent.TimeoutException()));
          }
        };
    m.handler.postDelayed(timeout, 30000);
    progress.setOnDismissListener(
        d -> {
          m.handler.removeCallbacks(timeout);
          if (checking == progress) checking = null;
        });
    try {
      Identity.getAuthorizationClient(m)
          .authorize(request(name))
          .addOnCompleteListener(
              task -> {
                if (!alive() || !progress.isShowing()) return;
                progress.dismiss();
                if (task.isCanceled()) {
                  explain(status(16));
                  return;
                }
                if (!task.isSuccessful()) {
                  explain(diagnosis(task.getException(), "AUTH"));
                  return;
                }
                try {
                  AuthorizationResult r = task.getResult();
                  if (r.hasResolution())
                    m.startIntentSenderForResult(
                        r.getPendingIntent().getIntentSender(), CONSENT, null, 0, 0, 0);
                  else authorized(r);
                } catch (Exception e) {
                  explain(describe(e));
                }
              });
    } catch (Exception e) {
      progress.dismiss();
      explain(diagnosis(e, "AUTH"));
    }
  }

  void result(int code, int result, Intent data) {
    try {
      if (code == CONSENT && data != null) {
        AuthorizationResult r =
            Identity.getAuthorizationClient(m).getAuthorizationResultFromIntent(data);
        if (result == Activity.RESULT_OK) {
          authorized(r);
          return;
        }
      }
      if (result != Activity.RESULT_OK) {
        explain(
            code == CHOOSE
                ? t("Hesap seçimi iptal edildi.", "Account selection cancelled.")
                : t("İzin ekranı tamamlanmadan kapandı. ", "Consent closed before completion. ")
                    + oauth());
        return;
      }
      if (data == null) {
        explain(t("Google boş yanıt döndürdü. ", "Google returned no result. ") + oauth());
        return;
      }
      String name = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
      String type = data.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE);
      if (name == null || name.isEmpty() || (type != null && !type.equals("com.google"))) {
        explain(status(4));
        return;
      }
      authorize(name);
    } catch (Exception e) {
      explain(diagnosis(e, code == CONSENT ? "CONSENT" : "ACCOUNT"));
    }
  }

  void authorized(AuthorizationResult r) {
    if (pending == null || r == null) {
      explain(status(4));
      return;
    }
    if (r.getGrantedScopes() == null || !r.getGrantedScopes().contains(SCOPE)) {
      explain(scope());
      return;
    }
    if (r.getAccessToken() == null || r.getAccessToken().isEmpty()) {
      explain(oauth());
      return;
    }
    if (!pending.equals(user())) FolderSync.clear(m);
    if (!pending.equals(user())) DriveCache.clear(m);
    prefs.edit().putString("account", pending).apply();
    pending = null;
    browse("root", t("Drive'ım", "My Drive"), null);
  }

  void disconnect() {
    String old = user();
    if (old.isEmpty()) return;
    new Sheet(m)
        .setTitle(t("Drive bağlantısını kes?", "Disconnect Drive?"))
        .setMessage(
            t(
                "Drive kayıtları ve özel kopyalar kaldırılır. Seçtiğin klasördeki dosyalar"
                    + " korunur.",
                "Remove Drive entries and private copies. Originals and copies in chosen folders"
                    + " stay."))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(
            t("Bağlantıyı kes", "Disconnect"),
            (dialog, index) -> {
              if (o.current.startsWith("drive:")) {
                m.stopService(new Intent(m, Audio.class));
                o.current = "";
              }
              FolderSync.clear(m);
              Offline.clear(m, true);
              prefs.edit().remove("account").apply();
              DriveCache.clear(m);
              o.titles.keySet().removeIf(k -> k.startsWith("drive:"));
              o.queue.removeIf(k -> k.startsWith("drive:"));
              o.stars.removeIf(k -> k.startsWith("drive:"));
              o.history.clear();
              o.refill();
              save(true);
              Identity.getAuthorizationClient(m)
                  .revokeAccess(
                      RevokeAccessRequest.builder()
                          .setAccount(account(old))
                          .setScopes(scopes)
                          .build())
                  .addOnFailureListener(
                      e ->
                          Toast.makeText(
                                  m,
                                  t(
                                      "Yerel bağlantı kesildi. Google hesabından izni de kaldır.",
                                      "Disconnected locally. Revoke permission in your Google"
                                          + " account."),
                                  1)
                              .show());
            })
        .show();
  }

  static class Expired extends IOException {}

  static HttpURLConnection open(Context c, String name, String url) throws Exception {
    return open(c, name, url, null);
  }

  static HttpURLConnection open(Context c, String name, String url, android.net.Network net)
      throws Exception {
    if (name.isEmpty() || !name.equals(user())) throw new Expired();
    AuthorizationClient client = Identity.getAuthorizationClient(c);
    for (int attempt = 0; attempt < 2; attempt++) {
      AuthorizationResult auth = Tasks.await(client.authorize(request(name)), 30, TimeUnit.SECONDS);
      String token = auth.getAccessToken();
      if (token == null || auth.hasResolution() || !name.equals(user())) throw new Expired();
      if (auth.getGrantedScopes() == null || !auth.getGrantedScopes().contains(SCOPE))
        throw new Problem(scope());
      if (!url.startsWith(API)) throw new SecurityException();
      HttpURLConnection h =
          (HttpURLConnection)
              (net == null ? new URL(url).openConnection() : net.openConnection(new URL(url)));
      h.setInstanceFollowRedirects(false);
      h.setConnectTimeout(15000);
      h.setReadTimeout(30000);
      h.setRequestProperty("Authorization", "Bearer " + token);
      int status = h.getResponseCode();
      if (status == 200) return h;
      String reason = "";
      try (InputStream error = h.getErrorStream()) {
        if (error != null) {
          ByteArrayOutputStream bytes = new ByteArrayOutputStream();
          byte[] buf = new byte[2048];
          int n;
          while (bytes.size() < 16384 && (n = error.read(buf)) != -1) bytes.write(buf, 0, n);
          reason = bytes.toString("UTF-8");
        }
      } catch (IOException ignored) {
      } finally {
        h.disconnect();
      }
      if (status != 401 || attempt == 1) throw new Problem(apiError(status, reason));
      Tasks.await(
          client.clearToken(ClearTokenRequest.builder().setToken(token).build()),
          15,
          TimeUnit.SECONDS);
    }
    throw new Expired();
  }

  static String read(HttpURLConnection h) throws Exception {
    try (BufferedReader reader =
        new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"))) {
      StringBuilder b = new StringBuilder();
      char[] buf = new char[8192];
      int n;
      while ((n = reader.read(buf)) != -1) {
        b.append(buf, 0, n);
        if (b.length() > 4000000) throw new IOException();
      }
      return b.toString();
    } finally {
      h.disconnect();
    }
  }

  static class Page {
    List<String> labels = new ArrayList<>(), ids = new ArrayList<>();
    Map<String, String> tracks = new LinkedHashMap<>();

    void parse(JSONArray files) throws JSONException {
      for (int i = 0; i < files.length(); i++) {
        JSONObject f = files.getJSONObject(i);
        String mime = f.getString("mimeType"), name = f.getString("name"), id = f.getString("id");
        if (!id.matches("[A-Za-z0-9_-]+")) continue;
        if (FOLDER.equals(mime)) {
          labels.add("▸  " + name);
          ids.add(id);
        } else if (mime.startsWith("audio/")
            && f.optJSONObject("capabilities") != null
            && f.getJSONObject("capabilities").optBoolean("canDownload")) {
          labels.add("♫  " + Catalog.display(name));
          ids.add("drive:" + id);
          tracks.put("drive:" + id, name);
        }
      }
    }
  }

  Page loadPage(String name, String folder, java.util.concurrent.atomic.AtomicBoolean cancelled)
      throws Exception {
    Page page = new Page();
    String cursor = "";
    do {
      if (cancelled.get() || !name.equals(user())) throw new InterruptedIOException();
      Uri.Builder b =
          Uri.parse(API)
              .buildUpon()
              .appendQueryParameter(
                  "q",
                  "'"
                      + folder
                      + "' in parents and trashed=false and (mimeType='"
                      + FOLDER
                      + "' or mimeType contains 'audio/')")
              .appendQueryParameter(
                  "fields", "nextPageToken,files(id,name,mimeType,capabilities(canDownload))")
              .appendQueryParameter("pageSize", "500")
              .appendQueryParameter("orderBy", "name_natural");
      if (!cursor.isEmpty()) b.appendQueryParameter("pageToken", cursor);
      JSONObject obj =
          new JSONObject(read(open(m.getApplicationContext(), name, b.build().toString())));
      page.parse(obj.getJSONArray("files"));
      cursor = obj.optString("nextPageToken", "");
    } while (!cursor.isEmpty());
    return page;
  }

  void browse(String folder, String title, Runnable parent) {
    String name = user();
    AlertDialog loading =
        new Sheet(m)
            .setTitle(title)
            .setMessage(t("Klasörler ve ses dosyaları aranıyor…", "Looking for folders and audio…"))
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    java.util.concurrent.atomic.AtomicBoolean cancelled =
        new java.util.concurrent.atomic.AtomicBoolean();
    loading.setOnDismissListener(d -> cancelled.set(true));
    worker.execute(
        () -> {
          try {
            Page page = loadPage(name, folder, cancelled);
            m.runOnUiThread(
                () -> {
                  if (m.isDestroyed() || !loading.isShowing() || !user().equals(name)) return;
                  loading.dismiss();
                  showPage(folder, title, parent, page);
                });
          } catch (Exception ex) {
            m.runOnUiThread(
                () -> {
                  if (!m.isDestroyed() && loading.isShowing()) {
                    loading.dismiss();
                    explain(diagnosis(ex, "BROWSE"));
                  }
                });
          }
        });
  }

  void showPage(String folder, String title, Runnable parent, Page page) {
    AlertDialog.Builder dialog =
        new Sheet(m)
            .setTitle(title + " · " + page.tracks.size())
            .setNegativeButton(android.R.string.cancel, null);
    if (parent != null) dialog.setNeutralButton(t("↑ Üst", "↑ Up"), (d, i) -> parent.run());
    ArrayList<String> entries = new ArrayList<>(page.labels);
    entries.add(0, t("☑  Birden çok klasör seç", "☑  Select multiple folders"));
    if (page.ids.isEmpty()) entries.add(t("Çalınabilir dosya yok", "No playable files"));
    dialog.setItems(
        entries.toArray(new String[0]),
        (d, i) -> {
          if (i == 0) {
            new FolderPicker(this).show(folder, title, page);
            return;
          }
          i--;
          if (i >= page.ids.size()) return;
          String key = page.ids.get(i);
          if (key.startsWith("drive:")) {
            Catalog.attach("drive:" + folder, title, Collections.singleton(key));
            insert(Collections.singletonMap(key, page.tracks.get(key)));
            m.command("open", key);
          } else browse(key, page.labels.get(i).substring(3), () -> browse(folder, title, parent));
        });
    if (!page.tracks.isEmpty())
      dialog.setPositiveButton(
          t("Tümünü ekle", "Add all"),
          (d, i) -> {
            Catalog.attach("drive:" + folder, title, page.tracks.keySet());
            insert(page.tracks);
          });
    if (!page.tracks.isEmpty())
      dialog.setNegativeButton(
          t("İndir", "Download"),
          (d, i) -> {
            Catalog.attach("drive:" + folder, title, page.tracks.keySet());
            insert(page.tracks);
            Offline.start(m, new ArrayList<>(page.tracks.keySet()));
          });
    dialog.show();
  }

  void insert(Map<String, String> tracks) {
    m.tab = 0;
    m.search.setText("");
    int before = o.titles.size();
    o.titles.putAll(tracks);
    int count = o.titles.size() - before;
    Toast.makeText(
            m,
            count == 0
                ? t("Zaten kitaplıkta", "Already in library")
                : count + t(" parça eklendi", " tracks added"),
            Toast.LENGTH_SHORT)
        .show();
    o.refill();
    save(true);
  }

  interface PlaybackSource {
    HttpURLConnection open(Context context, String account, String url) throws Exception;
  }

  static void play(Audio service, android.media.MediaPlayer p, String key) throws Exception {
    play(service, p, key, Drive::open);
  }

  static void play(Audio service, android.media.MediaPlayer p, String key, PlaybackSource source)
      throws Exception {
    String name = user();
    if (name.isEmpty()) throw new Expired();
    long started = DriveCache.generation();
    ParcelFileDescriptor cached = DriveCache.open(service, name, key);
    if (cached != null) {
      long length = cached.getStatSize();
      if (length > 0 && service.accepts(p) && name.equals(user())) {
        service.prepare(p, cached, 0, length);
        return;
      }
      cached.close();
      if (!service.accepts(p) || !name.equals(user())) return;
      DriveCache.remove(service, name, key);
    }
    HttpURLConnection h =
        source.open(service, name, API + "/" + Uri.encode(key.substring(6)) + "?alt=media");
    File file = null;
    try {
      file = File.createTempFile("drive", ".tmp", service.getCacheDir());
      long expected = h.getContentLengthLong(), size = 0;
      try (InputStream stream = h.getInputStream();
          FileOutputStream out = new FileOutputStream(file)) {
        byte[] buf = new byte[65536];
        int n;
        while ((n = stream.read(buf)) != -1) {
          if (!service.accepts(p) || !name.equals(user())) return;
          if ((size += n) > 268435456L)
            throw new Problem(t("Parça 256 MiB sınırını aşıyor.", "Track exceeds 256 MiB."));
          out.write(buf, 0, n);
        }
      }
      if (!service.accepts(p) || !name.equals(user())) return;
      if (size == 0 || (expected >= 0 && expected != size)) throw new EOFException();
      ParcelFileDescriptor fd =
          ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
      DriveCache.retain(service, name, key, file, started);
      service.prepare(p, fd, 0, size);
    } finally {
      h.disconnect();
      if (file != null) file.delete();
    }
  }
}
