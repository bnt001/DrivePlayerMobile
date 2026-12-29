package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import com.google.android.gms.auth.api.identity.*;
import org.json.JSONObject;

// No credentials in saved state. Only the pending request and its original target survive.
final class FolderGrant {
  final Main m;
  int pending;
  String borrowed;

  // Only hold a new document grant across the external Google UI. Library grants belong to the
  // user.
  void retainSource() {
    if (operation == null || !operation.startsWith("content://") || o.titles.containsKey(operation))
      return;
    Uri u = Uri.parse(operation);
    ContentResolver resolver = m.getContentResolver();
    try {
      for (UriPermission existing : resolver.getPersistedUriPermissions())
        if (existing.isReadPermission() && existing.getUri().equals(u)) return;
      resolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
      borrowed = operation;
    } catch (SecurityException | IllegalArgumentException ignored) {
      // Providers may only grant temporary access until the task ends.
    }
  }

  void releaseSource() {
    String source = borrowed;
    borrowed = null;
    if (source == null || o.titles.containsKey(source)) return;
    try {
      m.getContentResolver()
          .releasePersistableUriPermission(
              Uri.parse(source), Intent.FLAG_GRANT_READ_URI_PERMISSION);
    } catch (SecurityException | IllegalArgumentException ignored) {
    }
  }

  WriteApi api = new WriteApi();
  boolean picked, refreshed;
  String key, owner, operation, filename;
  AlertDialog busy;

  FolderGrant(Main m) {
    this.m = m;
  }

  void save(Bundle b) {
    b.putString("borrowedDocument", borrowed);
    b.putBoolean("pickerRefreshed", refreshed);
    b.putInt("pickerRequest", pending);
    b.putString("pickerOperation", operation);
    b.putString("pickerFilename", filename);
    b.putString("pickerFolder", key);
    b.putString("pickerOwner", owner);
    b.putBoolean("checkingWrite", busy != null && busy.isShowing());
  }

  void restore(Bundle b) {
    pending = b.getInt("pickerRequest");
    picked = pending != 0;
    borrowed = b.getString("borrowedDocument");
    refreshed = b.getBoolean("pickerRefreshed");
    operation = b.getString("pickerOperation");
    filename = b.getString("pickerFilename");
    key = b.getString("pickerFolder");
    owner = b.getString("pickerOwner");
    if (b.getBoolean("checkingWrite") && pending == 0)
      m.handler.post(
          () ->
              fail(
                  t(
                      "İşlem kesildi. Önce klasörü yenile, sonra gerekirse tekrar dene.",
                      "Interrupted. Refresh the folder before retrying.")));
  }

  void close() {
    if (busy != null) busy.dismiss();
    busy = null;
  }

  void progress() {
    close();
    busy =
        new Sheet(m)
            .setMessage(t("Drive klasörü doğrulanıyor…", "Checking Drive folder…"))
            .setCancelable(false)
            .show();
  }

  void fail(String message) {
    if (m.isDestroyed() || m.isFinishing()) return;
    releaseSource();
    close();
    new Sheet(m)
        .setTitle("Google Drive")
        .setMessage(message)
        .setPositiveButton(android.R.string.ok, null)
        .show();
  }

  boolean matches(int code) {
    boolean rename = code == FolderEdit.CONSENT;
    return (rename || code == Songs.WRITE)
        && operation != null
        && operation.equals(rename ? m.shelf.edit.name : m.songs.track)
        && (rename || java.util.Objects.equals(filename, m.songs.raw))
        && key != null
        && key.startsWith("drive:")
        && Catalog.folders.containsKey(key)
        && owner != null
        && !owner.isEmpty()
        && owner.equals(Drive.user())
        && key.equals(rename ? m.shelf.edit.key : m.songs.key)
        && owner.equals(rename ? m.shelf.edit.owner : m.songs.owner)
        && (rename ? m.shelf.edit.name != null : m.songs.track != null && m.songs.raw != null);
  }

  void capture(int request, String dest, String user) {
    key = dest;
    owner = user;
    operation = request == FolderEdit.CONSENT ? m.shelf.edit.name : m.songs.track;
    filename = request == Songs.WRITE ? m.songs.raw : null;
  }

  void begin(int request, String dest, String user) {
    if (pending != 0) return;
    capture(request, dest, user);
    if (request == Songs.WRITE && matches(request)) retainSource();
    refreshed = false;
    authorize(request, request == FolderEdit.CONSENT);
  }

  void authorize(int request, boolean picker) {
    picked = picker;
    String user = owner, dest = key;
    String phase = picker ? "Picker" : "drive.file";
    if (!matches(request)) {
      fail(m.songs.limited());
      return;
    }
    progress();
    try {
      Identity.getAuthorizationClient(m)
          .authorize(Songs.folderRequest(user, picker ? dest.substring(6) : null))
          .addOnSuccessListener(
              r -> {
                if (m.isDestroyed() || m.isFinishing()) return;
                close();
                if (!matches(request)) {
                  fail(m.songs.limited());
                  return;
                }
                try {
                  if (r.hasResolution()) {
                    if (!picker) {
                      authorize(request, true);
                      return;
                    }
                    pending = request;
                    m.startIntentSenderForResult(
                        r.getPendingIntent().getIntentSender(), request, null, 0, 0, 0);
                  } else verify(request, r);
                } catch (Exception ex) {
                  pending = 0;
                  fail(Drive.diagnosis(ex, phase));
                }
              })
          .addOnFailureListener(e -> fail(Drive.diagnosis(e, phase)))
          .addOnCanceledListener(() -> fail(m.songs.limited()));
    } catch (Exception e) {
      fail(Drive.diagnosis(e, phase));
    }
  }

  boolean consume(int request) {
    if (pending == 0 || pending != request) return false;
    pending = 0;
    return true;
  }

  void result(int request, int code, Intent data) {
    if (!consume(request)) return;
    if (code != Activity.RESULT_OK || data == null) {
      fail(
          t(
              "Google seçici klasör döndürmedi. Aynı hesabı ve klasörü seçerek tekrar dene."
                  + " Değişiklik yapılmadı.",
              "Google Picker returned no folder. Retry with the same account and folder. Nothing"
                  + " changed."));
      return;
    }
    try {
      verify(request, Identity.getAuthorizationClient(m).getAuthorizationResultFromIntent(data));
    } catch (Exception e) {
      fail(Drive.diagnosis(e, "Picker · result"));
    }
  }

  void verify(int request, AuthorizationResult auth) {
    if (!matches(request)) {
      fail(
          t(
              "Drive · İşlem veya hesap değişti. Hedef klasörde tekrar başlat.",
              "Drive · Account or pending operation changed. Restart from the destination"
                  + " folder."));
      return;
    }
    if (auth == null || auth.getAccessToken() == null || auth.getAccessToken().isEmpty()) {
      fail(
          t(
              "Google · TOKEN_EMPTY · Oturum açılamadı. Bağlı hesabı kontrol et.",
              "Google · TOKEN_EMPTY · No session. Check the connected account."));
      return;
    }
    if (auth.getGrantedScopes() == null || !auth.getGrantedScopes().contains(FolderEdit.WRITE)) {
      if (!picked && !refreshed) {
        authorize(request, true);
        return;
      }
      fail(
          t(
              "Google · SCOPE · drive.file izni eksik. Google seçicisinde hedef klasörü onayla.",
              "Google · SCOPE · Missing drive.file permission. Approve the target folder in Google"
                  + " Picker."));
      return;
    }
    checked(request, auth.getAccessToken(), auth.getTokenResponseParams(), auth);
  }

  void checked(int request, String token, Bundle params, AuthorizationResult auth) {
    if (!matches(request) || token == null || token.isEmpty()) {
      fail(m.songs.limited());
      return;
    }
    if (picked
        && (params == null
            || !params.containsKey("picked_file_ids")
            || "".equals(params.get("picked_file_ids")))) {
      fail(
          t(
              "Google · PICKER_EMPTY · Klasör dönmedi. Google Play hizmetlerini güncelle ve hedef"
                  + " klasörün kendisini seç.",
              "Google · PICKER_EMPTY · No folder returned. Update Play services and select the"
                  + " folder itself."));
      return;
    }
    if ((picked || params != null && params.containsKey("picked_file_ids"))
        && !Songs.exact(params, key)) {
      fail(
          t(
              "PICKER_TARGET · Google aynı klasörü doğrulamadı. Play hizmetlerini güncelle ve"
                  + " yalnız hedef klasörü seç. Değişiklik yapılmadı.",
              "PICKER_TARGET · Google did not confirm the same folder. Update Play services and"
                  + " select only the target. Nothing changed."));
      return;
    }
    inspect(request, token, auth);
  }

  void rejected(int request, String token, WriteApi.Rejection error) {
    if (m.isDestroyed() || m.isFinishing()) return;
    if (!matches(request)) {
      fail(m.songs.limited());
      return;
    }
    if (error.status == 401 && !refreshed) {
      refreshed = true;
      progress();
      try {
        Identity.getAuthorizationClient(m)
            .clearToken(ClearTokenRequest.builder().setToken(token).build())
            .addOnSuccessListener(
                v -> {
                  if (!m.isDestroyed()) authorize(request, false);
                })
            .addOnFailureListener(e -> fail(error.detail))
            .addOnCanceledListener(() -> fail(error.detail));
      } catch (Exception e) {
        fail(error.detail);
      }
    } else if (!picked && error.needsPicker()) authorize(request, true);
    else fail(error.detail);
  }

  void inspect(int request, String token, AuthorizationResult auth) {
    progress();
    String dest = key, user = owner;
    worker.execute(
        () -> {
          String step = "about.get";
          try {
            String email =
                api.info(token, "about?fields=user(emailAddress)")
                    .getJSONObject("user")
                    .optString("emailAddress");
            if (email.isEmpty() || !user.equalsIgnoreCase(email))
              throw new Drive.Problem(
                  t("Bağlı Drive hesabını seç.", "Select the connected Drive account."));
            step = "files.get";
            JSONObject f =
                api.info(
                    token,
                    "files/"
                        + Uri.encode(dest.substring(6))
                        + "?supportsAllDrives=true&fields=id,name,mimeType,trashed,isAppAuthorized,capabilities(canAddChildren,canRename)");
            m.runOnUiThread(
                () -> {
                  if (m.isDestroyed() || m.isFinishing()) return;
                  if (!matches(request) || !dest.equals(key) || !user.equals(owner)) {
                    fail(m.songs.limited());
                    return;
                  }
                  if (request == Songs.WRITE
                      && dest.equals("drive:" + f.optString("id"))
                      && !f.optBoolean("isAppAuthorized")) {
                    if (!picked) authorize(request, true);
                    else
                      fail(
                          t(
                              "files.get · isAppAuthorized=false. Hedef klasörü aynı hesapla Google"
                                  + " seçicisinde aç.",
                              "files.get · isAppAuthorized=false. Select the target folder with the"
                                  + " same Google account."));
                    return;
                  }
                  if (!dest.equals("drive:" + f.optString("id"))
                      || !Drive.FOLDER.equals(f.optString("mimeType"))
                      || f.optBoolean("trashed")) {
                    fail(
                        t(
                            "files.get · Hedef eşleşmedi. Klasörü yenile.",
                            "files.get · Destination mismatch. Refresh the folder."));
                    return;
                  }
                  if (!allowed(f, dest, request)) {
                    fail(
                        (request == Songs.WRITE
                                ? "files.get · canAddChildren=false\n"
                                : "files.get · canRename=false\n")
                            + t(
                                "Bu hesap bu değişikliği yapamıyor. Klasör sahibinden düzenleme"
                                    + " izni iste.",
                                "This account cannot make this change. Ask the folder owner for"
                                    + " edit access."));
                    return;
                  }
                  if (request == FolderEdit.CONSENT) m.shelf.edit.change(auth);
                  else {
                    close();
                    m.songs.copy(token, null);
                  }
                });
          } catch (WriteApi.Rejection error) {
            m.runOnUiThread(() -> rejected(request, token, error));
          } catch (Exception e) {
            String safe = Drive.diagnosis(e, step);
            m.runOnUiThread(() -> fail(safe));
          }
        });
  }

  static boolean allowed(JSONObject f, String dest, int request) {
    return dest.equals("drive:" + f.optString("id"))
        && Drive.FOLDER.equals(f.optString("mimeType"))
        && !f.optBoolean("trashed")
        && f.optJSONObject("capabilities") != null
        && f.optJSONObject("capabilities")
            .optBoolean(request == FolderEdit.CONSENT ? "canRename" : "canAddChildren");
  }
}
