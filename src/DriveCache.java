package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.prefs;

import android.content.Context;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;

final class DriveCache {
  static final String LIMIT = "driveCacheMb";
  static final int DEFAULT_MB = 300;
  static final int[] SIZES = {0, 100, 200, 300, 500, 1000, 2000};
  private static final long MB = 1000000L;
  private static long generation, lastTouch;
  private static final java.util.regex.Pattern ENTRY =
      java.util.regex.Pattern.compile("[0-9a-f]{64}[.]audio");

  static int limitMb() {
    int n = prefs.getInt(LIMIT, DEFAULT_MB);
    return Arrays.binarySearch(SIZES, n) >= 0 ? n : DEFAULT_MB;
  }

  static File dir(Context c) {
    return new File(c.getCacheDir(), "drive-playback");
  }

  private static File[] entries(Context c) {
    File[] files = dir(c).listFiles(f -> ENTRY.matcher(f.getName()).matches() && f.isFile());
    return files == null ? new File[0] : files;
  }

  private static File entry(Context c, String account, String id) {
    try {
      byte[] hash =
          MessageDigest.getInstance("SHA-256")
              .digest((account + "\n" + id).getBytes(StandardCharsets.UTF_8));
      StringBuilder key = new StringBuilder(64);
      for (byte b : hash) {
        key.append(Character.forDigit((b >>> 4) & 15, 16));
        key.append(Character.forDigit(b & 15, 16));
      }
      return new File(dir(c), key + ".audio");
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static void touch(File file) {
    lastTouch = Math.max(System.currentTimeMillis(), lastTouch + 1);
    file.setLastModified(lastTouch);
  }

  private static long size(File[] files) {
    long total = 0;
    for (File f : files) total += f.length();
    return total;
  }

  static synchronized long bytes(Context c) {
    return size(entries(c));
  }

  static synchronized long generation() {
    return generation;
  }

  private static boolean validAccount(String account) {
    return !account.isEmpty() && account.equals(Drive.user());
  }

  static synchronized ParcelFileDescriptor open(Context c, String account, String id) {
    if (limitMb() == 0 || !validAccount(account) || !id.startsWith("drive:")) return null;
    File file = entry(c, account, id);
    if (!file.isFile() || file.length() <= 0) return null;
    try {
      ParcelFileDescriptor fd =
          ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
      touch(file);
      return fd;
    } catch (IOException missing) {
      return null;
    }
  }

  private static long trim(Context c, long target) {
    File[] files = entries(c);
    long total = size(files);
    if (total <= target) return total;
    Arrays.sort(files, Comparator.comparingLong(File::lastModified).thenComparing(File::getName));
    for (File f : files) {
      if (total <= target) break;
      long length = f.length();
      if (f.delete()) total -= length;
    }
    return total;
  }

  static synchronized boolean retain(
      Context c, String account, String id, File downloaded, long started) {
    long length = downloaded.length(), limit = limitMb() * MB;
    if (started != generation
        || !validAccount(account)
        || !id.startsWith("drive:")
        || length <= 0
        || length > limit) return false;
    File file = entry(c, account, id);
    if (file.isFile() && file.length() > 0) {
      touch(file);
      return false;
    }
    if (!dir(c).isDirectory() && !dir(c).mkdirs()) return false;
    if (trim(c, limit - length) > limit - length || !downloaded.renameTo(file)) return false;
    touch(file);
    return true;
  }

  static synchronized void remove(Context c, String account, String id) {
    if (validAccount(account) && id != null && id.startsWith("drive:"))
      entry(c, account, id).delete();
  }

  static synchronized void setLimit(Context c, int mb) {
    if (Arrays.binarySearch(SIZES, mb) < 0) throw new IllegalArgumentException("cache limit");
    prefs.edit().putInt(LIMIT, mb).apply();
    if (mb == 0) clear(c);
    else trim(c, mb * MB);
  }

  static synchronized void clean(Context c) {
    if (Drive.user().isEmpty() || limitMb() == 0) clear(c);
    else trim(c, limitMb() * MB);
  }

  static synchronized void clear(Context c) {
    generation++;
    for (File f : entries(c)) f.delete();
  }
}
