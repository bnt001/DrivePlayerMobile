package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Catalog.*;
import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Shelf {
  static final int EXPORT = 430;
  final Main m;
  final FolderEdit edit;
  Portable pending;
  String exporting;

  Shelf(Main m) {
    this.m = m;
    edit = new FolderEdit(m);
  }

  void toast(String message) {
    Toast.makeText(m, message, Toast.LENGTH_LONG).show();
  }

  void menu(String heading, List<String> names, java.util.function.IntConsumer pick) {
    if (names.isEmpty()) {
      toast(t("Henüz öğe yok", "Nothing here yet"));
      return;
    }
    new Sheet(m)
        .setTitle(heading)
        .setItems(names.toArray(new String[0]), (d, i) -> pick.accept(i))
        .setNegativeButton(t("Kapat", "Close"), null)
        .show();
  }

  void ask(String heading, String initial, java.util.function.Consumer<String> run) {
    EditText input = new EditText(m);
    input.setSingleLine();
    input.setText(initial);
    input.selectAll();
    AlertDialog d =
        new Sheet(m)
            .setTitle(heading)
            .setView(input)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(t("Devam", "Continue"), null)
            .show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              String value = input.getText().toString().trim();
              if (!valid(value)) {
                input.setError(t("Geçerli bir ad gir", "Enter a valid name"));
                return;
              }
              d.dismiss();
              run.accept(value);
            });
  }

  void create(String id) {
    ask(
        t("Yeni çalma listesi", "New playlist"),
        "",
        name -> {
          for (String existing : lists.keySet())
            if (existing.equalsIgnoreCase(name)) {
              toast(t("Bu ad kullanılıyor", "Name already used"));
              return;
            }
          ArrayList<String> items = new ArrayList<>();
          if (id != null) items.add(id);
          lists.put(name, items);
          persist();
          m.refreshList();
          toast(name + t(" oluşturuldu", " created"));
        });
  }

  void enqueue(String id) {
    if (!o.queue.contains(id)) {
      o.queue.add(id);
      save(false);
      toast(t("Sıraya eklendi", "Added to queue"));
    } else toast(t("Zaten sırada", "Already queued"));
  }

  void addTo(String id) {
    ArrayList<String> keys = new ArrayList<>(lists.keySet());
    List<String> options =
        new ArrayList<>(
            Arrays.asList(
                t("＋ Yeni çalma listesi", "＋ New playlist"),
                t("Sıraya ekle", "Add to queue"),
                Offline.label(m, id),
                t("Klasöre git", "Open folder")));
    for (String key : keys) options.add("♫  " + key);
    menu(
        title(id),
        options,
        i -> {
          if (i == 0) create(id);
          else if (i == 1) {
            enqueue(id);
          } else if (i == 2) download(id);
          else if (i == 3) go(id);
          else {
            String key = keys.get(i - 4);
            List<String> items = lists.get(key);
            if (items.contains(id)) {
              toast(t("Zaten listede", "Already in playlist"));
              return;
            }
            items.add(id);
            persist();
            toast(key + t(" listesine eklendi", " · Added"));
          }
        });
  }

  void download(String id) {
    boolean synced = FolderSync.local(m, id) != null;
    if (!Offline.manual(m, id) && synced) {
      new Sheet(m)
          .setTitle(title(id))
          .setMessage(
              t(
                  "Bu parça otomatik eşitlemeyle indirildi. Çevrimdışı dinleyebilirsin. Kopyayı"
                      + " klasörün eşitleme ayarı yönetir.",
                  "Downloaded by auto sync and available offline. This copy is managed by the"
                      + " folder's sync setting."))
          .setPositiveButton(android.R.string.ok, null)
          .show();
      return;
    }
    if (!Offline.manual(m, id)) {
      Offline.start(m, Collections.singletonList(id));
      return;
    }
    new Sheet(m)
        .setTitle(title(id))
        .setMessage(
            t(
                synced
                    ? "Manuel kopya silinsin mi? Eşitleme kopyası kalacak."
                    : "Yalnızca indirilen kopya bulunduğu konumdan silinsin mi?",
                synced
                    ? "Delete the manual copy? The synced copy will remain."
                    : "Delete only the app's offline copy?"))
        .setPositiveButton(
            t("Sil", "Delete"),
            (d, i) -> {
              Uri stored = Storage.copyUri(id);
              if (stored != null) Storage.delete(m, id, stored);
              else Offline.remove(m, id);
              m.refreshList();
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  void open() {
    ArrayList<String> keys = new ArrayList<>(lists.keySet());
    ArrayList<String> options =
        new ArrayList<>(
            Arrays.asList(
                t("İndirilenler", "Downloads"), t("＋ Yeni çalma listesi", "＋ New playlist")));
    for (String name : keys) options.add("♫  " + name + "  ·  " + lists.get(name).size());
    menu(
        t("Çalma listeleri", "Playlists"),
        options,
        i -> {
          if (i == 0) {
            m.downloads.show();
          } else if (i == 1) create(null);
          else playlist(keys.get(i - 2));
        });
  }

  void go(String id) {
    String parent = parents.get(id);
    if (parent == null) {
      toast(
          t(
              "Klasör bilgisi yok. Kaynağı klasör olarak yeniden ekle.",
              "Folder unavailable. Add the source as a folder again."));
      return;
    }
    m.section(4, parent);
  }

  void actions(String key) {
    List<String> ids = members(key);
    String name = folders.get(key);
    List<String> labels =
        new ArrayList<>(
            Arrays.asList(
                t("Kaynağı aç", "Open source"),
                t("Klasörü indir", "Download folder"),
                t("Kaynağı yeniden adlandır", "Rename source folder"),
                t("Klasörü yenile", "Refresh folder")));
    if (key.startsWith("drive:")) labels.add(t("Otomatik eşitleme", "Auto sync"));
    menu(
        name,
        labels,
        i -> {
          if (i == 0) {
            edit.open(key);
          } else if (i == 1) {
            if (ids.isEmpty()) {
              toast(t("Klasör boş", "Folder is empty"));
              return;
            }
            Downloads.mark(key);
            Offline.start(m, ids);
          } else if (i == 3) refreshFolder(key);
          else if (i == 2) edit.rename(key);
          else if (i == 4) FolderSync.show(m, key);
        });
  }

  void refreshFolder(String key) {
    String user = Drive.user();
    boolean cloud = key.startsWith("drive:");
    toast(t("Denetleniyor…", "Checking…"));
    Library.worker.execute(
        () -> {
          try {
            Map<String, String> found = new LinkedHashMap<>();
            if (cloud)
              found.putAll(
                  m.drive.loadPage(
                          user, key.substring(6), new java.util.concurrent.atomic.AtomicBoolean())
                      .tracks);
            else
              Library.queryFiles(m.getContentResolver(), android.net.Uri.parse(key), true, found);
            m.runOnUiThread(
                () -> {
                  if (m.isDestroyed()
                      || !folders.containsKey(key)
                      || cloud && !user.equals(Drive.user())) return;
                  int before = members(key).size();
                  o.titles.putAll(found);
                  Catalog.attach(key, folders.get(key), found.keySet());
                  save(true);
                  toast(t("Yeni parça · ", "New tracks · ") + (members(key).size() - before));
                });
          } catch (Exception e) {
            m.runOnUiThread(
                () -> {
                  if (!m.isDestroyed())
                    toast(
                        cloud
                            ? Drive.describe(e)
                            : t("Klasör iznini yenile.", "Renew folder access."));
                });
          }
        });
  }

  void play(List<String> ids, int start) {
    if (start >= ids.size() || !o.titles.containsKey(ids.get(start))) return;
    o.queue.clear();
    for (String id : ids.subList(start + 1, ids.size())) if (!m.unavailable(id)) o.queue.add(id);
    save(false);
    m.command("open", ids.get(start));
  }

  void tracks(String heading, List<String> ids) {
    ArrayList<String> labels = new ArrayList<>();
    for (String id : ids) labels.add(title(id));
    menu(heading, labels, i -> play(ids, i));
  }

  void playlist(String name) {
    ArrayList<String> ids = lists.get(name);
    List<String> options =
        new ArrayList<>(
            Arrays.asList(
                t("Çal · Sırayı değiştir", "Play · Replace queue"),
                t("M3U8 dışa aktar", "Export M3U8"),
                t("Çevrimdışı indir", "Save offline"),
                t("Listeden çıkar", "Remove track"),
                t("Listeyi sil", "Delete playlist"),
                t("Parçaları ve listeyi dışa aktar", "Export tracks and playlist")));
    for (String id : ids) options.add("♫  " + title(id));
    menu(
        name,
        options,
        i -> {
          if (i == 4) {
            new Sheet(m)
                .setTitle(name)
                .setMessage(t("Sadece liste silinsin mi?", "Delete only the playlist?"))
                .setPositiveButton(
                    t("Sil", "Delete"),
                    (d, n) -> {
                      lists.remove(name);
                      persist();
                      m.refreshList();
                    })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
            return;
          }
          if (ids.isEmpty()) {
            toast(t("Parçanın yanındaki ＋ ile ekle", "Use ＋ next to a track to add music"));
            return;
          }
          if (i == 0) play(ids, 0);
          else if (i == 1) export(name);
          else if (i == 2) Offline.start(m, ids);
          else if (i == 3)
            menu(
                name,
                options.subList(6, options.size()),
                index -> {
                  ids.remove(index);
                  persist();
                  m.refreshList();
                  playlist(name);
                });
          else if (i == 5) new Portable(m, name, ids).choose();
          else play(ids, i - 6);
        });
  }

  void export(String name) {
    new Sheet(m)
        .setTitle(name + ".m3u8")
        .setMessage(
            t(
                "Yalnızca dosya adları paylaşılır. Sesler kopyalanmaz. Aynı klasördeki dosyalarla"
                    + " kullan. Telefonda veya varsa Drive'da yeni bir dosya seç.",
                "Exports file names only. Audio is not copied. Use alongside matching files. Create"
                    + " a new file on your phone or in Drive if offered."))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(
            t("Konum seç", "Choose location"),
            (d, i) -> {
              exporting = name;
              try {
                m.startActivityForResult(
                    new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/vnd.apple.mpegurl")
                        .putExtra(Intent.EXTRA_TITLE, name + ".m3u8"),
                    EXPORT);
              } catch (ActivityNotFoundException e) {
                exporting = null;
                toast(t("Dosya sağlayıcısı bulunamadı", "No document provider"));
              }
            })
        .show();
  }

  void write(Uri uri) {
    String name = exporting;
    exporting = null;
    if (!lists.containsKey(name) || !"content".equals(uri.getScheme())) return;
    final String text;
    try {
      text = m3u(lists.get(name));
    } catch (IllegalArgumentException e) {
      toast(t("Güvensiz dosya adı. Aktarım durduruldu.", "Unsafe file name. Export stopped."));
      return;
    }
    worker.execute(
        () -> {
          try {
            try (android.database.Cursor cursor =
                m.getContentResolver().query(uri, new String[] {"_size"}, null, null, null)) {
              if (cursor == null
                  || !cursor.moveToFirst()
                  || (!cursor.isNull(0) && cursor.getLong(0) > 0)) throw new IOException();
            }
            try (OutputStream stream = m.getContentResolver().openOutputStream(uri, "w")) {
              if (stream == null) throw new IOException();
              stream.write(text.getBytes(StandardCharsets.UTF_8));
            }
            m.runOnUiThread(() -> toast(t("Liste aktarıldı", "Playlist exported")));
          } catch (Exception e) {
            m.runOnUiThread(
                () ->
                    toast(
                        t(
                            "Yeni ve boş bir dosya seç. Yazma iznini kontrol et.",
                            "Choose a new empty file and check write access.")));
          }
        });
  }
}
