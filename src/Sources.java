package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.view.*;
import android.widget.*;
import java.util.*;

// Folders use the same viewport and persistent transport as the track list.
final class Sources extends BaseAdapter {
  final Main m;
  final ArrayList<String> ids = new ArrayList<>();
  final Map<String, Integer> counts = new HashMap<>();
  LinearLayout header;
  TextView back, heading, action, add;

  Sources(Main main) {
    m = main;
  }

  void attach(LinearLayout tools) {
    header = new LinearLayout(m);
    tools.addView(header, new LinearLayout.LayoutParams(0, -1, 1));
    header.setGravity(Gravity.CENTER_VERTICAL);
    back = m.label(header, "‹", 30, 0, () -> m.onBackPressed());
    back.setContentDescription(t("Geri", "Back"));
    heading = m.label(header, "", 18, 1, null);
    heading.setGravity(Gravity.CENTER_VERTICAL);
    heading.setTypeface(null, 1);
    heading.setPadding(m.dp(8), 0, 0, 0);
    heading.setAccessibilityHeading(true);
    add = m.label(header, "＋", 22, 0, () -> m.songs.choose(m.source));
    add.setContentDescription(t("Parça ekle", "Add track"));
    action =
        m.label(
            header,
            "＋",
            23,
            0,
            () -> {
              if (m.tab == 5) m.shelf.create(null);
              else if (m.tab == 6) m.shelf.playlist(m.source);
              else if (m.tab == 3) m.add();
              else if (m.tab == 4) m.shelf.actions(m.source);
            });
  }

  void update() {
    boolean overview = m.tab == 3, detail = m.tab == 4, queue = m.tab == 2;
    m.highlight(m.folderTab, overview || detail);
    m.search.setVisibility(m.tab < 2 ? View.VISIBLE : View.GONE);
    header.setVisibility(m.tab >= 2 ? View.VISIBLE : View.GONE);
    if (overview) {
      ids.clear();
      ids.addAll(Catalog.folders.keySet());
      counts.clear();
      for (String key : Catalog.parents.values()) counts.merge(key, 1, Integer::sum);
      for (String key : Catalog.layout.keySet()) counts.put(key, Catalog.members(key).size());
      notifyDataSetChanged();
    }
    if (m.tab == 5 || m.tab == 7) {
      ids.clear();
      counts.clear();
      ids.add(null);
      if (m.tab == 5) {
        ids.addAll(Catalog.lists.keySet());
        Catalog.lists.forEach((k, v) -> counts.put(k, v.size()));
      } else {
        ids.addAll(m.downloads.folders.keySet());
        counts.put(null, m.downloads.single.size());
        m.downloads.folders.forEach((k, v) -> counts.put(k, v.size()));
      }
      notifyDataSetChanged();
    }
    heading.setText(
        m.tab == 5
            ? t("Çalma listeleri", "Playlists")
            : m.tab == 6
                ? m.source
                : m.tab == 7
                    ? t("İndirilenler", "Downloads")
                    : m.tab == 8
                        ? (m.source == null
                            ? t("İndirilen şarkılar", "Downloaded songs")
                            : Catalog.folders.get(m.source))
                        : overview
                            ? t("Klasörler", "Folders") + "  ·  " + ids.size()
                            : queue
                                ? t("Çalma sırası", "Queue") + "  ·  " + o.queue.size()
                                : detail ? Catalog.folders.get(m.source) : "");
    add.setVisibility(
        detail && m.source != null && !m.source.startsWith("drive:") ? View.VISIBLE : View.GONE);
    action.setVisibility(queue || m.tab >= 7 ? View.GONE : View.VISIBLE);
    m.glyph(action, overview || m.tab == 5 ? R.drawable.plus : R.drawable.more);
    action.setContentDescription(
        m.tab == 5
            ? t("Yeni liste", "New playlist")
            : m.tab == 6
                ? t("Liste işlemleri", "Playlist actions")
                : overview
                    ? t("Kaynak ekle", "Add source")
                    : t("Klasör işlemleri", "Folder actions"));
    action.setTextColor(m.accent);
    BaseAdapter active = overview || m.tab == 5 || m.tab == 7 ? this : m.adapter;
    if (m.list.getAdapter() != active) m.list.setAdapter(active);
  }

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
    String key = ids.get(i);
    LinearLayout row = new LinearLayout(m);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(m.dp(14), m.dp(13), m.dp(8), m.dp(13));
    row.setBackground(m.round(m.panel));
    ImageView icon = new ImageView(m);
    boolean playlists = m.tab == 5, downloads = m.tab == 7;
    icon.setImageResource(
        key == null ? R.drawable.download : playlists ? R.drawable.queue : R.drawable.folder);
    icon.setScaleType(ImageView.ScaleType.CENTER);
    icon.setColorFilter(m.accent);
    icon.setBackground(m.round(Main.tint(m.panel, m.accent, .14f)));
    row.addView(icon, m.dp(48), m.dp(48));
    LinearLayout info = new LinearLayout(m);
    info.setOrientation(1);
    info.setPadding(m.dp(14), 0, 0, 0);
    row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
    TextView name = new TextView(m);
    name.setText(
        playlists
            ? (key == null ? t("İndirilenler", "Downloads") : key)
            : key == null ? t("İndirilen şarkılar", "Downloaded songs") : Catalog.folders.get(key));
    name.setTextSize(m.large ? 20 : 17);
    name.setTypeface(null, 1);
    name.setTextColor(0xfffaf8ff);
    name.setMaxLines(2);
    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
    info.addView(name);
    TextView detail = new TextView(m);
    detail.setTextSize(14);
    detail.setTextColor(m.accent);
    int n = counts.getOrDefault(key, 0);
    detail.setText(
        playlists && key == null
            ? t("Şarkılar ve klasörler", "Songs and folders")
            : (playlists
                    ? t("Liste", "Playlist")
                    : downloads
                        ? (key == null
                            ? t("Tekil", "Individual")
                            : t("İndirilen klasör", "Downloaded folder"))
                        : key.startsWith("drive:") ? "Google Drive" : t("Cihaz", "Device"))
                + "   ·   "
                + n
                + (downloads && key != null
                    ? " / "
                        + prefs.getStringSet(Downloads.group(key), Collections.emptySet()).size()
                    : "")
                + t(" parça", n == 1 ? " track" : " tracks"));
    info.addView(detail);
    TextView arrow = m.label(row, "›", 27, 0, null);
    m.glyph(arrow, R.drawable.back);
    arrow.setRotation(180);
    arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    row.setFocusable(true);
    row.setOnClickListener(
        v -> m.section(playlists ? (key == null ? 7 : 6) : downloads ? 8 : 4, key));
    return row;
  }
}
