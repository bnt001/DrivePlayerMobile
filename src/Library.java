package io.github.bnt001.driveplayermobile;

import static android.provider.DocumentsContract.Document.*;

import android.app.Application;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class Library extends Application {
  static final Order o = new Order();
  static SharedPreferences prefs;
  static boolean english, mint;
  static Runnable refresh;
  static final ExecutorService worker = Executors.newSingleThreadExecutor();

  static String t(String tr, String en) {
    return english ? en : tr;
  }

  public void onCreate() {
    super.onCreate();
    prefs = getSharedPreferences("library", 0);
    english = prefs.getBoolean("en", false);
    mint = prefs.getBoolean("mint", false);
    o.shuffle = prefs.getBoolean("shuffle", false);
    o.repeat = prefs.getInt("repeat", 0);
    o.stars.addAll(prefs.getStringSet("stars", Collections.emptySet()));
    try {
      JSONArray data = new JSONArray(prefs.getString("tracks", "[]"));
      for (int i = 0; i < data.length(); i++) {
        JSONArray row = data.getJSONArray(i);
        o.titles.put(row.getString(0), row.getString(1));
      }
      JSONArray q = new JSONArray(prefs.getString("queue", "[]"));
      for (int i = 0; i < q.length(); i++) o.queue.add(q.getString(i));
    } catch (JSONException ignored) {
    }
    Catalog.load();
    Offline.migrateOwners();
    Offline.clean(this);
    DriveCache.clean(this);
    FolderSync.restore(this);
    o.current = prefs.getString("current", "");
    o.refill();
  }

  static void save(boolean tracks) {
    SharedPreferences.Editor e = prefs.edit();
    if (tracks) {
      Catalog.persist();
      JSONArray data = new JSONArray();
      o.titles.forEach((id, title) -> data.put(new JSONArray().put(id).put(title)));
      e.putString("tracks", data.toString());
    }
    e.putBoolean("en", english)
        .putBoolean("mint", mint)
        .putBoolean("shuffle", o.shuffle)
        .putInt("repeat", o.repeat)
        .putStringSet("stars", new HashSet<>(o.stars))
        .putString("current", o.current)
        .putString("queue", new JSONArray(o.queue).toString())
        .apply();
    if (Audio.live != null) Audio.live.mix.sync();
    if (refresh != null) refresh.run();
  }

  static void scan(ContentResolver r, Uri uri, boolean tree, Map<String, String> found) {
    r.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
    queryFiles(r, uri, tree, found);
  }

  static void queryFiles(ContentResolver r, Uri uri, boolean tree, Map<String, String> found) {
    Uri query =
        tree
            ? DocumentsContract.buildChildDocumentsUriUsingTree(
                uri, DocumentsContract.getTreeDocumentId(uri))
            : uri;
    try (Cursor c =
        r.query(
            query,
            new String[] {COLUMN_DOCUMENT_ID, COLUMN_DISPLAY_NAME, COLUMN_MIME_TYPE},
            null,
            null,
            null)) {
      if (c == null) throw new IllegalStateException();
      while (c.moveToNext()) {
        String name = c.getString(1);
        if (name != null
            && (!tree
                || String.valueOf(c.getString(2)).startsWith("audio/")
                || Catalog.AUDIO.matcher(name).find())) {
          Uri id = tree ? DocumentsContract.buildDocumentUriUsingTree(uri, c.getString(0)) : uri;
          found.put(id.toString(), name);
        }
      }
    }
  }
}
