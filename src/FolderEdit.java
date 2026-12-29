package io.github.bnt001.driveplayermobile;

import static android.provider.DocumentsContract.*;
import static android.provider.DocumentsContract.Document.*;
import static io.github.bnt001.driveplayermobile.Catalog.*;
import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import com.google.android.gms.auth.api.identity.*;
import com.google.android.gms.common.api.Scope;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class FolderEdit {
  static final int PARENT = 431, CONSENT = 432;
  static final String WRITE = "https://www.googleapis.com/auth/drive.file";
  final Main m;
  String key, name, owner;

  FolderEdit(Main m) {
    this.m = m;
  }

  void saveState(Bundle b) {
    b.putString("editing", key);
    b.putString("rename", name);
    b.putString("owner", owner);
  }

  void restore(Bundle b) {
    key = b.getString("editing");
    name = b.getString("rename");
    owner = b.getString("owner");
  }

  static String label(ContentResolver r, Uri u) {
    try (Cursor c = r.query(u, new String[] {COLUMN_DISPLAY_NAME}, null, null, null)) {
      if (c != null && c.moveToFirst() && c.getString(0) != null) return c.getString(0);
    } catch (Exception ignored) {
    }
    return t("Klasör", "Folder");
  }

  void open(String source) {
    try {
      if (source.startsWith("drive:")) {
        Intent view =
            new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(
                    "https://drive.google.com/drive/folders/" + Uri.encode(source.substring(6))));
        try {
          m.startActivity(new Intent(view).setPackage("com.google.android.apps.docs"));
        } catch (android.content.ActivityNotFoundException missing) {
          m.startActivity(view);
        }
      } else
        m.startActivity(
            new Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.parse(source), MIME_TYPE_DIR)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    } catch (Exception e) {
      m.shelf.toast(
          t("Bu sağlayıcı klasör açmayı desteklemiyor.", "This provider cannot open the folder."));
    }
  }

  void rename(String source) {
    if (source.equals("drive:root")) {
      m.shelf.toast(t("Ana dizin değiştirilemez", "Cannot rename root"));
      return;
    }
    key = source;
    owner = Drive.user();
    m.shelf.ask(
        t("Yeni klasör adı", "New folder name"),
        folders.get(key),
        value -> {
          if (value.equals(folders.get(key))) return;
          name = value;
          boolean drive = source.startsWith("drive:");
          String hint =
              drive
                  ? t(
                      "Google yalnız uygulamaya yazma için açılmış klasörlere izin verir."
                          + " drive.file izni ayrıca istenir.",
                      "Google only allows edits to folders shared with this app for writing. A"
                          + " separate drive.file grant is required.")
                  : t(
                      "Üst klasörü seç ve yazma erişimi ver. Kaynağın gerçek adı değişir. Diğer"
                          + " uygulamaların bağlantıları etkilenebilir.",
                      "Select the parent folder and grant write access. This changes the source"
                          + " name and can affect links in other apps.");
          new Sheet(m)
              .setTitle(t("Kaynağı yeniden adlandır", "Rename source"))
              .setMessage(folders.get(key) + " → " + name + "\n\n" + hint)
              .setPositiveButton(
                  t("Onayla", "Confirm"),
                  (d, i) -> {
                    if (drive) checkDrive();
                    else
                      try {
                        m.startActivityForResult(
                            new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                                .addFlags(
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),
                            PARENT);
                      } catch (ActivityNotFoundException e) {
                        m.shelf.toast(t("Klasör seçici yok", "No folder picker"));
                      }
                  })
              .setNegativeButton(android.R.string.cancel, null)
              .show();
        });
  }

  void message(String s) {
    m.runOnUiThread(
        () -> {
          if (!m.isDestroyed() && !m.isFinishing()) m.shelf.toast(s);
        });
  }

  static final String[] cols = {
    COLUMN_DOCUMENT_ID, COLUMN_DISPLAY_NAME, COLUMN_MIME_TYPE, COLUMN_FLAGS
  };

  static Uri children(Uri tree, String parent) {
    return buildChildDocumentsUriUsingTree(tree, parent);
  }

  static Drive.Problem conflict() {
    return new Drive.Problem(
        t(
            "Ad çakıştı veya kaynak değişti. Klasörü tekrar seç.",
            "Name conflict or source changed. Select the folder again."));
  }

  static Drive.Problem denied() {
    return new Drive.Problem(
        t(
            "Doğru üst klasörü seç. Sağlayıcı yeniden adlandırmaya izin vermeli.",
            "Choose the direct parent. The provider must support renaming."));
  }

  void local(Intent data) {
    if (key == null || !folders.containsKey(key) || data == null || data.getData() == null) return;
    Uri parent = data.getData(), old = Uri.parse(key);
    if ((data.getFlags() & 3) != 3
        || !Objects.equals(parent.getAuthority(), old.getAuthority())
        || !isTreeUri(parent)) {
      message(denied().detail);
      return;
    }
    String source = key, original = folders.get(source), target = name;
    List<String> ids = members(source);
    ids.removeIf(k -> !source.equals(parents.get(k)));
    Map<String, String> tracks = new LinkedHashMap<>();
    for (String id : ids) tracks.put(id, o.titles.get(id));
    ContentResolver r = m.getContentResolver();
    worker.execute(
        () -> {
          boolean renamed = false;
          try {
            String parentId = getTreeDocumentId(parent), id = getDocumentId(old);
            boolean match = false;
            try (Cursor c = r.query(children(parent, parentId), cols, null, null, null)) {
              if (c == null) throw denied();
              while (c.moveToNext()) {
                if (target.equalsIgnoreCase(c.getString(1))) throw conflict();
                if (id.equals(c.getString(0))
                    && original.equals(c.getString(1))
                    && MIME_TYPE_DIR.equals(c.getString(2))
                    && (c.getInt(3) & FLAG_SUPPORTS_RENAME) != 0) match = true;
              }
              if (c.getExtras().getBoolean(EXTRA_LOADING, false)) throw denied();
            }
            if (!match) throw denied();
            // Persist read only. Temporary write permission is used for this confirmed operation.
            r.takePersistableUriPermission(parent, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Uri result = renameDocument(r, buildDocumentUriUsingTree(parent, id), target);
            if (result == null) throw denied();
            renamed = true;
            String changed = getDocumentId(result);
            Uri dest = buildDocumentUriUsingTree(parent, changed);
            Map<String, String> byName = new HashMap<>();
            try (Cursor c = r.query(children(parent, changed), cols, null, null, null)) {
              if (c == null) throw denied();
              while (c.moveToNext())
                if (byName.put(
                        c.getString(1),
                        buildDocumentUriUsingTree(parent, c.getString(0)).toString())
                    != null) throw conflict();
              if (c.getExtras().getBoolean(EXTRA_LOADING, false)) throw denied();
            }
            Map<String, String> moved = new HashMap<>();
            for (String k : ids) {
              String replacement = byName.get(tracks.get(k));
              if (replacement == null) throw conflict();
              moved.put(k, replacement);
            }
            String actual = label(r, dest);
            m.runOnUiThread(
                () -> {
                  if (!folders.containsKey(source)) return;
                  remap(source, dest.toString(), actual, moved);
                  message(t("Klasör yeniden adlandırıldı.", "Folder renamed."));
                });
          } catch (Exception e) {
            message(
                renamed
                    ? t(
                        "Ad değişti. Yeni klasörü kitaplığa yeniden ekle.",
                        "Renamed. Add the new folder to refresh access.")
                    : e instanceof Drive.Problem ? Drive.describe(e) : denied().detail);
          }
        });
  }

  String endpoint(String key) {
    return Drive.API + "/" + Uri.encode(key.substring(6));
  }

  JSONObject metadata(String key, String owner) throws Exception {
    return new JSONObject(
        Drive.read(
            Drive.open(
                m,
                owner,
                endpoint(key)
                    + "?fields=id,name,parents,mimeType,isAppAuthorized,capabilities(canRename,canAddChildren)&supportsAllDrives=true")));
  }

  static boolean writable(JSONObject meta) {
    return Drive.FOLDER.equals(meta.optString("mimeType"))
        && meta.optBoolean("isAppAuthorized")
        && meta.optJSONObject("capabilities") != null
        && meta.optJSONObject("capabilities").optBoolean("canRename");
  }

  void checkDrive() {
    final String requested = key, user = owner, proposed = name;
    worker.execute(
        () -> {
          try {
            boolean ok = writable(metadata(requested, user));
            m.runOnUiThread(
                () -> {
                  if (!requested.equals(key)
                      || !user.equals(owner)
                      || !proposed.equals(name)
                      || m.isDestroyed()
                      || m.isFinishing()
                      || !Drive.user().equals(owner)) return;
                  if (!ok) {
                    String source = key;
                    new Sheet(m)
                        .setTitle("Google Drive")
                        .setMessage(
                            t(
                                "Bu klasör için uygulamanın yazma izni yok. Drive'da yeniden"
                                    + " adlandırıp klasörü tekrar ekleyebilirsin.",
                                "This folder is not authorized for app edits. Rename it in Drive"
                                    + " and add it again."))
                        .setPositiveButton(
                            t("Drive'da aç", "Open in Drive"), (d, i) -> open(source))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
                    return;
                  }
                  try {
                    AuthorizationRequest request =
                        AuthorizationRequest.builder()
                            .setAccount(Drive.account(owner))
                            .setOptOutIncludingGrantedScopes(true)
                            .setRequestedScopes(Collections.singletonList(new Scope(WRITE)))
                            .build();
                    Identity.getAuthorizationClient(m)
                        .authorize(request)
                        .addOnSuccessListener(
                            m,
                            r -> {
                              try {
                                if (!requested.equals(key)
                                    || !user.equals(owner)
                                    || !proposed.equals(name)
                                    || !user.equals(Drive.user())) return;
                                if (r.hasResolution())
                                  m.startIntentSenderForResult(
                                      r.getPendingIntent().getIntentSender(),
                                      CONSENT,
                                      null,
                                      0,
                                      0,
                                      0);
                                else change(r);
                              } catch (Exception e) {
                                message(Drive.describe(e));
                              }
                            })
                        .addOnFailureListener(m, e -> message(Drive.describe(e)));
                  } catch (Exception e) {
                    message(Drive.describe(e));
                  }
                });
          } catch (Exception e) {
            message(Drive.describe(e));
          }
        });
  }

  void consent(Intent data) {
    try {
      change(Identity.getAuthorizationClient(m).getAuthorizationResultFromIntent(data));
    } catch (Exception e) {
      message(Drive.describe(e));
    }
  }

  void change(AuthorizationResult auth) {
    if (key == null
        || owner == null
        || !owner.equals(Drive.user())
        || auth.getAccessToken() == null
        || !auth.getGrantedScopes().contains(WRITE)) {
      message(t("Yazma izni verilmedi.", "No write permission."));
      return;
    }
    String before = folders.get(key), source = key, target = name, account = owner;
    worker.execute(
        () -> {
          try {
            JSONObject info = metadata(source, account);
            if (!writable(info)
                || !info.getString("name").equals(before)
                || !info.getString("id").equals(source.substring(6))) throw conflict();
            String parentId = info.getJSONArray("parents").getString(0);
            if (!parentId.matches("[A-Za-z0-9_-]+")) throw conflict();
            String q =
                "'"
                    + parentId
                    + "' in parents and trashed=false and name='"
                    + target.replace("'", "\\'")
                    + "'";
            String check =
                Drive.API
                    + "?q="
                    + Uri.encode(q)
                    + "&fields=files(id),nextPageToken,incompleteSearch";
            JSONObject duplicates = new JSONObject(Drive.read(Drive.open(m, account, check)));
            if (duplicates.getJSONArray("files").length() != 0
                || duplicates.optBoolean("incompleteSearch")
                || duplicates.has("nextPageToken")
                || !account.equals(Drive.user())) throw conflict();
            HttpURLConnection h =
                (HttpURLConnection)
                    new URL(
                            Drive.API
                                + "/"
                                + Uri.encode(source.substring(6))
                                + "?fields=id,name&supportsAllDrives=true")
                        .openConnection();
            try {
              h.setInstanceFollowRedirects(false);
              h.setConnectTimeout(15000);
              h.setReadTimeout(20000);
              h.setDoOutput(true);
              h.setRequestMethod("PATCH");
              h.setRequestProperty("Authorization", "Bearer " + auth.getAccessToken());
              h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
              try (OutputStream out = h.getOutputStream()) {
                out.write(new JSONObject().put("name", target).toString().getBytes("UTF-8"));
              }
              if (h.getResponseCode() != 200)
                throw new Drive.Problem(Drive.apiError(h.getResponseCode(), ""));
              JSONObject result = new JSONObject(Drive.read(h));
              if (!result.getString("name").equals(target)
                  || !result.getString("id").equals(source.substring(6))) throw conflict();
            } finally {
              h.disconnect();
            }
            m.runOnUiThread(
                () -> {
                  if (account.equals(Drive.user()) && folders.containsKey(source)) {
                    folders.put(source, target);
                    persist();
                    m.refreshList();
                    message(t("Drive klasörü güncellendi.", "Drive folder updated."));
                  }
                });
          } catch (Exception e) {
            message(Drive.describe(e));
          }
        });
  }
}
