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
    new AlertDialog.Builder(m)
        .setTitle("Google Drive")
        .setMessage(
            t(
                "Google, tüm Drive dosyalarını okuma ve indirme izni isteyecek. Uygulama yalnızca"
                    + " gezdiğin klasörleri listeler ve seçtiğin sesleri çalmak için geçici olarak"
                    + " alır. Yazma izni istemez.",
                "Google will ask to view and download all Drive files. The app only lists folders"
                    + " you browse and temporarily fetches selected audio for playback. No write"
                    + " access."))
        .setPositiveButton(
            t("Hesap seç", "Choose account"),
            (d, i) -> {
              try {
                m.startActivityForResult(
                    AccountManager.newChooseAccountIntent(
                        null, null, new String[] {"com.google"}, null, null, null, null),
                    CHOOSE);
              } catch (Exception e) {
                authError();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  void authError() {
    if (!m.isDestroyed() && !m.isFinishing())
      new AlertDialog.Builder(m)
          .setTitle("Google Drive")
          .setMessage(
              t(
                  "Bağlantı kurulamadı. Play Hizmetleri, Drive API, Android OAuth istemcisi ve test"
                      + " hesabını kontrol et.",
                  "Connection failed. Check Play services, Drive API, Android OAuth client and test"
                      + " account."))
          .setPositiveButton(android.R.string.ok, null)
          .show();
  }

  void authorize(String name) {
    pending = name;
    Identity.getAuthorizationClient(m)
        .authorize(request(name))
        .addOnSuccessListener(
            m,
            r -> {
              try {
                if (r.hasResolution())
                  m.startIntentSenderForResult(
                      r.getPendingIntent().getIntentSender(), CONSENT, null, 0, 0, 0);
                else authorized(r);
              } catch (Exception e) {
                authError();
              }
            })
        .addOnFailureListener(m, e -> authError());
  }

  void result(int code, Intent data) {
    try {
      if (code == CHOOSE) {
        String name = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
        if (name == null || name.isEmpty()) throw new IllegalArgumentException();
        authorize(name);
      } else authorized(Identity.getAuthorizationClient(m).getAuthorizationResultFromIntent(data));
    } catch (Exception e) {
      authError();
    }
  }

  void authorized(AuthorizationResult r) {
    if (pending == null || r.getAccessToken() == null || !r.getGrantedScopes().contains(SCOPE)) {
      authError();
      return;
    }
    prefs.edit().putString("account", pending).apply();
    browse("root", "Drive", null);
  }

  void disconnect() {
    String old = user();
    if (old.isEmpty()) return;
    new AlertDialog.Builder(m)
        .setTitle(t("Drive bağlantısını kes?", "Disconnect Drive?"))
        .setMessage(
            t(
                "Drive parçaları kitaplıktan çıkarılır. Drive dosyaları korunur.",
                "Remove Drive entries from the library. Files on Drive stay intact."))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(
            t("Bağlantıyı kes", "Disconnect"),
            (dialog, index) -> {
              if (o.current.startsWith("drive:")) {
                m.stopService(new Intent(m, Audio.class));
                o.current = "";
              }
              prefs.edit().remove("account").apply();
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
    if (name.isEmpty() || !name.equals(user())) throw new Expired();
    AuthorizationClient client = Identity.getAuthorizationClient(c);
    for (int attempt = 0; attempt < 2; attempt++) {
      AuthorizationResult auth = Tasks.await(client.authorize(request(name)), 30, TimeUnit.SECONDS);
      String token = auth.getAccessToken();
      if (token == null || auth.hasResolution() || !name.equals(user())) throw new Expired();
      HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
      h.setInstanceFollowRedirects(false);
      h.setConnectTimeout(15000);
      h.setReadTimeout(30000);
      h.setRequestProperty("Authorization", "Bearer " + token);
      int status = h.getResponseCode();
      if (status == 200) return h;
      h.disconnect();
      if (status != 401) throw new IOException();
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
          labels.add("♫  " + name);
          ids.add("drive:" + id);
          tracks.put("drive:" + id, name);
        }
      }
    }
  }

  void browse(String folder, String title, Runnable parent) {
    String name = user();
    AlertDialog loading =
        new AlertDialog.Builder(m)
            .setTitle(title)
            .setView(new ProgressBar(m))
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    java.util.concurrent.atomic.AtomicBoolean cancelled =
        new java.util.concurrent.atomic.AtomicBoolean();
    loading.setOnDismissListener(d -> cancelled.set(true));
    worker.execute(
        () -> {
          try {
            Page page = new Page();
            String cursor = "";
            do {
              if (cancelled.get()) return;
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
                          "fields",
                          "nextPageToken,files(id,name,mimeType,capabilities(canDownload))")
                      .appendQueryParameter("pageSize", "500")
                      .appendQueryParameter("orderBy", "name_natural");
              if (!cursor.isEmpty()) b.appendQueryParameter("pageToken", cursor);
              JSONObject obj =
                  new JSONObject(read(open(m.getApplicationContext(), name, b.build().toString())));
              page.parse(obj.getJSONArray("files"));
              cursor = obj.optString("nextPageToken", "");
            } while (!cursor.isEmpty());
            m.runOnUiThread(
                () -> {
                  if (m.isDestroyed() || !loading.isShowing() || !user().equals(name)) return;
                  loading.dismiss();
                  AlertDialog.Builder dialog =
                      new AlertDialog.Builder(m)
                          .setTitle(title + " · " + page.tracks.size())
                          .setNegativeButton(android.R.string.cancel, null);
                  if (parent != null) dialog.setNeutralButton("↑", (d, i) -> parent.run());
                  if (page.ids.isEmpty())
                    dialog.setMessage(
                        t("Klasör veya ses bulunamadı.", "No folders or audio found."));
                  else
                    dialog.setItems(
                        page.labels.toArray(new String[0]),
                        (d, i) -> {
                          String key = page.ids.get(i);
                          if (key.startsWith("drive:")) {
                            insert(Collections.singletonMap(key, page.tracks.get(key)));
                            m.command("open", key);
                          } else
                            browse(
                                key,
                                page.labels.get(i).substring(3),
                                () -> browse(folder, title, parent));
                        });
                  if (!page.tracks.isEmpty())
                    dialog.setPositiveButton(
                        t("Tümünü ekle", "Add all"), (d, i) -> insert(page.tracks));
                  dialog.show();
                });
          } catch (Exception ex) {
            m.runOnUiThread(
                () -> {
                  if (!m.isDestroyed() && loading.isShowing()) {
                    loading.dismiss();
                    authError();
                  }
                });
          }
        });
  }

  void insert(Map<String, String> tracks) {
    m.tab = 0;
    m.search.setText("");
    o.titles.putAll(tracks);
    o.refill();
    save(true);
  }

  static void play(Audio service, android.media.MediaPlayer p, String key) throws Exception {
    String name = user();
    HttpURLConnection h =
        open(service, name, API + "/" + Uri.encode(key.substring(6)) + "?alt=media");
    File file = File.createTempFile("drive", ".tmp", service.getCacheDir());
    try (InputStream stream = h.getInputStream();
        FileOutputStream out = new FileOutputStream(file)) {
      byte[] buf = new byte[65536];
      long size = 0;
      int n;
      while ((n = stream.read(buf)) != -1) {
        if (p != service.player || !name.equals(user())) return;
        if ((size += n) > 268435456L) throw new IOException();
        out.write(buf, 0, n);
      }
      if (!name.equals(user()) || size == 0) throw new IOException();
      service.prepare(
          p, ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), 0, size);
    } finally {
      h.disconnect();
      file.delete();
    }
  }
}
