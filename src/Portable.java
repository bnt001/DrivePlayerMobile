package io.github.bnt001.driveplayermobile;

import static android.provider.DocumentsContract.*;
import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import com.google.android.gms.auth.api.identity.*;
import com.google.android.gms.common.api.Scope;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class Portable {
  static final int TREE = 433, WRITE = 434;
  final Main m;
  final String owner = Drive.user(), folder;
  final List<String> ids;
  final List<String> names = new ArrayList<>();
  final int generation = Offline.epoch.get();
  volatile boolean cancelled;
  AlertDialog dialog;
  Uri directory;
  String remote;

  Portable(Main m, String list, List<String> tracks) {
    this.m = m;
    ids = new ArrayList<>(tracks);
    folder = "Drive Player " + safe(list) + " " + UUID.randomUUID().toString().substring(0, 12);
    for (String id : ids) names.add(filename(names.size() + 1, o.titles.get(id)));
  }

  static String safe(String raw) {
    String clean = raw == null ? "" : raw.replaceAll("[^\\p{L}\\p{N}_ -]", "_").trim();
    if (clean.isEmpty()) return "Track";
    return clean.substring(
        0, clean.offsetByCodePoints(0, Math.min(44, clean.codePointCount(0, clean.length()))));
  }

  static String filename(int n, String raw) {
    String title = Catalog.display(raw);
    String suffix =
        raw != null && title.length() < raw.length() && Catalog.AUDIO.matcher(raw).find()
            ? raw.substring(raw.lastIndexOf('.'))
            : "";
    return String.format(Locale.ROOT, "%03d - ", n) + safe(title) + suffix;
  }

  void choose() {
    AlertDialog.Builder b =
        new Sheet(m)
            .setTitle(folder)
            .setMessage(
                t(
                    "Ses dosyalarını ve M3U8 listesini yeni bir klasöre kopyala. Paylaşılan"
                        + " konumlardaki kopyaları başkaları görebilir.",
                    "Copy audio and M3U8 into a new folder. Others may see copies in shared"
                        + " locations."))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(
                t("Klasör seç", "Choose folder"),
                (d, i) -> {
                  try {
                    m.shelf.pending = this;
                    m.startActivityForResult(
                        new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                            .addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION),
                        TREE);
                  } catch (Exception e) {
                    fail();
                  }
                });
    if (!owner.isEmpty()) b.setNeutralButton("Google Drive", (d, i) -> confirm());
    b.show();
  }

  void confirm() {
    new Sheet(m)
        .setTitle(owner)
        .setMessage(
            t(
                "Parçalar ve liste Drive’ım altında yeni bir klasöre yüklenecek. drive.file izni"
                    + " uygulamayla oluşturulan veya paylaşılan dosyaları düzenlemeye izin verir."
                    + " Drive test aşamasında.",
                "Upload audio and playlist to a new My Drive folder. drive.file allows editing"
                    + " files created by or shared with this app. Drive access is"
                    + " in testing."))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(
            t("Yükle", "Upload"),
            (d, i) -> {
              try {
                AuthorizationRequest req =
                    AuthorizationRequest.builder()
                        .setAccount(Drive.account(owner))
                        .setOptOutIncludingGrantedScopes(true)
                        .setRequestedScopes(Collections.singletonList(new Scope(FolderEdit.WRITE)))
                        .build();
                Identity.getAuthorizationClient(m)
                    .authorize(req)
                    .addOnSuccessListener(
                        m,
                        r -> {
                          try {
                            if (!r.hasResolution()) authorized(r);
                            else {
                              m.shelf.pending = this;
                              m.startIntentSenderForResult(
                                  r.getPendingIntent().getIntentSender(), WRITE, null, 0, 0, 0);
                            }
                          } catch (Exception e) {
                            fail();
                          }
                        })
                    .addOnFailureListener(m, e -> fail());
              } catch (Exception e) {
                fail();
              }
            })
        .show();
  }

  void fail() {
    if (m.shelf.pending == this) m.shelf.pending = null;
    m.shelf.toast(
        t(
            "Aktarım başlamadı. Hedefi veya izni kontrol et.",
            "Export did not start. Check destination or permission."));
  }

  void result(int request, Intent data) {
    try {
      if (request == WRITE)
        authorized(Identity.getAuthorizationClient(m).getAuthorizationResultFromIntent(data));
      else {
        Uri tree = data.getData();
        if (tree == null || !"content".equals(tree.getScheme()) || !isTreeUri(tree))
          throw new IOException();
        directory = buildDocumentUriUsingTree(tree, getTreeDocumentId(tree));
        start(null);
      }
    } catch (Exception e) {
      fail();
    }
  }

  void authorized(AuthorizationResult a) {
    if (owner.isEmpty()
        || !owner.equals(Drive.user())
        || a.getAccessToken() == null
        || a.getGrantedScopes() == null
        || !a.getGrantedScopes().contains(FolderEdit.WRITE)) {
      fail();
      return;
    }
    start(a.getAccessToken());
  }

  void check() throws IOException {
    if (cancelled
        || m.isDestroyed()
        || m.isFinishing()
        || generation != Offline.epoch.get()
        || !owner.equals(Drive.user())) throw new InterruptedIOException();
  }

  void start(String token) {
    dialog =
        new Sheet(m)
            .setTitle(t("Dışa aktarılıyor", "Exporting"))
            .setMessage(folder)
            .setNegativeButton(android.R.string.cancel, (d, i) -> cancelled = true)
            .setOnCancelListener(d -> cancelled = true)
            .show();
    Offline.jobs.execute(
        () -> {
          boolean ok = false;
          try {
            export(token);
            check();
            ok = true;
          } catch (Exception ignored) {
          }
          boolean done = ok;
          m.runOnUiThread(
              () -> {
                if (m.isDestroyed()) return;
                dialog.dismiss();
                m.shelf.toast(
                    (done && !cancelled
                            ? t("Aktarıldı", "Exported")
                            : cancelled
                                ? t(
                                    "İptal edildi. Kısmi dosyalar kalabilir",
                                    "Cancelled. Partial files may remain")
                                : t(
                                    "Tamamlanamadı. Alanı ve izinleri kontrol et. Kısmi dosyalar"
                                        + " kalabilir",
                                    "Incomplete. Check space and permissions. Partial files may"
                                        + " remain"))
                        + "\n"
                        + folder);
              });
        });
  }

  void export(String token) throws Exception {
    check();
    if (token == null) directory = create(directory, Document.MIME_TYPE_DIR, folder);
    else remote = upload(token, folder, Drive.FOLDER, null, 0);
    StringBuilder list = new StringBuilder("#EXTM3U\n");
    for (int i = 0; i < ids.size(); i++) {
      check();
      String id = ids.get(i),
          name = names.get(i),
          status = (i + 1) + " / " + ids.size() + "\n" + name;
      m.runOnUiThread(
          () -> {
            if (dialog != null && dialog.isShowing()) dialog.setMessage(status);
          });
      File local = FolderSync.local(m, id);
      if (local == null) local = Offline.file(m, id);
      HttpURLConnection h = null;
      try {
        InputStream input;
        long length = -1;
        if (local != null && local.length() > 0) {
          length = local.length();
          input = new FileInputStream(local);
        } else if (Storage.copyUri(id) != null) {
          input = m.getContentResolver().openInputStream(Storage.copyUri(id));
        } else if (id.startsWith("drive:")) {
          h = Drive.open(m, owner, Drive.API + "/" + Uri.encode(id.substring(6)) + "?alt=media");
          length = h.getContentLengthLong();
          input = h.getInputStream();
        } else {
          Uri u = Uri.parse(id);
          try (Cursor c =
              m.getContentResolver()
                  .query(u, new String[] {OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) length = c.getLong(0);
          }
          input = m.getContentResolver().openInputStream(u);
        }
        try (InputStream in = input) {
          if (in == null) throw new IOException();
          String type =
              MimeTypeMap.getSingleton()
                  .getMimeTypeFromExtension(
                      name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
          String actual =
              put(token, name, type == null ? "application/octet-stream" : type, in, length);
          list.append("./").append(actual).append('\n');
        }
      } finally {
        if (h != null) h.disconnect();
      }
    }
    check();
    byte[] data = list.toString().getBytes("UTF-8");
    put(
        token,
        "Playlist.m3u8",
        "application/vnd.apple.mpegurl",
        new ByteArrayInputStream(data),
        data.length);
  }

  Uri create(Uri parent, String type, String name) throws Exception {
    check();
    Uri child = createDocument(m.getContentResolver(), parent, type, name);
    if (child == null || child.equals(parent)) throw new IOException();
    return child;
  }

  String put(String token, String name, String mime, InputStream input, long length)
      throws Exception {
    check();
    if (token != null) {
      upload(token, name, mime, input, length);
      return name;
    }
    Uri child = create(directory, mime, name);
    ContentResolver resolver = m.getContentResolver();
    try (Cursor c =
        resolver.query(
            child,
            new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE},
            null,
            null,
            null)) {
      if (c == null || !c.moveToFirst() || !name.equals(c.getString(0)) || c.getLong(1) > 0)
        throw new IOException();
    }
    try (OutputStream out = resolver.openOutputStream(child, "w")) {
      copy(input, out, length);
    }
    return name;
  }

  long copy(InputStream in, OutputStream out, long expected) throws Exception {
    byte[] buf = new byte[65536];
    long size = 0;
    for (; ; ) {
      check();
      int n = in.read(buf);
      if (n < 0) break;
      check();
      out.write(buf, 0, n);
      size += n;
    }
    check();
    if (size == 0 || expected >= 0 && size != expected) throw new IOException();
    return size;
  }

  // Create only. Never send credentials to redirects or provider-supplied URLs.
  String upload(String token, String name, String mime, InputStream in, long expected)
      throws Exception {
    check();
    JSONObject meta = new JSONObject().put("name", name).put("mimeType", mime);
    if (remote != null) meta.put("parents", new JSONArray().put(remote));
    String boundary = UUID.randomUUID().toString();
    String url =
        in == null
            ? Drive.API + "?fields=id,name"
            : "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&supportsAllDrives=true&fields=id,name,size,parents";
    HttpURLConnection h = m.grant.api.connect(url);
    try {
      h.setInstanceFollowRedirects(false);
      h.setConnectTimeout(15000);
      h.setReadTimeout(30000);
      h.setRequestMethod("POST");
      h.setDoOutput(true);
      h.setRequestProperty("Authorization", "Bearer " + token);
      h.setRequestProperty(
          "Content-Type",
          in == null
              ? "application/json; charset=UTF-8"
              : "multipart/related; boundary=" + boundary);
      h.setChunkedStreamingMode(65536);
      long size = 0;
      try (OutputStream out = h.getOutputStream()) {
        if (in == null) out.write(meta.toString().getBytes("UTF-8"));
        else {
          out.write(
              ("--"
                      + boundary
                      + "\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
                      + meta
                      + "\r\n--"
                      + boundary
                      + "\r\nContent-Type: "
                      + mime
                      + "\r\n\r\n")
                  .getBytes("UTF-8"));
          size = copy(in, out, expected);
          out.write(("\r\n--" + boundary + "--\r\n").getBytes("UTF-8"));
        }
      }
      if (h.getResponseCode() != 200) throw WriteApi.rejection(h, "files.create");
      JSONObject result = new JSONObject(Drive.read(h));
      if (!name.equals(result.getString("name")) || in != null && result.getLong("size") != size)
        throw new IOException();
      if (in != null
          && remote != null
          && (result.optJSONArray("parents") == null
              || result.getJSONArray("parents").length() != 1
              || !remote.equals(result.getJSONArray("parents").optString(0))))
        throw new Drive.Problem(
            t(
                "files.create · Hedef doğrulanamadı. Tekrar yüklemeden önce Drive’ı kontrol et.",
                "files.create · Destination unconfirmed. Check Drive before uploading again."));
      if (result.optString("id").isEmpty()) throw new IOException();
      return result.getString("id");
    } finally {
      h.disconnect();
    }
  }
}
