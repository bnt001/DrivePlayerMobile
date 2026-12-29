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
  String key, owner, operation, filename;
  AlertDialog busy;

  FolderGrant(Main m) {
    this.m = m;
  }

  void save(Bundle b) {
    b.putInt("pickerRequest", pending);
    b.putString("pickerOperation", operation);
    b.putString("pickerFilename", filename);
    b.putString("pickerFolder", key);
    b.putString("pickerOwner", owner);
    b.putBoolean("checkingWrite", busy != null && busy.isShowing());
  }

  void restore(Bundle b) {
    pending = b.getInt("pickerRequest");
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
    if (!matches(request)) {
      fail(m.songs.limited());
      return;
    }
    progress();
    try {
      Identity.getAuthorizationClient(m)
          .authorize(Songs.folderRequest(user, dest.substring(6)))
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
                    pending = request;
                    m.startIntentSenderForResult(
                        r.getPendingIntent().getIntentSender(), request, null, 0, 0, 0);
                  } else verify(request, r);
                } catch (Exception ex) {
                  pending = 0;
                  fail(Drive.describe(ex));
                }
              })
          .addOnFailureListener(e -> fail(Drive.describe(e)))
          .addOnCanceledListener(() -> fail(m.songs.limited()));
    } catch (Exception e) {
      fail(Drive.describe(e));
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
      fail(Drive.describe(e));
    }
  }

  void verify(int request, AuthorizationResult auth) {
    if (!matches(request)
        || auth == null
        || auth.getAccessToken() == null
        || auth.getGrantedScopes() == null
        || !auth.getGrantedScopes().contains(FolderEdit.WRITE)) {
      fail(m.songs.limited());
      return;
    }
    if (!Songs.exact(auth.getTokenResponseParams(), key)) {
      fail(
          t(
              "Google aynı klasörü doğrulamadı. Play hizmetlerini güncelle ve yalnız hedef klasörü"
                  + " seç. Değişiklik yapılmadı.",
              "Google did not confirm the same folder. Update Play services and select only the"
                  + " target. Nothing changed."));
      return;
    }
    progress();
    String dest = key, user = owner, token = auth.getAccessToken();
    worker.execute(
        () -> {
          try {
            String email =
                Songs.info(token, "about?fields=user(emailAddress)")
                    .getJSONObject("user")
                    .optString("emailAddress");
            if (email.isEmpty() || !user.equalsIgnoreCase(email))
              throw new Drive.Problem(
                  t("Bağlı Drive hesabını seç.", "Select the connected Drive account."));
            JSONObject f =
                Songs.info(
                    token,
                    "files/"
                        + Uri.encode(dest.substring(6))
                        + "?supportsAllDrives=true&fields=id,name,mimeType,trashed,capabilities(canAddChildren,canRename)");
            m.runOnUiThread(
                () -> {
                  if (m.isDestroyed() || m.isFinishing()) return;
                  if (!matches(request) || !dest.equals(key) || !user.equals(owner)) {
                    fail(m.songs.limited());
                    return;
                  }
                  if (!allowed(f, dest, request)) {
                    fail(
                        t(
                            "Bu hesap bu değişikliği yapamıyor. Klasör sahibinden düzenleme izni"
                                + " iste.",
                            "This account cannot make this change. Ask the folder owner for edit"
                                + " access."));
                    return;
                  }
                  if (request == FolderEdit.CONSENT) m.shelf.edit.change(auth);
                  else {
                    close();
                    m.songs.copy(token, null);
                  }
                });
          } catch (Exception e) {
            m.runOnUiThread(() -> fail(Drive.describe(e)));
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
