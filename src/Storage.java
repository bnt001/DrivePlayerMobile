package io.github.bnt001.driveplayermobile;

import static android.provider.DocumentsContract.*;
import static io.github.bnt001.driveplayermobile.Library.*;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.function.BooleanSupplier;

final class Storage {
  static final int PICK = 451;

  static String location() {
    return prefs.getString("offlineTree", "");
  }

  static Uri copyUri(String id) {
    String path = prefs.getString(Offline.PREFIX + id, "");
    return path.startsWith("content://") ? Uri.parse(path) : null;
  }

  static Uri root(Uri tree) {
    return buildDocumentUriUsingTree(tree, getTreeDocumentId(tree));
  }

  static void choose(Main m) {
    new Sheet(m)
        .setTitle(t("Yeni indirmeler", "New downloads"))
        .setMessage(
            t(
                "Önceki kopyalar taşınmaz. Seçtiğin klasördeki dosyalar diğer uygulamalara"
                    + " görünebilir ve uygulamayı kaldırınca kalır.",
                "Existing copies stay in place. Files in a chosen folder may be visible to other"
                    + " apps and survive uninstall."))
        .setNegativeButton(android.R.string.cancel, null)
        .setNeutralButton(
            t("Özel alan", "Private"),
            (d, i) -> {
              prefs.edit().remove("offlineTree").apply();
              m.shelf.toast(t("Uygulama alanı seçildi", "App storage selected"));
            })
        .setPositiveButton(
            t("Klasör seç", "Choose folder"),
            (d, i) -> {
              try {
                m.startActivityForResult(
                    new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                        .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                        .addFlags(67),
                    PICK);
              } catch (Exception e) {
                error(m);
              }
            })
        .show();
  }

  static void error(Main m) {
    m.shelf.toast(
        t(
            "Klasöre erişilemiyor. Konumu tekrar seç.",
            "Folder unavailable. Choose the location again."));
  }

  static void select(Main m, Intent data) {
    Uri tree = data.getData();
    if (tree == null || !isTreeUri(tree) || (data.getFlags() & 3) != 3) {
      error(m);
      return;
    }
    worker.execute(
        () -> {
          try {
            ContentResolver r = m.getContentResolver();
            try (Cursor c =
                r.query(root(tree), new String[] {Document.COLUMN_FLAGS}, null, null, null)) {
              if (c == null
                  || !c.moveToFirst()
                  || (c.getInt(0) & Document.FLAG_DIR_SUPPORTS_CREATE) == 0)
                throw new IOException();
            }
            r.takePersistableUriPermission(tree, 3);
            prefs.edit().putString("offlineTree", tree.toString()).apply();
            m.runOnUiThread(() -> m.shelf.toast(t("Yeni konum · ", "New folder · ") + label()));
          } catch (Exception e) {
            m.runOnUiThread(() -> error(m));
          }
        });
  }

  static String label() {
    if (location().isEmpty()) return t("Uygulama alanı · audio", "App storage · audio");
    return getTreeDocumentId(Uri.parse(location()));
  }

  static void open(Main m) {
    if (!location().isEmpty())
      try {
        Uri tree = Uri.parse(location());
        boolean read = false;
        for (UriPermission p : m.getContentResolver().getPersistedUriPermissions())
          if (tree.equals(p.getUri()) && p.isReadPermission()) read = true;
        if (!read) throw new SecurityException();
        m.startActivity(
            new Intent(Intent.ACTION_VIEW)
                .setDataAndType(root(tree), Document.MIME_TYPE_DIR)
                .putExtra(EXTRA_INITIAL_URI, root(tree))
                .addFlags(1));
        return;
      } catch (Exception e) {
        m.shelf.toast(
            t(
                "Dosyalar açılamadı. Uygulama listesini gösteriyorum.",
                "Files unavailable. Showing downloads here."));
      }
    if (!location().isEmpty()) {
      m.downloads.show();
      return;
    }
    new Sheet(m)
        .setMessage(
            t(
                "Özel klasörü yalnız uygulama açabilir. Yeni indirmeler için Dosyalar'da görünen"
                    + " bir klasör seçebilirsin.",
                "Only the app can browse private storage. Choose a shared folder for future"
                    + " downloads."))
        .setPositiveButton(t("İndirilenler", "Downloads"), (d, i) -> m.downloads.show())
        .setNeutralButton(t("Klasör seç", "Choose folder"), (d, i) -> choose(m))
        .show();
  }

  static String unique(String raw) {
    String base = Catalog.display(raw);
    String ext =
        raw != null && Catalog.AUDIO.matcher(raw).find()
            ? raw.substring(raw.lastIndexOf('.'))
            : ".audio";
    return Portable.safe(base) + " - " + UUID.randomUUID().toString().substring(0, 10) + ext;
  }

  static String mime(String name) {
    String m =
        android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(
                name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
    return m != null && m.startsWith("audio/") ? m : "application/octet-stream";
  }

  static Uri write(
      ContentResolver resolver,
      Uri parent,
      String name,
      InputStream input,
      long length,
      BooleanSupplier cancelled,
      boolean seekable)
      throws Exception {
    if (input == null || cancelled.getAsBoolean()) throw new IOException();
    Uri out = createDocument(resolver, parent, mime(name), name);
    if (out == null || out.equals(parent)) throw new IOException();
    long size = 0;
    try {
      try (OutputStream dest = resolver.openOutputStream(out, "w")) {
        byte[] bytes = new byte[65536];
        int n;
        while ((n = input.read(bytes)) != -1) {
          if (cancelled.getAsBoolean()) throw new InterruptedIOException();
          dest.write(bytes, 0, n);
          size += n;
        }
      }
      if (size == 0 || length > 0 && size != length || cancelled.getAsBoolean())
        throw new IOException();
      if (seekable)
        try (android.os.ParcelFileDescriptor fd = resolver.openFileDescriptor(out, "r")) {
          if (fd == null || fd.getStatSize() != size) throw new IOException();
          android.system.Os.lseek(fd.getFileDescriptor(), 0, android.system.OsConstants.SEEK_CUR);
        }
      return out;
    } catch (Exception failure) {
      try {
        deleteDocument(resolver, out);
      } catch (Exception ignored) {
      }
      throw failure;
    }
  }

  static void delete(Main m, String id, Uri expected) {
    Offline.jobs.execute(
        () -> {
          try {
            if (!expected.equals(copyUri(id)) || !deleteDocument(m.getContentResolver(), expected))
              throw new IOException();
            if (expected.equals(copyUri(id))) prefs.edit().remove(Offline.PREFIX + id).apply();
            m.runOnUiThread(
                () -> {
                  if (!m.isDestroyed()) m.refreshList();
                });
          } catch (Exception e) {
            m.runOnUiThread(
                () -> {
                  if (m.isDestroyed()) return;
                  new Sheet(m)
                      .setMessage(
                          t(
                              "Kopyaya erişilemiyor. Yalnızca indirme kaydını kaldırmak ister"
                                  + " misin?",
                              "Copy unavailable. Forget only this download record?"))
                      .setNegativeButton(android.R.string.cancel, null)
                      .setPositiveButton(
                          t("Kaydı kaldır", "Forget"),
                          (d, i) -> {
                            if (expected.equals(copyUri(id))) Offline.remove(m, id);
                            m.refreshList();
                          })
                      .show();
                });
          }
        });
  }
}
