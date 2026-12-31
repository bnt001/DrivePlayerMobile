package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.net.*;
import java.util.*;

final class Downloads extends ConnectivityManager.NetworkCallback {
  final Main m;
  boolean offline, active;

  Downloads(Main m) {
    this.m = m;
  }

  static String group(String k) {
    return "folderJob/" + k;
  }

  static void mark(String k) {
    prefs.edit().putStringSet(group(k), new HashSet<>(Catalog.members(k))).apply();
  }

  final Map<String, List<String>> folders = new LinkedHashMap<>();
  final List<String> single = new ArrayList<>();

  void collect() {
    single.clear();
    folders.clear();
    Set<String> grouped = new HashSet<>();
    for (String k : Catalog.folders.keySet()) {
      Set<String> job = prefs.getStringSet(group(k), null);
      if (job == null) job = Collections.emptySet();
      final Set<String> manual = job;
      List<String> items = Catalog.members(k);
      items.removeIf(
          id ->
              ((!manual.contains(id) && !k.equals(prefs.getString("source/" + id, "")))
                      || !Offline.manual(m, id))
                  && FolderSync.local(m, id) == null);
      if (!items.isEmpty()) {
        folders.put(k, items);
        grouped.addAll(items);
      }
    }
    for (String id : o.titles.keySet())
      if (Offline.manual(m, id) && !grouped.contains(id)) single.add(id);
  }

  void show() {
    collect();
    String songs = t("İndirilen şarkılar", "Downloaded songs"),
        dirs = t("İndirilen klasörler", "Downloaded folders");
    List<String> names = new ArrayList<>();
    List<List<String>> groups = new ArrayList<>();
    for (String k : folders.keySet()) {
      List<String> ids = folders.get(k);
      groups.add(ids);
      names.add(
          Catalog.folders.get(k)
              + "   ·   "
              + ids.size()
              + " / "
              + Math.max(ids.size(), prefs.getStringSet(group(k), Collections.emptySet()).size()));
    }
    List<String> tracks = new ArrayList<>(single);
    m.shelf.menu(
        t("İndirilenler", "Downloads"),
        Arrays.asList(songs + "   ·   " + tracks.size(), dirs + "   ·   " + names.size()),
        i -> {
          if (i == 0) m.shelf.tracks(songs, tracks);
          else m.shelf.menu(dirs, names, n -> m.shelf.tracks(names.get(n), groups.get(n)));
        });
  }

  void check() {
    if (!active || m.isDestroyed()) return;
    ConnectivityManager c = m.getSystemService(ConnectivityManager.class);
    NetworkCapabilities cap = c.getNetworkCapabilities(c.getActiveNetwork());
    boolean lost = cap == null || !cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    changed(lost);
  }

  void changed(boolean lost) {
    if (offline == lost) return;
    offline = lost;
    if (lost
        && m.tab == 0
        && m.search.length() == 0
        && !m.car.shown
        && (m.playing.dialog == null || !m.playing.dialog.isShowing())) {
      collect();
      if (!folders.isEmpty() || !single.isEmpty()) {
        m.section(7, null);
        return;
      }
    }
    m.refreshList();
  }

  final Runnable update = this::check;

  void debounce() {
    m.handler.removeCallbacks(update);
    m.handler.postDelayed(update, 900);
  }

  public void onLost(Network n) {
    debounce();
  }

  public void onCapabilitiesChanged(Network n, NetworkCapabilities c) {
    debounce();
  }

  void watch(boolean start) {
    active = start;
    ConnectivityManager c = m.getSystemService(ConnectivityManager.class);
    try {
      if (start) {
        c.registerDefaultNetworkCallback(this);
        debounce();
      } else {
        c.unregisterNetworkCallback(this);
        m.handler.removeCallbacks(update);
      }
    } catch (RuntimeException ignored) {
    }
  }
}
