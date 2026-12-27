package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import org.json.*;

final class Updates {
  static final String repo = "bnt001/DrivePlayerMobile";
  static final ExecutorService jobs = Executors.newSingleThreadExecutor();
  final Main m;

  Updates(Main m) {
    this.m = m;
  }

  static boolean newer(String version, String local) {
    if (!version.matches("v[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}")) return false;
    String[] a = version.substring(1).split("\\."), b = local.split("\\.");
    for (int i = 0; i < 3; i++) {
      int d = Integer.parseInt(a[i]) - Integer.parseInt(b[i]);
      if (d != 0) return d > 0;
    }
    return false;
  }

  static JSONObject latest(JSONArray releases, String current, boolean preview) throws Exception {
    JSONObject best = null;
    for (int i = 0; i < releases.length(); i++) {
      JSONObject item = releases.getJSONObject(i);
      if (item.optBoolean("draft") || (!preview && item.optBoolean("prerelease"))) continue;
      String tag = item.optString("tag_name");
      if (newer(tag, current)) {
        best = item;
        current = tag.substring(1);
      }
    }
    return best;
  }

  static String checksum(String body) throws IOException {
    Matcher match =
        Pattern.compile("(?im)^APK SHA-256[: ]+[`]?([a-f0-9]{64})[`]?\\s*$").matcher(body);
    if (!match.find()) throw new IOException();
    return match.group(1);
  }

  static HttpURLConnection open(String url) throws Exception {
    HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
    h.setConnectTimeout(15000);
    h.setReadTimeout(30000);
    h.setInstanceFollowRedirects(false);
    h.setRequestProperty("User-Agent", "DrivePlayerMobile");
    if (h.getResponseCode() != 200) {
      h.disconnect();
      throw new IOException();
    }
    return h;
  }

  boolean alive() {
    return !m.isDestroyed() && !m.isFinishing();
  }

  void notice(String msg) {
    m.runOnUiThread(
        () -> {
          if (alive()) Toast.makeText(m, msg, Toast.LENGTH_LONG).show();
        });
  }

  void check() {
    boolean preview = prefs.getBoolean("preview", true);
    notice(t("GitHub sürümleri kontrol ediliyor…", "Checking GitHub releases…"));
    jobs.execute(
        () -> {
          try {
            String json =
                Drive.read(open("https://api.github.com/repos/" + repo + "/releases?per_page=30"));
            JSONObject item = latest(new JSONArray(json), installed().versionName, preview);
            if (item == null) {
              notice(t("Daha yeni sürüm bulunamadı.", "No newer version found."));
              return;
            }
            String tag = item.getString("tag_name"), hash = checksum(item.getString("body"));
            boolean pre = item.optBoolean("prerelease");
            m.runOnUiThread(
                () -> {
                  if (alive())
                    new AlertDialog.Builder(m)
                        .setTitle(tag + (pre ? t(" · Önizleme", " · Preview") : ""))
                        .setMessage(
                            t(
                                "GitHub üzerinden indirip imzayı doğrula. Kurulumu Android'de sen"
                                    + " onaylayacaksın.",
                                "Download from GitHub and verify the signature. You confirm"
                                    + " installation in Android."))
                        .setPositiveButton(t("İndir", "Download"), (d, i) -> download(tag, hash))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
                });
          } catch (Exception e) {
            notice(
                t(
                    "Sürüm bilgisi veya SHA-256 alınamadı.",
                    "Release information or SHA-256 unavailable."));
          }
        });
  }

  PackageInfo installed() throws Exception {
    return m.getPackageManager()
        .getPackageInfo(m.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
  }

  void download(String tag, String hash) {
    notice(t("Güncelleme indiriliyor…", "Downloading update…"));
    jobs.execute(
        () -> {
          File dir = new File(m.getCacheDir(), "updates");
          dir.mkdirs();
          File file = null;
          try {
            file = File.createTempFile("update", ".apk", dir);
            HttpURLConnection h =
                open(
                    "https://raw.githubusercontent.com/"
                        + repo
                        + "/"
                        + tag
                        + "/release/DrivePlayerMobile.apk");
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = h.getInputStream();
                FileOutputStream out = new FileOutputStream(file)) {
              byte[] buf = new byte[32768];
              int n, total = 0;
              while ((n = in.read(buf)) != -1) {
                if ((total += n) > 100 * 1024 * 1024) throw new IOException();
                out.write(buf, 0, n);
                digest.update(buf, 0, n);
              }
            } finally {
              h.disconnect();
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(String.format(Locale.ROOT, "%02x", b & 255));
            if (!hash.equalsIgnoreCase(hex.toString())) throw new SecurityException();
            PackageInfo apk =
                m.getPackageManager()
                    .getPackageArchiveInfo(
                        file.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
            if (!matches(installed(), apk, tag)) throw new SecurityException();
            File verified = file;
            m.runOnUiThread(
                () -> {
                  if (alive()) install(verified);
                });
          } catch (Exception e) {
            if (file != null) file.delete();
            notice(
                t(
                    "İndirme veya paket doğrulaması başarısız. Kurulum iptal edildi.",
                    "Download or package verification failed. Installation cancelled."));
          }
        });
  }

  static boolean matches(PackageInfo current, PackageInfo apk, String tag) {
    return apk != null
        && apk.signingInfo != null
        && apk.signingInfo.getApkContentsSigners() != null
        && apk.signingInfo.getApkContentsSigners().length > 0
        && current.packageName.equals(apk.packageName)
        && tag.equals("v" + apk.versionName)
        && apk.getLongVersionCode() > current.getLongVersionCode()
        && current.signingInfo != null
        && Arrays.equals(
            current.signingInfo.getApkContentsSigners(), apk.signingInfo.getApkContentsSigners());
  }

  File waiting;

  void install(File verified) {
    try {
      if (!m.getPackageManager().canRequestPackageInstalls()) {
        new AlertDialog.Builder(m)
            .setTitle(t("Kurulum izni", "Installation permission"))
            .setMessage(
                t(
                    "Bu kaynaktan yüklemeye izin verip geri dön. Kurulumdan sonra izni"
                        + " kapatabilirsin.",
                    "Allow installs from this source and return. You can disable the permission"
                        + " afterwards."))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(
                t("Ayarlar", "Settings"),
                (d, i) -> {
                  waiting = verified;
                  try {
                    m.startActivityForResult(
                        new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + m.getPackageName())),
                        212);
                  } catch (Exception e) {
                    waiting = null;
                    notice(t("Ayar açılamadı", "Setting unavailable"));
                  }
                })
            .show();
        return;
      }
      Uri uri = FileProvider.getUriForFile(m, m.getPackageName() + ".updates", verified);
      m.startActivity(
          new Intent(Intent.ACTION_VIEW)
              .setDataAndType(uri, "application/vnd.android.package-archive")
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    } catch (Exception e) {
      notice(t("Kurulum başlatılamadı.", "Could not open installer."));
    }
  }

  void resume() {
    File file = waiting;
    waiting = null;
    if (file != null && m.getPackageManager().canRequestPackageInstalls()) install(file);
  }
}
