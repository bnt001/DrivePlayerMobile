package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.prefs;
import static org.junit.Assert.*;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.ParcelFileDescriptor;
import java.io.*;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, application = Library.class)
public class DriveCacheTest {
  private Context c;
  private final String account = "cache@example.test";

  @Before
  public void setup() {
    c = RuntimeEnvironment.getApplication();
    prefs.edit().clear().putString("account", account).apply();
    DriveCache.clear(c);
  }

  File sample(long bytes) throws IOException {
    File file = File.createTempFile("test-cache", ".tmp", c.getCacheDir());
    try (RandomAccessFile out = new RandomAccessFile(file, "rw")) {
      out.setLength(bytes);
    }
    return file;
  }

  void retain(String id, long length) throws IOException {
    File f = sample(length);
    assertTrue(DriveCache.retain(c, account, id, f, DriveCache.generation()));
    assertFalse(f.exists());
  }

  boolean cached(String id) throws IOException {
    try (ParcelFileDescriptor f = DriveCache.open(c, account, id)) {
      return f != null;
    }
  }

  @Test
  public void defaultLimitAndLeastRecentlyUsedEviction() throws Exception {
    assertEquals(300, DriveCache.limitMb());
    DriveCache.setLimit(c, 100);
    retain("drive:a", 40000000);
    retain("drive:b", 40000000);
    assertTrue(cached("drive:a"));
    retain("drive:c", 40000000);
    assertFalse(cached("drive:b"));
    assertTrue(cached("drive:a"));
    assertTrue(cached("drive:c"));
    assertEquals(80000000L, DriveCache.bytes(c));
  }

  @Test
  public void shrinkDisableAndGenerationGuard() throws Exception {
    retain("drive:a", 60000000);
    retain("drive:b", 60000000);
    DriveCache.setLimit(c, 100);
    assertEquals(60000000L, DriveCache.bytes(c));
    assertFalse(cached("drive:a"));
    long generation = DriveCache.generation();
    File temp = sample(1024);
    DriveCache.clear(c);
    assertFalse(DriveCache.retain(c, account, "drive:old", temp, generation));
    assertTrue(temp.exists());
    DriveCache.setLimit(c, 0);
    assertFalse(DriveCache.retain(c, account, "drive:off", temp, DriveCache.generation()));
    assertFalse(cached("drive:b"));
    assertEquals(0, DriveCache.bytes(c));
    DriveCache.setLimit(c, 300);
    assertFalse(DriveCache.retain(c, account, "drive:old", temp, generation));
    temp.delete();
  }

  @Test
  public void accountIsolationOversizedAndOfflineCopies() throws Exception {
    DriveCache.setLimit(c, 100);
    File tooLarge = sample(100000001);
    assertFalse(DriveCache.retain(c, account, "drive:large", tooLarge, DriveCache.generation()));
    assertTrue(tooLarge.exists());
    tooLarge.delete();
    retain("drive:track", 10);
    File offline = new File(Offline.dir(c), "offline-test");
    Offline.dir(c).mkdirs();
    try (FileOutputStream out = new FileOutputStream(offline)) {
      out.write(1);
    }
    prefs.edit().putString("account", "other@example.test").apply();
    assertNull(DriveCache.open(c, account, "drive:track"));
    assertNull(DriveCache.open(c, Drive.user(), "drive:track"));
    DriveCache.clear(c);
    assertTrue(offline.exists());
    assertEquals(0, DriveCache.bytes(c));
    offline.delete();
  }

  public static class CacheAudio extends Audio {
    long length;
    byte[] bytes;

    @Override
    public void onCreate() {}

    @Override
    boolean accepts(MediaPlayer p) {
      return true;
    }

    @Override
    void prepare(MediaPlayer p, ParcelFileDescriptor fd, long offset, long size) {
      length = size;
      try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(fd)) {
        bytes = in.readAllBytes();
      } catch (IOException e) {
        throw new AssertionError(e);
      }
    }

    @Override
    public void onDestroy() {}
  }

  @org.junit.After
  public void cleanup() {
    DriveCache.clear(c);
    prefs.edit().clear().commit();
  }

  @Test
  public void firstFetchAndReplayAfterOtherTracks() throws Exception {
    int[] requests = {0};
    Drive.PlaybackSource source =
        (context, owner, url) -> {
          assertEquals(account, owner);
          requests[0]++;
          return new java.net.HttpURLConnection(new java.net.URL(url)) {
            public void connect() {}

            public void disconnect() {}

            public boolean usingProxy() {
              return false;
            }

            public long getContentLengthLong() {
              return getURL().getPath().contains("partial") ? 8 : 4;
            }

            public InputStream getInputStream() {
              return new ByteArrayInputStream(new byte[] {1, 2, 3, 4});
            }
          };
        };
    var ctl = Robolectric.buildService(CacheAudio.class).create();
    try {
      CacheAudio a = ctl.get();
      for (String id : new String[] {"a", "b", "c", "a"}) {
        a.bytes = null;
        Drive.play(a, null, "drive:" + id, source);
        assertArrayEquals(new byte[] {1, 2, 3, 4}, a.bytes);
      }
      assertEquals(3, requests[0]);
      assertEquals(12, DriveCache.bytes(c));
      try {
        Drive.play(a, null, "drive:partial", source);
        fail("Incomplete body");
      } catch (EOFException expected) {
      }
      assertFalse(cached("drive:partial"));
      DriveCache.setLimit(c, 0);
      Drive.play(a, null, "drive:a", source);
      Drive.play(a, null, "drive:a", source);
      assertEquals(6, requests[0]);
      assertEquals(0, DriveCache.bytes(c));
    } finally {
      ctl.destroy();
    }
  }

  @Test
  public void playbackReusesCachedBytesWithoutDriveRequest() throws Exception {
    byte[] original = {1, 2, 3, 4, 5};
    File f = sample(0);
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(original);
    }
    assertTrue(DriveCache.retain(c, account, "drive:replay", f, DriveCache.generation()));
    org.robolectric.android.controller.ServiceController<CacheAudio> controller =
        Robolectric.buildService(CacheAudio.class).create();
    try {
      CacheAudio a = controller.get();
      // No Google credentials or live Drive endpoint are needed for a cache hit.
      Drive.play(a, null, "drive:replay");
      assertEquals(original.length, a.length);
      assertArrayEquals(original, a.bytes);
      retain("drive:other", 10);
      Drive.play(a, null, "drive:replay");
      assertArrayEquals(original, a.bytes);
    } finally {
      controller.destroy();
    }
  }
}
