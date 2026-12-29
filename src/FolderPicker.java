package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

// Each selection is scoped to one connected account. Only completed batches change the catalog.
final class FolderPicker {
  final Drive drive;
  final Main m;
  final String account = Drive.user();
  final LinkedHashMap<String, String> chosen = new LinkedHashMap<>();
  final ArrayDeque<String[]> path = new ArrayDeque<>();

  interface Reader {
    Drive.Page read(String id, AtomicBoolean stop) throws Exception;
  }

  final Reader reader;

  FolderPicker(Drive d) {
    drive = d;
    m = d.m;
    reader = (id, stop) -> d.loadPage(account, id, stop);
  }

  FolderPicker(Drive d, Reader reader) {
    drive = d;
    m = d.m;
    this.reader = reader;
  }

  boolean valid() {
    return drive.alive() && account.equals(Drive.user());
  }

  void show(String id, String name, Drive.Page page) {
    if (!valid()) return;
    List<String> ids = new ArrayList<>(), names = new ArrayList<>();
    ids.add(id);
    names.add(name);
    for (int i = 0; i < page.ids.size(); i++)
      if (!page.ids.get(i).startsWith("drive:")) {
        ids.add(page.ids.get(i));
        names.add(page.labels.get(i).substring(3));
      }
    ListView rows = new ListView(m);
    Sheet sheet = new Sheet(m);
    AlertDialog dialog =
        sheet
            .setTitle(name)
            .setView(rows)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(t("Ekle", "Add"), null)
            .create();
    if (!path.isEmpty())
      dialog.setButton(
          -3, t("↑ Üst", "↑ Up"), (android.content.DialogInterface.OnClickListener) null);
    dialog.show();
    sheet.style(dialog);
    Runnable count =
        () -> {
          Button add = dialog.getButton(-1);
          add.setText(t("Ekle", "Add") + " (" + chosen.size() + ")");
          add.setEnabled(!chosen.isEmpty());
        };
    count.run();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              dialog.dismiss();
              fetch(id, name, true);
            });
    if (!path.isEmpty())
      dialog
          .getButton(-3)
          .setOnClickListener(
              v -> {
                dialog.dismiss();
                String[] up = path.pop();
                fetch(up[0], up[1], false);
              });
    rows.setAdapter(
        new BaseAdapter() {
          public int getCount() {
            return ids.size();
          }

          public String getItem(int i) {
            return ids.get(i);
          }

          public long getItemId(int i) {
            return i;
          }

          public View getView(int i, View old, ViewGroup parent) {
            String key = ids.get(i), label = names.get(i);
            LinearLayout row = new LinearLayout(dialog.getContext());
            row.setGravity(Gravity.CENTER_VERTICAL);
            CheckBox pick = new CheckBox(row.getContext());
            pick.setButtonTintList(android.content.res.ColorStateList.valueOf(m.accent));
            pick.setTextColor(0xfffaf8ff);
            row.setBackground(m.round(m.panel));
            pick.setText(i == 0 ? t("Bu klasördeki parçalar", "Tracks in this folder") : label);
            pick.setChecked(chosen.containsKey(key));
            pick.setMinHeight(m.dp(56));
            pick.setOnCheckedChangeListener(
                (v, on) -> {
                  if (on) chosen.put(key, label);
                  else chosen.remove(key);
                  count.run();
                });
            row.addView(pick, new LinearLayout.LayoutParams(0, -2, 1));
            if (i != 0) {
              TextView open = new TextView(row.getContext());
              open.setText("›");
              open.setTextColor(m.accent);
              open.setTextSize(32);
              open.setGravity(Gravity.CENTER);
              open.setContentDescription(t("Alt klasörleri aç · ", "Browse subfolders · ") + label);
              open.setOnClickListener(
                  v -> {
                    dialog.dismiss();
                    path.push(new String[] {id, name});
                    fetch(key, label, false);
                  });
              row.addView(open, m.dp(56), m.dp(56));
            }
            return row;
          }
        });
  }

  void fetch(String id, String title, boolean batch) {
    if (!valid()) return;
    AtomicBoolean stop = new AtomicBoolean();
    AlertDialog progress =
        new Sheet(m)
            .setTitle("Google Drive")
            .setMessage(t("Klasörler okunuyor…", "Reading folders…"))
            .setNegativeButton(android.R.string.cancel, (d, i) -> stop.set(true))
            .setOnCancelListener(d -> stop.set(true))
            .show();
    Map<String, String> requested = new LinkedHashMap<>(chosen);
    if (!batch) {
      requested.clear();
      requested.put(id, title);
    }
    worker.execute(
        () -> {
          Map<String, Drive.Page> pages = new LinkedHashMap<>();
          try {
            for (String key : requested.keySet()) {
              if (stop.get() || !valid()) return;
              int n = pages.size() + 1;
              m.runOnUiThread(
                  () -> {
                    if (progress.isShowing())
                      progress.setMessage(
                          n + " / " + requested.size() + "   " + requested.get(key));
                  });
              pages.put(key, reader.read(key, stop));
            }
            m.runOnUiThread(
                () -> {
                  if (stop.get() || !progress.isShowing() || !valid()) return;
                  progress.dismiss();
                  if (batch) commit(pages);
                  else show(id, title, pages.get(id));
                });
          } catch (Exception error) {
            m.runOnUiThread(
                () -> {
                  if (stop.get() || !progress.isShowing() || !valid()) return;
                  progress.dismiss();
                  new Sheet(m)
                      .setTitle(t("Kitaplık değişmedi", "Library unchanged"))
                      .setMessage(Drive.diagnosis(error, "FOLDERS"))
                      .setPositiveButton(
                          t("Tekrar dene", "Retry"), (d, i) -> fetch(id, title, batch))
                      .setNegativeButton(android.R.string.cancel, null)
                      .show();
                });
          }
        });
  }

  void commit(Map<String, Drive.Page> pages) {
    if (!valid() || !pages.keySet().equals(chosen.keySet())) return;
    LinkedHashMap<String, String> tracks = new LinkedHashMap<>();
    int skipped = 0;
    for (String key : chosen.keySet()) {
      Map<String, String> files = pages.get(key).tracks;
      if (files.isEmpty()) {
        skipped++;
        continue;
      }
      Catalog.attach("drive:" + key, chosen.get(key), files.keySet());
      tracks.putAll(files);
    }
    if (!tracks.isEmpty()) drive.insert(tracks);
    if (skipped > 0)
      m.shelf.toast(
          skipped + t(" klasörde erişilebilir ses yok.", " folders had no accessible audio."));
  }
}
