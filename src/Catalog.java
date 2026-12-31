package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.net.Uri;
import android.provider.DocumentsContract;
import java.util.*;
import java.util.regex.Pattern;
import org.json.*;

final class Catalog {
  static final Map<String, String> parents = new LinkedHashMap<>(), folders = new LinkedHashMap<>();
  static final Map<String, ArrayList<String>> lists = new LinkedHashMap<>();
  static final Map<String, ArrayList<String>> layout = new LinkedHashMap<>();
  static final Pattern AUDIO =
      Pattern.compile(
          "(?i)\\.(mp[123a]|m4[abpr]|aac|aacp|ac3|eac3|dts|flac|alac|aif[fc]?|ape|wav[e]?|wma|ogg|oga|opus|amr|awb|mid[i]?|rtttl|xmf|mxmf|imy|ota|rtx|3gpp?|3ga|mka|mp4|webm|weba|caf|aax|au|snd|dsf|dff|wv|mpc|tta|tak|pcm|adts|m4s|mod|s3m|it|xm|spx|ra|rm|asf|matroska|mkv)$");

  static String display(String raw) {
    if (raw == null) return "";
    String clean = AUDIO.matcher(raw).replaceFirst("");
    return clean.isEmpty() ? raw : clean;
  }

  static String title(String id) {
    return display(o.titles.get(id));
  }

  static String folderName(String id) {
    String parent = parents.get(id);
    return folders.getOrDefault(
        parent, id.startsWith("drive:") ? "Google Drive" : t("Yerel dosyalar", "Local files"));
  }

  static void load() {
    parents.clear();
    folders.clear();
    lists.clear();
    layout.clear();
    try {
      JSONObject data = new JSONObject(prefs.getString("catalog", "{}"));
      JSONObject p = data.optJSONObject("parents"),
          f = data.optJSONObject("folders"),
          l = data.optJSONObject("lists");
      JSONObject order = data.optJSONObject("layout");
      if (order != null)
        for (Iterator<String> it = order.keys(); it.hasNext(); ) {
          String key = it.next();
          JSONArray arr = order.getJSONArray(key);
          ArrayList<String> items = new ArrayList<>();
          for (int i = 0; i < arr.length(); i++)
            if (o.titles.containsKey(arr.getString(i))) items.add(arr.getString(i));
          layout.put(key, items);
        }
      if (p != null)
        for (Iterator<String> it = p.keys(); it.hasNext(); ) {
          String id = it.next();
          parents.put(id, p.getString(id));
        }
      if (f != null)
        for (Iterator<String> it = f.keys(); it.hasNext(); ) {
          String id = it.next();
          folders.put(id, f.getString(id));
        }
      if (l != null)
        for (Iterator<String> it = l.keys(); it.hasNext(); ) {
          String name = it.next();
          JSONArray a = l.getJSONArray(name);
          ArrayList<String> tracks = new ArrayList<>();
          for (int i = 0; i < a.length(); i++)
            if (o.titles.containsKey(a.getString(i))) tracks.add(a.getString(i));
          lists.put(name, tracks);
        }
    } catch (JSONException ignored) {
    }
    for (String key : o.titles.keySet()) {
      if (parents.containsKey(key) || !key.startsWith("content:")) continue;
      Uri u = Uri.parse(key);
      if (DocumentsContract.isTreeUri(u)) {
        String parent =
            DocumentsContract.buildDocumentUriUsingTree(u, DocumentsContract.getTreeDocumentId(u))
                .toString();
        parents.put(key, parent);
        folders.putIfAbsent(
            parent, DocumentsContract.getTreeDocumentId(u).replaceFirst("^.*[:/]", ""));
      }
    }
  }

  static void persist() {
    parents.keySet().retainAll(o.titles.keySet());
    Set<String> used = new HashSet<>(parents.values());
    used.addAll(FolderSync.keys());
    folders.keySet().retainAll(used);
    layout.keySet().retainAll(folders.keySet());
    for (List<String> group : layout.values()) group.removeIf(id -> !o.titles.containsKey(id));
    for (List<String> tracks : lists.values()) tracks.removeIf(id -> !o.titles.containsKey(id));
    try {
      JSONObject data =
          new JSONObject()
              .put("parents", new JSONObject(parents))
              .put("folders", new JSONObject(folders))
              .put("layout", new JSONObject(layout))
              .put("lists", new JSONObject(lists));
      prefs.edit().putString("catalog", data.toString()).apply();
    } catch (JSONException e) {
      throw new IllegalStateException(e);
    }
  }

  static void attach(String folder, String name, Collection<String> ids) {
    folders.put(folder, name);
    for (String id : ids) parents.put(id, folder);
  }

  static ArrayList<String> members(String folder) {
    LinkedHashSet<String> out = new LinkedHashSet<>();
    if (layout.containsKey(folder)) out.addAll(layout.get(folder));
    for (String id : o.titles.keySet()) if (folder.equals(parents.get(id))) out.add(id);
    return new ArrayList<>(out);
  }

  static boolean valid(String name) {
    return !name.isEmpty()
        && name.length() <= 90
        && !name.equals(".")
        && !name.equals("..")
        && !name.matches("(?s).*[\\p{Cntrl}/\\\\:*?\"<>|].*")
        && !name.endsWith(".");
  }

  static String m3u(List<String> ids) {
    StringBuilder out = new StringBuilder("#EXTM3U\n");
    for (String id : ids) {
      String raw = o.titles.get(id);
      if (raw == null
          || raw.matches("(?s).*[\\p{Cntrl}/\\\\:].*")
          || raw.equals(".")
          || raw.equals("..")) throw new IllegalArgumentException();
      out.append("#EXTINF:-1,").append(display(raw)).append("\n./").append(raw).append('\n');
    }
    return out.toString();
  }

  static void remap(
      String oldFolder, String newFolder, String newName, Map<String, String> changed) {
    Map<String, String> next = new LinkedHashMap<>();
    o.titles.forEach((k, v) -> next.put(changed.getOrDefault(k, k), v));
    o.titles.clear();
    o.titles.putAll(next);
    for (Map.Entry<String, String> e : changed.entrySet()) {
      String id = e.getKey(), newId = e.getValue();
      parents.remove(id);
      parents.put(newId, newFolder);
      if (o.stars.remove(id)) o.stars.add(newId);
      if (o.current.equals(id)) o.current = newId;
      Offline.move(id, newId);
    }
    if (layout.containsKey(oldFolder)) layout.put(newFolder, layout.remove(oldFolder));
    for (List<String> group : layout.values()) group.replaceAll(k -> changed.getOrDefault(k, k));
    for (List<String> list : lists.values()) list.replaceAll(k -> changed.getOrDefault(k, k));
    o.queue.replaceAll(k -> changed.getOrDefault(k, k));
    o.history.clear();
    o.refill();
    folders.remove(oldFolder);
    folders.put(newFolder, newName);
    save(true);
  }
}
