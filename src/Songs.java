package io.github.bnt001.driveplayermobile;

import static android.provider.DocumentsContract.*;
import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import com.google.android.gms.auth.api.identity.*;
import com.google.android.gms.common.api.Scope;
import java.io.*;
import java.net.HttpURLConnection;
import java.util.*;
import org.json.JSONObject;

// Never re-parent an original. A virtual reference and a physical copy are separate actions.
final class Songs {
  static final int FILE = 452, TARGET = 453, WRITE = 454;
  final Main m;
  String key, track, raw, owner;

  Songs(Main m) {
    this.m = m;
  }

  void save(Bundle b) {
    b.putStringArray("addSong", new String[] {key, track, raw, owner});
  }

  void restore(Bundle b) {
    String[] data = b.getStringArray("addSong");
    if (data != null) {
      key = data[0];
      track = data[1];
      raw = data[2];
      owner = data[3];
    }
  }

  boolean valid() {
    return !m.isDestroyed()
        && !m.isFinishing()
        && Catalog.folders.containsKey(key)
        && Drive.user().equals(owner);
  }

  void error() {
    if (!m.isDestroyed())
      m.shelf.toast(
          t(
              "Kopyalanamadı. Hedef klasörün yazma iznini kontrol et. Kaynak korundu.",
              "Copy failed. Check destination write access. The original is unchanged."));
  }

  void choose(String target) {
    key = target;
    owner = Drive.user();
    m.shelf.menu(
        t("Parça ekle", "Add track"),
        Arrays.asList(
            t("Ses dosyası seç", "Choose audio file"), t("Kitaplıktan seç", "Choose from library")),
        i -> {
          if (i == 0) {
            try {
              m.startActivityForResult(
                  new Intent(Intent.ACTION_OPEN_DOCUMENT)
                      .addCategory(Intent.CATEGORY_OPENABLE)
                      .setType("audio/*")
                      .addFlags(65),
                  FILE);
            } catch (Exception e) {
              error();
            }
          } else {
            ArrayList<String> ids = new ArrayList<>(), labels = new ArrayList<>();
            Set<String> existing = new HashSet<>(Catalog.members(key));
            for (String id : o.titles.keySet())
              if (!existing.contains(id)) {
                ids.add(id);
                labels.add(Catalog.title(id) + "  ·  " + Catalog.folderName(id));
              }
            m.shelf.menu(
                t("Parça seç", "Choose track"),
                labels,
                n -> {
                  track = ids.get(n);
                  raw = o.titles.get(track);
                  confirm();
                });
          }
        });
  }

  void result(int request, int code, Intent data) {
    if (code != Activity.RESULT_OK || data == null) return;
    if (!valid()) {
      error();
      return;
    }
    try {
      if (request == WRITE) {
        authorized(Identity.getAuthorizationClient(m).getAuthorizationResultFromIntent(data));
        return;
      }
      Uri u = data.getData();
      if (u == null || !"content".equals(u.getScheme())) throw new IOException();
      if (request == TARGET) {
        if (!same(Uri.parse(key), u) || (data.getFlags() & 2) == 0) throw new IOException();
        copy(null, Storage.root(u));
        return;
      }
      track = u.toString();
      worker.execute(
          () -> {
            String name = FolderEdit.label(m.getContentResolver(), u);
            m.runOnUiThread(
                () -> {
                  if (valid() && u.toString().equals(track)) {
                    raw = name;
                    confirm();
                  }
                });
          });
    } catch (Exception e) {
      error();
    }
  }

  static boolean same(Uri expected, Uri tree) {
    return isTreeUri(tree)
        && Objects.equals(expected.getAuthority(), tree.getAuthority())
        && getDocumentId(expected).equals(getTreeDocumentId(tree));
  }

  void confirm() {
    if (!valid() || raw == null) return;
    boolean cloud = key.startsWith("drive:");
    new Sheet(m)
        .setTitle(Catalog.display(raw) + " → " + Catalog.folders.get(key))
        .setMessage(
            t(
                    "Uygulamada ekle, dosya taşımadan bu görünümde gösterir. Kopyala hedefte yeni"
                        + " bir dosya oluşturur. ",
                    "Add in app shows a reference without moving the file. Copy creates a new file"
                        + " in the destination. ")
                + (cloud
                    ? t(
                        "Google seçicisinde aynı klasör için drive.file izni gerekir. Paylaşılan"
                            + " klasördeki kopyayı başkaları görebilir.",
                        "Approve this exact folder in Google Picker. Others can see copies in a"
                            + " shared folder.")
                    : t(
                        "Kopyalamak için aynı klasörü seç.",
                        "Pick this same folder to allow copying.")))
        .setNegativeButton(android.R.string.cancel, null)
        .setNeutralButton(t("Uygulamada ekle", "Add in app"), (d, i) -> link())
        .setPositiveButton(
            t("Kopyala", "Copy"),
            (d, i) -> {
              if (!valid()) return;
              if (cloud) checkDrive();
              else
                try {
                  m.startActivityForResult(
                      new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                          .putExtra(EXTRA_INITIAL_URI, Uri.parse(key))
                          .addFlags(3),
                      TARGET);
                } catch (Exception e) {
                  error();
                }
            })
        .show();
  }

  void link() {
    if (!valid()) return;
    if (!o.titles.containsKey(track)) {
      try {
        m.getContentResolver().takePersistableUriPermission(Uri.parse(track), 1);
      } catch (Exception e) {
        m.shelf.toast(
            t(
                "Kalıcı okuma izni yok. Kopyala seçeneğini kullan.",
                "No persistent read access. Try Copy."));
        return;
      }
      o.titles.put(track, raw);
    }
    ArrayList<String> group = Catalog.members(key);
    if (!group.contains(track)) group.add(track);
    Catalog.layout.put(key, group);
    o.refill();
    Library.save(true);
  }

  static AuthorizationRequest folderRequest(String user, String folder) {
    return AuthorizationRequest.builder()
        .setAccount(Drive.account(user))
        .setOptOutIncludingGrantedScopes(true)
        .setRequestedScopes(Collections.singletonList(new Scope(FolderEdit.WRITE)))
        .setPrompt(AuthorizationRequest.Prompt.CONSENT)
        .addResourceParameter(AuthorizationRequest.ResourceParameter.PICKER_OAUTH_TRIGGER, "true")
        .addResourceParameter(
            AuthorizationRequest.ResourceParameter.PICKER_ALLOW_FOLDER_SELECTION, "true")
        .addResourceParameter(AuthorizationRequest.ResourceParameter.PICKER_MIMETYPES, Drive.FOLDER)
        .addResourceParameter(AuthorizationRequest.ResourceParameter.PICKER_FILE_IDS, folder)
        .build();
  }

  static boolean exact(Bundle params, String key) {
    return params != null
        && key.startsWith("drive:")
        && key.substring(6).matches("[a-zA-Z0-9_-]+")
        && key.substring(6).equals(params.getString("picked_file_ids"));
  }

  void denied(String reason) {
    if (!valid()) return;
    new Sheet(m)
        .setTitle(Catalog.folders.get(key))
        .setMessage(reason)
        .setPositiveButton(t("Drive’da aç", "Open Drive"), (d, i) -> m.shelf.edit.open(key))
        .setNeutralButton(t("Uygulamada ekle", "Add in app"), (d, i) -> link())
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  String limited() {
    return t(
        "Hedef klasör için izin alınamadı. Google Play hizmetlerini güncelle ve seçicide aynı"
            + " klasörü onayla. Dosya kopyalanmadı.",
        "Folder access missing. Update Google Play services and approve this exact folder in the"
            + " picker. Nothing copied.");
  }

  void checkDrive() {
    String dest = key, user = owner, id = track;
    try {
      Identity.getAuthorizationClient(m)
          .authorize(folderRequest(user, dest.substring(6)))
          .addOnSuccessListener(
              m,
              r -> {
                if (!valid() || !dest.equals(key) || !id.equals(track)) return;
                try {
                  if (r.hasResolution())
                    m.startIntentSenderForResult(
                        r.getPendingIntent().getIntentSender(), WRITE, null, 0, 0, 0);
                  else authorized(r);
                } catch (Exception e) {
                  denied(limited());
                }
              })
          .addOnFailureListener(m, e -> denied(limited()));
    } catch (Exception e) {
      denied(limited());
    }
  }

  static JSONObject info(String token, String path) throws Exception {
    HttpURLConnection h =
        (HttpURLConnection)
            new java.net.URL("https://www.googleapis.com/drive/v3/" + path).openConnection();
    h.setInstanceFollowRedirects(false);
    h.setConnectTimeout(15000);
    h.setReadTimeout(20000);
    h.setRequestProperty("Authorization", "Bearer " + token);
    try {
      if (h.getResponseCode() != 200)
        throw new Drive.Problem(Drive.apiError(h.getResponseCode(), ""));
      return new JSONObject(Drive.read(h));
    } finally {
      h.disconnect();
    }
  }

  static boolean allowed(JSONObject f, String dest) {
    return dest.equals("drive:" + f.optString("id"))
        && Drive.FOLDER.equals(f.optString("mimeType"))
        && !f.optBoolean("trashed")
        && f.optJSONObject("capabilities") != null
        && f.optJSONObject("capabilities").optBoolean("canAddChildren");
  }

  void authorized(AuthorizationResult a) {
    if (!valid()
        || a.getAccessToken() == null
        || a.getGrantedScopes() == null
        || !a.getGrantedScopes().contains(FolderEdit.WRITE)
        || !exact(a.getTokenResponseParams(), key)) {
      denied(limited());
      return;
    }
    String dest = key, user = owner, id = track, token = a.getAccessToken();
    worker.execute(
        () -> {
          try {
            String email =
                info(token, "about?fields=user(emailAddress)")
                    .getJSONObject("user")
                    .optString("emailAddress");
            if (!email.equalsIgnoreCase(user) || email.isEmpty()) {
              m.runOnUiThread(
                  () -> denied(t("Bağlı Drive hesabını seç.", "Choose the connected account.")));
              return;
            }
            JSONObject f =
                info(
                    token,
                    "files/"
                        + Uri.encode(dest.substring(6))
                        + "?supportsAllDrives=true&fields=id,mimeType,trashed,capabilities(canAddChildren)");
            m.runOnUiThread(
                () -> {
                  if (!valid() || !id.equals(track) || !dest.equals(key)) return;
                  if (!allowed(f, dest)) {
                    denied(
                        t(
                            "Bu hesaba klasöre dosya ekleme izni verilmemiş. Klasör sahibinden"
                                + " düzenleme izni iste.",
                            "This account cannot add files. Ask the owner for edit access."));
                    return;
                  }
                  copy(token, null);
                });
          } catch (Exception e) {
            m.runOnUiThread(() -> denied(Drive.describe(e)));
          }
        });
  }

  void copy(String token, Uri parent) {
    String dest = key, source = track, user = owner, name = Storage.unique(raw);
    Portable job = new Portable(m, "", Collections.emptyList());
    AlertDialog progress =
        new Sheet(m)
            .setMessage(t("Kopyalanıyor…", "Copying…"))
            .setNegativeButton(android.R.string.cancel, (d, i) -> job.cancelled = true)
            .setOnCancelListener(d -> job.cancelled = true)
            .show();
    Offline.jobs.execute(
        () -> {
          HttpURLConnection h = null;
          try {
            job.check();
            File local = Offline.file(m, source);
            Uri stored = Storage.copyUri(source);
            InputStream input;
            long size = -1;
            if (local != null && local.length() > 0) {
              input = new FileInputStream(local);
              size = local.length();
            } else if (stored != null) input = m.getContentResolver().openInputStream(stored);
            else if (source.startsWith("drive:")) {
              h =
                  Drive.open(
                      m, user, Drive.API + "/" + Uri.encode(source.substring(6)) + "?alt=media");
              size = h.getContentLengthLong();
              input = h.getInputStream();
            } else input = m.getContentResolver().openInputStream(Uri.parse(source));
            String result, actual = name;
            try (InputStream in = input) {
              if (in == null) throw new IOException();
              if (token != null) {
                job.remote = dest.substring(6);
                result = "drive:" + job.upload(token, name, Storage.mime(name), in, size);
              } else {
                Uri created =
                    Storage.write(
                        m.getContentResolver(),
                        parent,
                        name,
                        in,
                        size,
                        () ->
                            job.cancelled
                                || m.isDestroyed()
                                || job.generation != Offline.epoch.get(),
                        false);
                Uri readable = buildDocumentUriUsingTree(Uri.parse(dest), getDocumentId(created));
                actual = FolderEdit.label(m.getContentResolver(), readable);
                result = readable.toString();
              }
            }
            String display = actual;
            m.runOnUiThread(
                () -> {
                  if (m.isDestroyed()) return;
                  progress.dismiss();
                  if (job.cancelled
                      || !Catalog.folders.containsKey(dest)
                      || !user.equals(Drive.user())) return;
                  o.titles.put(result, display);
                  Catalog.attach(dest, Catalog.folders.get(dest), Collections.singleton(result));
                  o.refill();
                  Library.save(true);
                  m.shelf.toast(t("Kopya eklendi", "Copy added"));
                });
          } catch (Exception e) {
            m.runOnUiThread(
                () -> {
                  if (!m.isDestroyed()) {
                    progress.dismiss();
                    if (!job.cancelled) {
                      if (e instanceof Drive.Problem) denied(Drive.describe(e));
                      else error();
                    }
                  }
                });
          } finally {
            if (h != null) h.disconnect();
          }
        });
  }
}
