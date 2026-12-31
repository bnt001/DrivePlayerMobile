package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;
import static org.junit.Assert.*;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.database.MatrixCursor;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.io.*;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, application = Library.class, qualifiers = "w390dp-h844dp-xhdpi")
public class MobileTest {
  private static boolean awake(Window window) {
    return (window.getAttributes().flags & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0;
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  public void liveScreenButton() {
    Main m = launch();
    m.carButton.performClick();
    settle();
    CheckBox button = m.car.keep;
    for (boolean on : new boolean[] {false, true, false}) {
      Shadows.shadowOf(button).clearWasInvalidated();
      button.performClick();
      assertSame(button, m.car.keep);
      assertEquals(on, button.isChecked());
      assertEquals(on, button.createAccessibilityNodeInfo().isChecked());
      assertEquals(on, prefs.getBoolean("carKeepScreen", !on));
      assertTrue(
          "TV redraw requested before another frame", Shadows.shadowOf(button).wasInvalidated());
      assertEquals(on, awake(m.getWindow()));
      Bitmap bitmap =
          Bitmap.createBitmap(button.getWidth(), button.getHeight(), Bitmap.Config.ARGB_8888);
      button.draw(new Canvas(bitmap));
      assertEquals(
          on ? Color.WHITE : m.panel,
          bitmap.getPixel(button.getWidth() / 2, button.getHeight() / 2));
      assertEquals(
          on ? Color.WHITE : m.panel,
          bitmap.getPixel(button.getWidth() / 2, button.getHeight() / 2 - m.dp(11)));
    }
    m.car.exit.performClick();
    m.carButton.performClick();
    assertFalse(m.car.keep.isChecked());
    assertFalse(awake(m.getWindow()));
    m.car.exit.performClick();
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w320dp-h640dp-xhdpi")
  public void screenButtonContrast() throws Exception {
    Main m = launch();
    for (boolean dark : new boolean[] {true, false}) {
      english = !dark;
      prefs.edit().putBoolean("oled", dark).apply();
      m.render();
      if (!dark) m.panel = Color.rgb(232, 232, 232);
      m.carButton.performClick();
      settle();
      CheckBox b = m.car.keep;
      assertEquals(dark ? "Ekranı açık tut" : "Keep screen on", b.getContentDescription());
      assertTrue(b.getText().length() == 0);
      for (boolean on : new boolean[] {true, false}) {
        if (b.isChecked() != on) b.performClick();
        render(m.car.screen, "screen-" + (dark ? "oled" : "light") + (on ? "-on" : "-off"));
        assertTrue(b.getWidth() >= m.dp(48) && b.getHeight() >= m.dp(48));
        assertEquals(on, awake(m.getWindow()));
        Bitmap bitmap = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
        b.draw(new Canvas(bitmap));
        assertEquals(
            on ? Color.WHITE : m.panel, bitmap.getPixel(b.getWidth() / 2, b.getHeight() / 2));
      }
      m.car.exit.performClick();
      settle();
    }
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h760dp-xhdpi")
  public void keepScreenOnlyWhileDrivingInForeground() throws Exception {
    var ctl = Robolectric.buildActivity(Main.class).setup();
    Main m = ctl.get();
    assertFalse(prefs.contains("carKeepScreen"));
    m.carButton.performClick();
    idle();
    settle();
    assertTrue(m.car.keep.isChecked());
    assertTrue(awake(m.getWindow()));
    render(m.car.screen, "car-keep-screen");
    assertTrue(m.car.keep.getHeight() >= m.dp(48));
    ctl.pause().stop();
    assertFalse(awake(m.getWindow()));
    ctl.restart().resume().visible();
    assertTrue(awake(m.getWindow()));
    m.car.keep.performClick();
    assertFalse(awake(m.getWindow()));
    assertFalse(prefs.getBoolean("carKeepScreen", true));
    ctl.recreate();
    m = ctl.get();
    if (!m.car.shown) m.carButton.performClick();
    assertFalse(m.car.keep.isChecked());
    assertFalse(awake(m.getWindow()));
    m.car.keep.performClick();
    assertTrue(awake(m.getWindow()));
    m.car.exit.performClick();
    assertFalse(awake(m.getWindow()));
    o.current = "demo:car";
    o.titles.put(o.current, "Demo");
    m.refreshList();
    m.title.performClick();
    idle();
    m.car.enter();
    Window dialogWindow = m.playing.dialog.getWindow();
    assertTrue(awake(dialogWindow));
    assertFalse(awake(m.getWindow()));
    m.car.keep.performClick();
    assertFalse(awake(dialogWindow));
    m.car.keep.performClick();
    assertTrue(awake(dialogWindow));
    m.car.leave();
    assertFalse(awake(dialogWindow));
    assertFalse(awake(m.getWindow()));
  }

  @Test
  public void mediaButtonRequiresExplicitPlayAndCar() {
    Main m = launch();
    o.current = "demo:track";
    o.titles.put(o.current, "Example");
    var ctl = Robolectric.buildService(Audio.class).create();
    Audio a = ctl.get();
    try {
      Intent i =
          new Intent(Intent.ACTION_MEDIA_BUTTON)
              .putExtra(
                  Intent.EXTRA_KEY_EVENT,
                  new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY));
      assertTrue(CarMediaButton.playRequest(i));
      assertFalse(CarMediaButton.eligible());
      a.rememberCarPosition(5500);
      assertTrue(CarMediaButton.eligible());
      new CarMediaButton().onReceive(m, i);
      assertNull(Shadows.shadowOf(m).getNextStartedService());
      Shadows.shadowOf(m.getApplication())
          .grantPermissions(android.Manifest.permission.BLUETOOTH_CONNECT);
      android.media.AudioDeviceInfo output =
          AudioDeviceInfoBuilder.newBuilder()
              .setType(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
              .build();
      Object port = org.robolectric.util.ReflectionHelpers.getField(output, "mPort");
      org.robolectric.util.ReflectionHelpers.setField(port, "mAddress", "02:00:00:00:00:01");
      Shadows.shadowOf(m.getSystemService(android.media.AudioManager.class))
          .setOutputDevices(java.util.Collections.singletonList(output));
      prefs.edit().putString(CarLink.KEY, "02:00:00:00:00:02").apply();
      new CarMediaButton().onReceive(m, i);
      assertNull(Shadows.shadowOf(m).getNextStartedService());
      prefs.edit().putString(CarLink.KEY, output.getAddress()).apply();
      new CarMediaButton().onReceive(m, i);
      assertEquals("carResume", Shadows.shadowOf(m).getNextStartedService().getAction());
      assertFalse(
          CarMediaButton.playRequest(new Intent(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)));
      assertFalse(
          CarMediaButton.playRequest(
              i.putExtra(
                  Intent.EXTRA_KEY_EVENT,
                  new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))));
      assertFalse(
          CarMediaButton.playRequest(
              i.putExtra(
                  Intent.EXTRA_KEY_EVENT,
                  new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))));
      assertTrue(
          CarMediaButton.playRequest(
              i.putExtra(
                  Intent.EXTRA_KEY_EVENT,
                  new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))));
      a.onTaskRemoved(new Intent());
      assertFalse(CarMediaButton.eligible());
    } finally {
      prefs.edit().remove(CarLink.KEY).apply();
      ctl.destroy();
    }
  }

  ImageButton downloadRow(Main m) {
    ViewGroup row = (ViewGroup) m.adapter.getView(m.visible.indexOf(trackId), null, m.list);
    return (ImageButton) row.getChildAt(5);
  }

  @Test
  public void syncedBadgeAfterBackgroundPublish() throws Exception {
    Main m = syncSetup();
    m.section(4, folderKey);
    FolderSync.start(m, folderKey, false);
    o.current = trackId;
    save(true);
    m.title.performClick();
    settle();
    assertFalse(m.playing.download.isActivated());
    Mirror r = new Mirror(m);
    r.execute();
    idle();
    File file = FolderSync.local(m, trackId);
    assertTrue(m.playing.download.isActivated());
    assertTrue(m.subtitle.getText().toString().startsWith("↓"));
    assertTrue(downloadRow(m).isActivated());
    assertTrue(downloadRow(m).getContentDescription().toString().contains("Otomatik eşitleme"));
    m.downloads.offline = true;
    assertFalse(m.unavailable(trackId));
    m.playing.download.performClick();
    idle();
    AlertDialog info = ShadowAlertDialog.getLatestAlertDialog();
    assertTrue(find(content(info), "Bu parça otomatik") != null);
    info.getButton(-1).performClick();
    idle();
    assertFalse(Offline.has(trackId));
    assertTrue(file.exists());
    prefs.edit().putString("account", "different").apply();
    m.refreshList();
    assertFalse(downloadRow(m).isActivated());
    assertFalse(m.playing.download.isActivated());
    prefs.edit().putString("account", "fixture").apply();
    java.nio.file.Files.write(file.toPath(), new byte[] {1});
    assertFalse(downloadRow(m).isActivated());
    assertTrue(m.unavailable(trackId));
    file.delete();
    m.refreshList();
    assertFalse(m.playing.download.isActivated());
  }

  @Test
  public void deletingManualKeepsSyncBadge() throws Exception {
    Main m = syncSetup();
    m.section(4, folderKey);
    FolderSync.start(m, folderKey, false);
    new Mirror(m).execute();
    Offline.dir(m).mkdirs();
    File manual = new File(Offline.dir(m), java.util.UUID.randomUUID().toString());
    java.nio.file.Files.write(manual.toPath(), new byte[] {1});
    prefs
        .edit()
        .putString(Offline.PREFIX + trackId, manual.getName())
        .putString(Offline.OWNER + trackId, Drive.user())
        .apply();
    downloadRow(m).performClick();
    idle();
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    assertFalse(Offline.has(trackId));
    assertTrue(downloadRow(m).isActivated());
    assertNotNull(FolderSync.local(m, trackId));
    FolderSync.stop(m, folderKey);
    assertFalse(downloadRow(m).isActivated());
  }

  @Test
  public void existingFolderUsesVerifiedManualCopies() throws Exception {
    Main m = syncSetup();
    Mirror base = new Mirror(m);
    java.util.Map<String, JSONObject> tracks = new java.util.LinkedHashMap<>();
    java.util.Map<String, File> originals = new java.util.LinkedHashMap<>();
    Offline.dir(m).mkdirs();
    prefs.edit().remove("offlineOwnersBound").apply();
    for (int i = 0; i < 44; i++) {
      String id = "drive:s" + i;
      File file = new File(Offline.dir(m), java.util.UUID.randomUUID().toString());
      java.nio.file.Files.write(file.toPath(), new byte[3]);
      originals.put(id, file);
      prefs.edit().putString(Offline.PREFIX + id, file.getName()).apply();
      tracks.put(
          id,
          new JSONObject(base.song.toString())
              .put("id", "s" + i)
              .put("md5Checksum", "693e9af84d3dfcc71e640e005bdc5e2e"));
    }
    Offline.migrateOwners();
    m.section(4, folderKey);
    m.sources.action.performClick();
    clickItem(4);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    Mirror r =
        new Mirror(m) {
          @Override
          java.util.Map<String, JSONObject> scan() {
            return tracks;
          }

          @Override
          InputStream media(String id) {
            reads++;
            return new ByteArrayInputStream(
                new byte[shortRead ? 2 : tracks.get(id).optInt("size")]);
          }

          @Override
          JSONObject get(String url) {
            return tracks.get("drive:" + url.substring(Drive.API.length() + 1, url.indexOf('?')));
          }
        };
    r.execute();
    assertEquals(0, r.reads);
    assertEquals(44, r.reused);
    assertEquals(0, r.root.list().length);
    assertTrue(prefs.getString("state/" + folderKey, "").contains("44/44"));
    m.downloads.collect();
    assertEquals(44, m.downloads.folders.get(folderKey).size());
    tracks.put("drive:new", new JSONObject(base.song.toString()).put("id", "new"));
    r.execute();
    assertEquals(1, r.reads);
    assertEquals(1, r.downloaded);
    assertEquals(1, r.root.list().length);
    r.execute();
    assertEquals(1, r.reads);
    java.nio.file.Files.write(originals.get("drive:s0").toPath(), new byte[] {1, 2, 3});
    prefs.edit().putString(Offline.OWNER + "drive:s1", "other").apply();
    tracks
        .get("drive:s2")
        .put("version", 2)
        .put("size", 4)
        .put("md5Checksum", "f1d3ff8443297732862df21dc4e57262");
    r.shortRead = true;
    assertThrows(IOException.class, r::execute);
    assertTrue(FolderSync.local(m, "drive:new").exists());
    assertTrue(originals.get("drive:s0").exists());
    r.shortRead = false;

    r.execute();
    assertEquals(3, r.downloaded);
    assertEquals(4, FolderSync.local(m, "drive:s2").length());
    assertEquals(3, originals.get("drive:s2").length());
    assertArrayEquals(
        new byte[] {1, 2, 3}, java.nio.file.Files.readAllBytes(originals.get("drive:s0").toPath()));
    FolderSync.stop(m, folderKey);
    for (File f : originals.values()) assertTrue(f.exists());
  }

  final String folderKey = "drive:demoFolder", trackId = "drive:demoAudio";

  Main syncSetup() {
    Main m = launch();
    prefs.edit().putString("account", "fixture").apply();
    o.titles.put(trackId, "Demo");
    Catalog.attach(folderKey, "Sample", java.util.Collections.singleton(trackId));
    save(true);
    return m;
  }

  @Test
  public void mirrorUi() {
    Main m = syncSetup();
    assertFalse(FolderSync.enabled(folderKey));
    m.section(4, folderKey);
    m.sources.action.performClick();
    clickItem(4);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    assertTrue(FolderSync.enabled(folderKey));
    prefs.edit().putString("state/" + folderKey, "Demo status").apply();
    idle();
    assertTrue(
        ShadowAlertDialog.getLatestAlertDialog()
            .getListView()
            .getItemAtPosition(0)
            .toString()
            .contains("Demo status"));
    android.app.job.JobScheduler js = m.getSystemService(android.app.job.JobScheduler.class);
    int n = FolderSync.job(folderKey);
    assertTrue(js.getPendingJob(n).isPersisted());
    assertTrue(js.getPendingJob(n).isPeriodic());
    assertTrue(
        js.getPendingJob(n + 1)
            .getRequiredNetwork()
            .hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI));
    clickItem(2);
    assertTrue(prefs.getBoolean("mobile/" + folderKey, false));
    clickItem(1);
    assertEquals(n, FolderSync.job(folderKey));
    js.cancel(n);
    FolderSync.restore(m);
    assertNotNull(js.getPendingJob(n));
    clickItem(3);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    assertFalse(FolderSync.enabled(folderKey));
    assertNull(js.getPendingJob(n));
    assertNull(js.getPendingJob(n + 1));
  }

  class Mirror extends FolderSync.Run {
    JSONObject song;
    int reads;
    boolean shortRead, noSpace, partial, empty, lost;

    Mirror(Main m) throws Exception {
      super(m, folderKey, null);
      song =
          new JSONObject()
              .put("id", "demoAudio")
              .put("version", 1)
              .put("modifiedTime", "a")
              .put("size", 3)
              .put("name", "Demo.mp3")
              .put("capabilities", new JSONObject().put("canDownload", true));
    }

    @Override
    void check() throws IOException {
      if (!valid() || lost) throw new InterruptedIOException();
    }

    @Override
    long free() {
      return noSpace ? 0 : Long.MAX_VALUE;
    }

    @Override
    JSONObject get(String url) throws Exception {
      if (url.contains("trashed") && !url.contains("pageSize"))
        return new JSONObject().put("trashed", false).put("mimeType", Drive.FOLDER);
      if (url.contains("pageSize"))
        return new JSONObject()
            .put("incompleteSearch", partial)
            .put("files", empty ? new JSONArray() : new JSONArray().put(song));
      return song;
    }

    @Override
    InputStream media(String id) {
      reads++;
      return new ByteArrayInputStream(new byte[shortRead ? 2 : 3]);
    }
  }

  @Test
  public void mirrorUpdates() throws Exception {
    Main m = syncSetup();
    FolderSync.start(m, folderKey, false);
    Mirror r = new Mirror(m);
    r.execute();
    File first = FolderSync.local(m, trackId);
    assertEquals(3, first.length());
    r.execute();
    assertEquals(1, r.reads);
    r.song.put("version", 2).put("name", "New.mp3");
    r.execute();
    assertFalse(first.exists());
    assertEquals("New", Catalog.title(trackId));
    m.downloads.collect();
    assertTrue(m.downloads.folders.get(folderKey).contains(trackId));
    prefs.edit().putString("account", "other").apply();
    assertNull(FolderSync.local(m, trackId));
    assertFalse(r.valid());
    prefs.edit().putString("account", "fixture").apply();
    prefs.edit().putString(Offline.PREFIX + trackId, "manual").apply();
    r.empty = true;
    r.execute();
    assertNull(FolderSync.local(m, trackId));
    assertTrue(Offline.has(trackId));
  }

  @Test
  public void mirrorFailures() throws Exception {
    Main m = syncSetup();
    FolderSync.start(m, folderKey, false);
    Mirror r = new Mirror(m);
    r.execute();
    File old = FolderSync.local(m, trackId);
    r.song.put("modifiedTime", "b");
    r.shortRead = true;
    assertThrows(IOException.class, r::execute);
    assertFalse(new File(r.root, "incoming.tmp").exists());
    r.shortRead = false;
    r.noSpace = true;
    assertThrows(FolderSync.Space.class, r::execute);
    r.noSpace = false;
    r.partial = true;
    assertThrows(IOException.class, r::execute);
    r.partial = false;
    r.lost = true;
    assertThrows(InterruptedIOException.class, r::execute);
    r.lost = false;
    r.cancelled = true;
    assertThrows(InterruptedIOException.class, r::execute);
    assertEquals(old, FolderSync.local(m, trackId));
    assertTrue(old.exists());
    Mirror stale = new Mirror(m);
    FolderSync.start(m, folderKey, true);
    assertFalse(stale.valid());
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  public void phaseDial() throws Exception {
    Main m = launch();
    o.current = "demo:ring";
    o.titles.put(o.current, "Gece Yolculuğu");
    Catalog.attach("demo:drive", "Akşam", o.titles.keySet());
    save(true);
    org.robolectric.android.controller.ServiceController<Audio> ctl =
        Robolectric.buildService(Audio.class).create();
    Audio a = ctl.get();
    try {
      a.player = simulated(7000);
      a.ready = true;
      m.carButton.performClick();
      idle();
      settle();
      render(m.car.screen, "dial-start");
      CarScreen.Dial dial = (CarScreen.Dial) m.car.cover;
      float x = dial.getWidth() / 2f, y = dial.getHeight() / 2f, r = Math.min(x, y) * .62f;
      assertFalse(dial.onTouchEvent(MotionEvent.obtain(1, 1, 0, x, y, 0)));
      assertTrue(dial.onTouchEvent(MotionEvent.obtain(1, 2, 0, x, y - r, 0)));
      dial.onTouchEvent(MotionEvent.obtain(1, 100, 2, x + r, y, 0));
      assertEquals(22000, dial.preview);
      assertEquals(7000, a.player.getCurrentPosition());
      settle();
      render(m.car.screen, "seek-ring");
      dial.onTouchEvent(MotionEvent.obtain(1, 150, 3, x + r, y, 0));
      assertEquals(7000, a.player.getCurrentPosition());
      dial.onTouchEvent(MotionEvent.obtain(160, 160, 0, x, y - r, 0));
      dial.onTouchEvent(MotionEvent.obtain(160, 260, 2, x + r, y, 0));
      dial.onTouchEvent(MotionEvent.obtain(160, 360, 1, x + r, y, 0));
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(80));
      assertFalse(a.playing);
      assertEquals(22000, a.player.getCurrentPosition());
    } finally {
      ctl.destroy();
    }
  }

  @Test
  public void phasePreloadCancel() throws Exception {
    org.robolectric.android.controller.ServiceController<Audio> ctl =
        Robolectric.buildService(Audio.class).create();
    Audio a = ctl.get();
    try {
      o.current = "demo:a";
      o.titles.put(o.current, "First");
      o.titles.put("demo:b", "Second");
      a.player = simulated(17500);
      a.player.start();
      a.ready = a.playing = true;
      prefs.edit().putBoolean("crossfade", true).apply();
      a.mix.run();
      assertNotNull(a.mix.next);
      assertEquals("demo:b", a.mix.key);
      assertFalse(a.mix.started);
      a.session.getController().getTransportControls().pause();
      a.pause();
      assertNull(a.mix.next);
      assertFalse(a.playing);
      worker.submit(() -> {}).get();
      idle();
      assertNull(a.mix.next);
      assertFalse(a.playing);
    } finally {
      ctl.destroy();
    }
  }

  @Test
  public void phaseOrderUi() throws Exception {
    Main m = launch();
    assertTrue(
        ((ViewGroup) m.folderTab.getParent()).indexOfChild(m.folderTab)
            < ((ViewGroup) m.shelves.getParent()).indexOfChild(m.shelves));
    for (String s : new String[] {"a", "b", "c"}) o.titles.put("demo:" + s, s + ".wav");
    o.current = "demo:a";
    o.history.add("prior");
    Catalog.attach("local", "Music", java.util.Arrays.asList("demo:a", "demo:b"));
    save(true);
    for (int n : new int[] {1, 1, 2})
      ((ViewGroup) m.adapter.getView(n, null, m.list)).getChildAt(2).performClick();
    assertEquals(2, o.queue.size());
    m.queue.performClick();
    ((ViewGroup) m.adapter.getView(1, null, m.list)).getChildAt(4).performClick();
    clickItem(0);
    assertEquals("demo:c", o.queue.get(0));
    assertEquals("demo:a", o.current);
    assertEquals("prior", o.history.get(0));
    assertEquals("demo:c", new JSONArray(prefs.getString("queue", "[]")).getString(0));
    m.folderTab.performClick();
    m.sources.getView(0, null, m.list).performClick();
    m.sources.add.performClick();
    clickItem(1);
    clickItem(0);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-3).performClick();
    idle();
    assertNull(Catalog.parents.get("demo:c"));
    assertEquals(3, m.visible.size());
    ((ViewGroup) m.adapter.getView(2, null, m.list)).getChildAt(4).performClick();
    clickItem(2);
    Catalog.load();
    assertEquals(java.util.Arrays.asList("demo:c", "demo:a", "demo:b"), Catalog.members("local"));
    ((ViewGroup) m.adapter.getView(0, null, m.list)).getChildAt(0).performClick();
    assertEquals("demo:c", Shadows.shadowOf(m).getNextStartedService().getStringExtra("id"));
    assertEquals(java.util.Arrays.asList("demo:a", "demo:b"), o.queue);
  }

  @Test
  public void musicCacheSettings() {
    Main m = launch();
    m.gear.performClick();
    View v = content(ShadowDialog.getLatestDialog());
    assertTrue(find(v, "Önbellek sınırı").getText().toString().contains("300 MB"));
    find(v, "Önbellek sınırı").performClick();
    clickItem(4);
    assertEquals(500, DriveCache.limitMb());
    idle();
    assertTrue(find(v, "Önbellek sınırı").getText().toString().contains("500 MB"));
    find(v, "Önbelleği temizle").performClick();
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    assertEquals(500, DriveCache.limitMb());
    assertEquals(0L, DriveCache.bytes(m));
    find(v, "Önbellek sınırı").performClick();
    clickItem(0);
    assertEquals(0, DriveCache.limitMb());
    prefs.edit().remove(DriveCache.LIMIT).commit();
  }

  @Test
  public void phaseSettings() {
    Main m = launch();
    m.settings();
    View v = content(ShadowDialog.getLatestDialog());
    assertNotNull(find(v, "Seçili Bluetooth"));
    find(v, "Yumuşak geçiş").performClick();
    assertTrue(prefs.getBoolean("crossfade", false));
    assertEquals(5000, Mix.duration());
    find(v, "Geçiş süresi").performClick();
    AlertDialog fadeSheet = ShadowAlertDialog.getLatestAlertDialog();
    SeekBar slider = findSlider(content(fadeSheet));
    assertEquals(1, slider.getMin());
    assertEquals(10, slider.getMax());
    slider.setProgress(3);
    assertEquals(5000, Mix.duration());
    fadeSheet.getButton(-1).performClick();
    idle();
    assertEquals(3000, Mix.duration());
    find(v, "İndirme konumunu değiştir").performClick();
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    Intent tree = Shadows.shadowOf(m).getNextStartedActivity();
    assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE, tree.getAction());
    assertTrue(tree.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY, false));
    prefs.edit().putString(Offline.PREFIX + "demo:x", "content://example/test").apply();
    m.onActivityResult(Storage.PICK, Activity.RESULT_CANCELED, null);
    assertEquals("", Storage.location());
    assertEquals("content://example/test", Storage.copyUri("demo:x").toString());
  }

  @Test
  public void phaseGestures() {
    assertEquals(
        2, Math.toDegrees(CarScreen.delta(Math.toRadians(179), Math.toRadians(-179))), .001);
    assertEquals(
        -2, Math.toDegrees(CarScreen.delta(Math.toRadians(-179), Math.toRadians(179))), .001);
    assertEquals(0, CarScreen.target(2000, -2, 200000));
    assertEquals(99999, CarScreen.target(95000, 2, 100000));
    assertEquals(63000, CarScreen.target(3000, Math.PI * 2, 200000));
    assertFalse(Playing.dismissGesture(100, 90, 200, 70));
    assertFalse(Playing.dismissGesture(10, 200, 900, 70));
    Main m = launch();
    o.current = "demo:a";
    o.titles.put(o.current, "Tone.wav");
    save(true);
    m.title.performClick();
    idle();
    Dialog d = m.playing.dialog;
    View art = m.playing.art;
    int[] xy = new int[2];
    art.getLocationInWindow(xy);
    float x = xy[0] + art.getWidth() / 2, y = xy[1] + art.getHeight() / 3;
    d.dispatchTouchEvent(MotionEvent.obtain(1, 1, 0, x, y, 0));
    d.dispatchTouchEvent(MotionEvent.obtain(1, 100, 2, x, y + m.dp(65), 0));
    assertTrue(m.playing.page.getTranslationY() > m.dp(40));
    d.dispatchTouchEvent(MotionEvent.obtain(1, 151, 1, x, y + m.dp(100), 0));
    idle();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(500));
    assertFalse(d.isShowing());
    assertEquals("demo:a", o.current);
    assertNull(Shadows.shadowOf(m).getNextStartedService());
  }

  android.media.MediaPlayer simulated(int position) throws Exception {
    android.media.MediaPlayer p = new android.media.MediaPlayer();
    ShadowMediaPlayer.setMediaInfoProvider(s -> new ShadowMediaPlayer.MediaInfo(30000, 0));
    p.setDataSource("test-track.wav");
    p.prepare();
    Shadows.shadowOf(p).setCurrentPosition(position);
    return p;
  }

  @Test
  public void phaseMix() throws Exception {
    org.robolectric.android.controller.ServiceController<Audio> ctl =
        Robolectric.buildService(Audio.class).create();
    Audio a = ctl.get();
    try {
      o.current = "demo:a";
      o.titles.put(o.current, "A");
      o.titles.put("demo:b", "B");
      o.titles.put("demo:c", "C");
      o.queue.add("demo:b");
      a.player = simulated(27500);
      a.player.start();
      a.ready = a.playing = true;
      assertFalse(a.mix.enabled());
      prefs.edit().putBoolean("crossfade", true).apply();
      a.mix.next = simulated(0);
      a.mix.prepared = true;
      a.mix.key = "demo:b";
      a.mix.span = 5000;
      a.mix.run();
      assertTrue(a.mix.started);
      assertTrue(a.mix.next.isPlaying());
      assertEquals(.5f, Shadows.shadowOf(a.player).getLeftVolume(), .01f);
      assertEquals(.5f, Shadows.shadowOf(a.mix.next).getRightVolume(), .01f);
      o.queue.add(0, "demo:c");
      a.mix.sync();
      assertNull(a.mix.next);
      assertEquals(1f, Shadows.shadowOf(a.player).getLeftVolume(), .001f);
      a.mix.next = simulated(0);
      a.mix.prepared = true;
      a.mix.key = "demo:c";
      a.mix.run();
      assertTrue(a.mix.promote());
      assertEquals("demo:c", o.current);
      assertEquals("demo:b", o.peek());
      assertEquals(1, o.history.size());
      assertNull(a.mix.next);
      assertTrue(a.playing);
      a.mix.next = simulated(0);
      a.mix.key = "demo:b";
      a.mix.prepared = true;
      a.seek(3000);
      assertNull(a.mix.next);
      a.mix.next = simulated(0);
      a.pause();
      assertFalse(a.playing);
      assertNull(a.mix.next);
      o.repeat = 2;
      assertFalse(a.mix.enabled());
    } finally {
      ctl.destroy();
    }
  }

  @Test
  public void phaseSafCopy() throws Exception {
    Main m = launch();
    Destination dest = new Destination();
    android.content.pm.ProviderInfo info = new android.content.pm.ProviderInfo();
    info.authority = "test.export";
    dest.attachInfo(m, info);
    dest.root = m.getCacheDir();
    ShadowContentResolver.registerProviderInternal("test.export", dest);
    Uri tree = DocumentsContract.buildTreeDocumentUri("test.export", "root");
    Uri parent = Storage.root(tree);
    assertTrue(Songs.same(parent, tree));
    assertFalse(Songs.same(parent, DocumentsContract.buildTreeDocumentUri("test.export", "other")));
    String f = Storage.unique("../Tone.wav");
    assertFalse(f.contains("/"));
    assertTrue(f.endsWith(".wav"));
    byte[] data = new byte[] {0, 1, 2, 3};
    Uri created =
        Storage.write(
            m.getContentResolver(),
            parent,
            f,
            new ByteArrayInputStream(data),
            4,
            () -> false,
            false);
    assertNotNull(created);
    assertArrayEquals(data, java.nio.file.Files.readAllBytes(dest.files.get(f).toPath()));
    assertThrows(
        IOException.class,
        () ->
            Storage.write(
                m.getContentResolver(),
                parent,
                "cancel.wav",
                new ByteArrayInputStream(data),
                4,
                () -> true,
                true));
    assertEquals(1, dest.files.size());
  }

  @Test
  public void manualCarControls() {
    Main m = launch();
    m.carButton.performClick();
    assertTrue(m.car.shown);
    assertFalse(m.car.play.isEnabled());
    m.car.exit.performClick();
    assertFalse(m.car.shown);
    o.titles.put("content://example/test", "Demo");
    m.refreshList();
    m.settings();
    find(content(ShadowDialog.getLatestDialog()), "Araba modunu aç").performClick();
    idle();
    assertTrue(m.car.shown);
    assertEquals(View.GONE, m.root.getVisibility());
    m.car.play.performClick();
    assertEquals("open", Shadows.shadowOf(m).getNextStartedService().getAction());
    m.car.shuffle.performClick();
    assertTrue(o.shuffle);
    m.car.repeat.performClick();
    assertEquals(1, o.repeat);
    m.car.exit.performClick();
    assertEquals(View.VISIBLE, m.root.getVisibility());
  }

  @Test
  public void permissionRefused() {
    Main m = launch();
    Shadows.shadowOf(m.getApplication())
        .denyPermissions(android.Manifest.permission.BLUETOOTH_CONNECT);
    m.settings();
    find(content(ShadowDialog.getLatestDialog()), "Bluetooth cihazı seç").performClick();
    idle();
    assertFalse(CarLink.allowed(m));
    m.onRequestPermissionsResult(
        CarLink.REQUEST,
        new String[] {android.Manifest.permission.BLUETOOTH_CONNECT},
        new int[] {-1});
    assertNotNull(find(content(ShadowAlertDialog.getLatestAlertDialog()), "Yakındaki cihazlar"));
    assertFalse(m.car.shown);
    assertEquals("", CarLink.selected());
  }

  @Test
  public void selectedAudioDevice() {
    Main m = launch();
    Shadows.shadowOf(m.getApplication())
        .grantPermissions(android.Manifest.permission.BLUETOOTH_CONNECT);
    BluetoothAdapter a = CarLink.adapter(m);
    ShadowBluetoothAdapter shadow = Shadows.shadowOf(a);
    shadow.setEnabled(true);
    BluetoothDevice car = a.getRemoteDevice("00:11:22:33:44:55"),
        other = a.getRemoteDevice("00:11:22:33:44:66");
    Shadows.shadowOf(car).setBondState(BluetoothDevice.BOND_BONDED);
    Shadows.shadowOf(other).setBondState(BluetoothDevice.BOND_BONDED);
    shadow.setBondedDevices(java.util.Collections.singleton(car));
    java.util.List<BluetoothDevice> connected = new java.util.ArrayList<>();
    connected.add(other);
    shadow.setProfileProxy(
        BluetoothProfile.A2DP,
        new BluetoothProfile() {
          public java.util.List<BluetoothDevice> getConnectedDevices() {
            return connected;
          }

          public int getConnectionState(BluetoothDevice d) {
            return connected.contains(d) ? 2 : 0;
          }

          public java.util.List<BluetoothDevice> getDevicesMatchingConnectionStates(int[] states) {
            return connected;
          }
        });
    try {
      m.settings();
      find(content(ShadowDialog.getLatestDialog()), "Bluetooth cihazı seç").performClick();
      idle();
      AlertDialog picker = ShadowAlertDialog.getLatestAlertDialog();
      picker.getListView().performItemClick(null, 0, 0);
      idle();
      assertEquals(car.getAddress(), CarLink.selected());
      assertFalse(m.car.shown);
      Intent event = new Intent(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
      CarLink.observer.receiver.onReceive(m, event);
      assertFalse(m.car.shown);
      connected.add(car);
      CarLink.observer.receiver.onReceive(m, event);
      assertTrue(m.car.shown);
      assertTrue(awake(m.getWindow()));
      m.car.exit.performClick();
      CarLink.observer.receiver.onReceive(m, event);
      assertFalse(m.car.shown);
      assertFalse(awake(m.getWindow()));
      connected.remove(car);
      CarLink.observer.receiver.onReceive(m, event);
      connected.add(car);
      CarLink.observer.receiver.onReceive(m, event);
      assertTrue(m.car.shown);
      assertTrue(awake(m.getWindow()));
      connected.remove(car);
      CarLink.observer.receiver.onReceive(m, event);
      assertFalse(m.car.shown);
      assertFalse(awake(m.getWindow()));
      m.carButton.performClick();
      connected.add(car);
      CarLink.observer.receiver.onReceive(m, event);
      connected.clear();
      CarLink.observer.receiver.onReceive(m, event);
      assertTrue(m.car.shown);
      assertTrue(awake(m.getWindow()));
      assertNull(Shadows.shadowOf(m).getNextStartedService());
      m.car.exit.performClick();
      connected.add(car);
      CarLink.observer.receiver.onReceive(m, event);
      assertTrue(m.car.shown);
      CarLink.visible = null;
      CarLink.sync(m);
      assertNull(CarLink.observer);
      assertFalse(CarLink.mode.active());
      CarLink.visible = m;
    } finally {
      CarLink.select(m, "");
    }
  }

  void wall(int id) {
    View v = content(ShadowAlertDialog.getLatestAlertDialog()).findViewWithTag("wall" + id);
    assertNotNull(v);
    v.performClick();
    idle();
  }

  void clickItem(int n) {
    AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
    d.getListView().performItemClick(null, n, n);
    idle();
  }

  void plus(Main m, int index) {
    ((ViewGroup) m.adapter.getView(index, null, m.list)).getChildAt(3).performClick();
    idle();
  }

  @Test
  public void playlistEntryAndExport() throws Exception {
    Main m = launch();
    o.titles.put("demo:1", "İlk.MP3");
    o.titles.put("demo:2", "Tone.FLAC");
    save(true);
    plus(m, 0);
    clickItem(0);
    AlertDialog editor = ShadowAlertDialog.getLatestAlertDialog();
    EditText input = findInput(content(editor));
    input.setText("Yol");
    editor.getButton(-1).performClick();
    idle();
    plus(m, 1);
    clickItem(4);
    plus(m, 1);
    clickItem(4);
    Catalog.load();
    assertEquals(java.util.Arrays.asList("demo:1", "demo:2"), Catalog.lists.get("Yol"));
    assertEquals("İlk", Catalog.title("demo:1"));
    assertEquals("İlk.MP3", o.titles.get("demo:1"));
    String text = Catalog.m3u(Catalog.lists.get("Yol"));
    assertTrue(text.contains("./İlk.MP3"));
    assertFalse(text.contains("demo:"));
    m.shelves.performClick();
    assertEquals(5, m.tab);
    m.sources.getView(1, null, m.list).performClick();
    assertEquals(6, m.tab);
    m.sources.action.performClick();
    clickItem(1);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    Intent export = Shadows.shadowOf(m).getNextStartedActivity();
    assertEquals(Intent.ACTION_CREATE_DOCUMENT, export.getAction());
    assertEquals("Yol.m3u8", export.getStringExtra(Intent.EXTRA_TITLE));
  }

  static class Destination extends ContentProvider {
    final java.util.Map<String, File> files = new java.util.LinkedHashMap<>();
    File root;

    public boolean onCreate() {
      return true;
    }

    public Bundle call(String method, String arg, Bundle extras) {
      assertEquals("android:createDocument", method);
      String name = extras.getString("_display_name");
      File f = new File(root, name);
      assertFalse(f.exists());
      if (DocumentsContract.Document.MIME_TYPE_DIR.equals(extras.getString("mime_type"))) {
        assertTrue(f.mkdir());
        root = f;
      } else files.put(name, f);
      Bundle b = new Bundle();
      b.putParcelable("uri", DocumentsContract.buildDocumentUri("test.export", name));
      return b;
    }

    public MatrixCursor query(Uri u, String[] cols, String s, String[] args, String order) {
      MatrixCursor c = new MatrixCursor(cols);
      c.addRow(new Object[] {u.getLastPathSegment(), 0L});
      return c;
    }

    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
      return ParcelFileDescriptor.open(
          files.get(uri.getLastPathSegment()),
          ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_WRITE_ONLY);
    }

    public String getType(Uri u) {
      return null;
    }

    public Uri insert(Uri u, ContentValues v) {
      throw new AssertionError();
    }

    public int update(Uri u, ContentValues v, String s, String[] a) {
      throw new AssertionError();
    }

    public int delete(Uri u, String s, String[] a) {
      throw new AssertionError();
    }
  }

  @Test
  public void portableEntry() throws Exception {
    Main m = launch();
    Destination dest = new Destination();
    android.content.pm.ProviderInfo info = new android.content.pm.ProviderInfo();
    info.authority = "test.export";
    dest.attachInfo(m, info);
    dest.root = m.getCacheDir();
    ShadowContentResolver.registerProviderInternal("test.export", dest);
    java.util.ArrayList<String> ids = new java.util.ArrayList<>();
    for (int i = 0; i < 2; i++) {
      String id = "drive:test" + i;
      ids.add(id);
      o.titles.put(id, "Tone.wav");
      String uuid = java.util.UUID.randomUUID().toString();
      Offline.dir(m).mkdirs();
      java.nio.file.Files.write(
          new File(Offline.dir(m), uuid).toPath(), new byte[] {1, 2, (byte) i});
      prefs.edit().putString(Offline.PREFIX + id, uuid).apply();
    }
    Catalog.lists.put("Road", ids);
    m.shelves.performClick();
    assertEquals(5, m.tab);
    m.sources.getView(1, null, m.list).performClick();
    assertEquals(6, m.tab);
    m.sources.action.performClick();
    clickItem(5);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    assertEquals(
        Intent.ACTION_OPEN_DOCUMENT_TREE, Shadows.shadowOf(m).getNextStartedActivity().getAction());
    m.onActivityResult(
        Portable.TREE,
        Activity.RESULT_OK,
        new Intent().setData(DocumentsContract.buildTreeDocumentUri("test.export", "root")));
    Offline.jobs.submit(() -> {}).get();
    idle();
    assertEquals(3, dest.files.size());
    assertEquals(
        "#EXTM3U\n./001 - Tone.wav\n./002 - Tone.wav\n",
        new String(
            java.nio.file.Files.readAllBytes(dest.files.get("Playlist.m3u8").toPath()), "UTF-8"));
    assertArrayEquals(
        new byte[] {1, 2, 1},
        java.nio.file.Files.readAllBytes(dest.files.get("002 - Tone.wav").toPath()));
    assertTrue(Offline.has(ids.get(0)));
    Portable p = new Portable(m, "Road", ids);
    assertFalse(Portable.filename(1, "../x\n.mp3").contains("/"));
    assertNotEquals(p.folder, dest.root.getName());
    assertThrows(
        IOException.class,
        () -> p.copy(new ByteArrayInputStream(new byte[] {1}), new ByteArrayOutputStream(), 2));
    p.cancelled = true;
    assertThrows(InterruptedIOException.class, () -> p.export(null));
  }

  EditText findInput(View v) {
    if (v instanceof EditText) return (EditText) v;
    if (v instanceof ViewGroup)
      for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
        EditText found = findInput(((ViewGroup) v).getChildAt(i));
        if (found != null) return found;
      }
    return null;
  }

  @Test
  public void offlineCopyAndDelete() throws Exception {
    Main m = launch();
    File original = new File(m.getCacheDir(), "tone.wav");
    java.nio.ByteBuffer wav =
        java.nio.ByteBuffer.allocate(1644).order(java.nio.ByteOrder.LITTLE_ENDIAN);
    wav.put("RIFF".getBytes())
        .putInt(1636)
        .put("WAVEfmt ".getBytes())
        .putInt(16)
        .putShort((short) 1)
        .putShort((short) 1)
        .putInt(8000)
        .putInt(16000)
        .putShort((short) 2)
        .putShort((short) 16)
        .put("data".getBytes())
        .putInt(1600);
    for (int i = 0; i < 800; i++)
      wav.putShort((short) (1000 * Math.sin(i * 2 * Math.PI * 440 / 8000)));
    java.nio.file.Files.write(original.toPath(), wav.array());
    String id = android.net.Uri.fromFile(original).toString();
    o.titles.put(id, original.getName());
    save(true);
    plus(m, 0);
    clickItem(2);
    Offline.jobs.submit(() -> {}).get();
    idle();
    File local = Offline.file(m, id);
    assertNotNull(local);
    assertArrayEquals(wav.array(), java.nio.file.Files.readAllBytes(local.toPath()));
    Offline.start(m, java.util.Collections.singletonList(id));
    Offline.jobs.submit(() -> {}).get();
    idle();
    assertEquals(local, Offline.file(m, id));
    m.shelf.download(id);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    Offline.jobs.submit(() -> {}).get();
    assertFalse(local.exists());
    assertTrue(original.exists());
    assertThrows(
        InterruptedIOException.class,
        () ->
            Offline.copy(
                new ByteArrayInputStream(wav.array()),
                local,
                1644,
                (n, total) -> {
                  throw new InterruptedIOException();
                }));
    assertThrows(
        IOException.class,
        () ->
            Offline.copy(
                new ByteArrayInputStream(wav.array()), local, Long.MAX_VALUE, (n, total) -> {}));
  }

  @Test
  public void folderNavigationAndRenameGuards() throws Exception {
    Main m = launch();
    o.current = "demo:1";
    o.titles.put(o.current, "Kuzey.opus");
    Catalog.attach("drive:folder", "Road", o.titles.keySet());
    save(true);
    m.title.performClick();
    idle();
    assertEquals("Kuzey", m.playing.title.getText().toString());
    assertTrue(m.playing.folder.getText().toString().contains("Road"));
    m.playing.folder.performClick();
    idle();
    assertEquals(4, m.tab);
    assertEquals(1, m.visible.size());
    assertFalse(Catalog.valid("../escape"));
    assertFalse(Catalog.valid("bad\nline"));
    assertTrue(Catalog.valid("Şehir"));
    JSONObject info =
        new JSONObject()
            .put("mimeType", Drive.FOLDER)
            .put("capabilities", new JSONObject().put("canRename", true));
    assertFalse(FolderGrant.allowed(info, "drive:test", FolderEdit.CONSENT));
    assertTrue(FolderGrant.allowed(info.put("id", "test"), "drive:test", FolderEdit.CONSENT));
    assertTrue(Drive.status(8).contains("INTERNAL_ERROR"));
    assertEquals("Demo.mix", Catalog.display("Demo.mix.m4a"));
    assertEquals("Demo.mix", Catalog.display("Demo.mix"));
  }

  @Test
  public void carInsets() {
    Main m = launch();
    m.carButton.performClick();
    idle();
    WindowInsets i =
        new WindowInsets.Builder()
            .setInsetsIgnoringVisibility(WindowInsets.Type.statusBars(), Insets.of(0, 112, 0, 0))
            .setInsetsIgnoringVisibility(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, 52))
            .build();
    m.car.screen.dispatchApplyWindowInsets(i);
    assertTrue(m.car.screen.getPaddingTop() >= 112);
    assertTrue(m.car.screen.getPaddingBottom() >= 52);
  }

  @org.junit.After
  public void discardTestData() {
    CarLink.mode.exit();
    CarLink.mode.link(false);
    CarLink.visible = null;
    Catalog.layout.clear();
    Catalog.parents.clear();
    Catalog.folders.clear();
    Catalog.lists.clear();
    o.titles.clear();
    o.stars.clear();
    o.history.clear();
    o.queue.clear();
    o.bag.clear();
    o.current = "";
    o.repeat = 0;
    o.shuffle = false;
    english = false;
    mint = false;
    refresh = null;
  }

  Main launch() {
    return Robolectric.buildActivity(Main.class).setup().get();
  }

  void idle() {
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
  }

  ViewGroup content(Dialog d) {
    return (ViewGroup) d.findViewById(android.R.id.content);
  }

  TextView find(View v, String prefix) {
    if (v instanceof TextView && ((TextView) v).getText().toString().startsWith(prefix))
      return (TextView) v;
    if (v instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) v;
      for (int i = 0; i < group.getChildCount(); i++) {
        TextView found = find(group.getChildAt(i), prefix);
        if (found != null) return found;
      }
    }
    return null;
  }

  @Test
  public void liveAppearance() {
    Main m = launch();
    m.search.setText("test");
    m.settings();
    Dialog d = ShadowDialog.getLatestDialog();
    find(content(d), "Sık liste").performClick();
    find(content(d), "Büyük parça").performClick();
    assertTrue(m.compact && m.large);
    find(content(d), "Dil").performClick();
    idle();
    assertTrue(d.isShowing());
    assertSame(d, ShadowDialog.getLatestDialog());
    assertNotNull(find(content(d), "Appearance"));
    assertEquals("test", m.search.getText().toString());
    assertEquals("Search tracks", m.search.getHint().toString());
    find(content(d), "Language").performClick();
    idle();
    assertNotNull(find(content(d), "Görünüm"));
    assertTrue(d.isShowing());
  }

  @Test
  public void customColors() {
    Main m = launch();
    m.settings();
    Dialog d = ShadowDialog.getLatestDialog();
    find(content(d), "Tema").performClick();
    clickItem(4);
    AlertDialog editor = ShadowAlertDialog.getLatestAlertDialog();
    EditText field = (EditText) find(content(editor), "#C5A8FF");
    field.setText("#000000");
    assertFalse(editor.getButton(-1).isEnabled());
    field.setText("#ZZZ");
    assertFalse(editor.getButton(-1).isEnabled());
    editor.getButton(-3).performClick();
    assertEquals("#C5A8FF", field.getText().toString());
    field.setText("#83FFD0");
    editor.getButton(-1).performClick();
    idle();
    assertTrue(d.isShowing());
    assertEquals(0xff83ffd0, m.accent);
    assertEquals(m.accent, launch().accent);
  }

  @Test
  public void authorizationInterruptedByRecreation() {
    org.robolectric.android.controller.ActivityController<Main> controller =
        Robolectric.buildActivity(Main.class).setup();
    Main m = controller.get();
    m.settings();
    find(content(ShadowDialog.getLatestDialog()), "Google Drive bağla").performClick();
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    Intent picker = Shadows.shadowOf(m).getNextStartedActivity();
    assertArrayEquals(
        new String[] {"com.google"}, picker.getStringArrayExtra("allowableAccountTypes"));
    String synthetic = "sample@example.invalid";
    com.google.android.gms.auth.api.identity.AuthorizationRequest req = Drive.request(synthetic);
    assertEquals(synthetic, req.getAccount().name);
    assertTrue(req.getOptOutIncludingGrantedScopes());
    assertEquals(1, req.getRequestedScopes().size());
    assertEquals(Drive.SCOPE, req.getRequestedScopes().get(0).getScopeUri());
    m.onActivityResult(
        Drive.CHOOSE,
        Activity.RESULT_OK,
        new Intent()
            .putExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME, synthetic)
            .putExtra(android.accounts.AccountManager.KEY_ACCOUNT_TYPE, "com.google"));
    assertEquals(synthetic, m.drive.pending);
    assertNotNull(find(content(ShadowAlertDialog.getLatestAlertDialog()), "Google izni kontrol"));
    controller.recreate();
    Main recreated = controller.get();
    assertTrue(m.isDestroyed());
    assertEquals("", Drive.user());
    AlertDialog feedback = ShadowAlertDialog.getLatestAlertDialog();
    assertSame(
        "Replacement activity must own the retry prompt",
        recreated,
        feedback.getOwnerActivity() == null
            ? ((android.content.ContextWrapper) feedback.getContext()).getBaseContext()
            : feedback.getOwnerActivity());
    assertTrue(feedback.isShowing());
    assertNotNull(find(content(feedback), "Google izin kontrolü kesildi"));
    assertNull(recreated.drive.pending);
  }

  @Test
  public void consentReturnAfterRecreation() throws Exception {
    org.robolectric.android.controller.ActivityController<Main> controller =
        Robolectric.buildActivity(Main.class).setup();
    Main m = controller.get();
    m.drive.pending = "sample@example.invalid";
    controller.recreate();
    Main current = controller.get();
    assertEquals("sample@example.invalid", current.drive.pending);
    Intent denied = new Intent();
    com.google.android.gms.common.internal.safeparcel.SafeParcelableSerializer
        .serializeToIntentExtra(
            new com.google.android.gms.common.api.Status(8, "private diagnostic"),
            denied,
            "status");
    current.onActivityResult(Drive.CONSENT, Activity.RESULT_CANCELED, denied);
    String message =
        find(content(ShadowAlertDialog.getLatestAlertDialog()), "Google 8").getText().toString();
    assertTrue(message.contains("CONSENT"));
    assertFalse(message.contains("private diagnostic"));
    assertFalse(message.contains("@"));
    assertEquals("", Drive.user());
    assertNull(current.drive.pending);
  }

  @Test
  public void consentCancellation() {
    Main m = launch();
    m.settings();
    find(content(ShadowDialog.getLatestDialog()), "Google Drive bağla").performClick();
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    m.onActivityResult(Drive.CHOOSE, Activity.RESULT_CANCELED, null);
    assertNotNull(find(content(ShadowAlertDialog.getLatestAlertDialog()), "Hesap seçimi iptal"));
    m.onActivityResult(Drive.CONSENT, Activity.RESULT_CANCELED, null);
    assertNotNull(find(content(ShadowAlertDialog.getLatestAlertDialog()), "İzin ekranı"));
    m.onActivityResult(Drive.CONSENT, Activity.RESULT_OK, null);
    assertNotNull(find(content(ShadowAlertDialog.getLatestAlertDialog()), "Google boş"));
    assertEquals("", Drive.user());
    assertTrue(Drive.status(10).contains("yayıncısının"));
    assertTrue(Drive.apiError(403, "SERVICE_DISABLED").contains("etkinleştir"));
    assertTrue(Drive.apiError(403, "insufficientPermissions").contains("okuma izni"));
    english = true;
    assertTrue(Drive.status(10).contains("publisher"));
    assertFalse(Drive.apiError(403, "secret-test").contains("secret-test"));
  }

  @Test
  public void miniPlayerControls() {
    Main m = launch();
    o.current = "demo:a";
    o.titles.put(o.current, "Rota.flac");
    o.titles.put("demo:b", "B.wav");
    Catalog.attach("demo:folder", "Sahil", o.titles.keySet());
    save(true);
    assertEquals("Rota", m.title.getText().toString());
    assertEquals("Sahil", m.subtitle.getText().toString());
    for (View v : new View[] {m.previous, m.play, m.next}) v.performClick();
    for (String action : new String[] {"prev", "toggle", "next"})
      assertEquals(action, Shadows.shadowOf(m).getNextStartedService().getAction());
    assertNull(m.playing.dialog);
    m.miniCover.performClick();
    idle();
    assertTrue(m.playing.dialog.isShowing());
    m.playing.shuffle.performClick();
    assertTrue(o.shuffle && m.shuffle.isSelected() && m.playing.shuffle.isSelected());
    o.queue.add("demo:b");
    for (int n : new int[] {1, 2, 0}) {
      m.playing.repeat.performClick();
      assertEquals(n, o.repeat);
      assertEquals(n, prefs.getInt("repeat", -1));
      assertEquals(n != 0, m.playing.repeat.isSelected());
      assertEquals(m.repeat.getContentDescription(), m.playing.repeat.getContentDescription());
      if (n == 2) assertEquals("demo:a", o.step(1, true));
    }
    assertEquals("demo:b", o.step(1, true));
    m.playing.close();
    m.carButton.performClick();
    m.car.repeat.performClick();
    m.car.exit.performClick();
    m.title.performClick();
    assertTrue(m.playing.repeat.isSelected());
  }

  ListView pickerRows(View v) {
    if (v instanceof ListView) return (ListView) v;
    if (v instanceof ViewGroup)
      for (int n = 0; n < ((ViewGroup) v).getChildCount(); n++) {
        ListView list = pickerRows(((ViewGroup) v).getChildAt(n));
        if (list != null) return list;
      }
    return null;
  }

  ViewGroup pickerRow(int n) {
    ListView list = pickerRows(content(ShadowAlertDialog.getLatestAlertDialog()));
    return (ViewGroup) list.getAdapter().getView(n, null, list);
  }

  void waitFolders() throws Exception {
    worker.submit(() -> {}).get();
    idle();
  }

  @Test
  public void multiFolderPicker() throws Exception {
    Main m = launch();
    o.titles.put("demo:old", "Old");
    o.stars.add("demo:old");
    Catalog.attach("demo:local", "Local", o.titles.keySet());
    save(true);
    Drive.Page root = new Drive.Page(), a = new Drive.Page(), b = new Drive.Page();
    root.parse(new JSONArray("[{id:'a',name:'Road',mimeType:'" + Drive.FOLDER + "'}]"));
    a.parse(
        new JSONArray(
            "[{id:'b',name:'Road',mimeType:'"
                + Drive.FOLDER
                + "'},{id:'x',name:'One.mp3',mimeType:'audio/mpeg',capabilities:{canDownload:true}}]"));
    b.tracks.put("drive:y", "Two.flac");
    m.drive.showPage("root", "Main", null, root);
    clickItem(0);
    pickerRow(1).getChildAt(0).performClick();
    ShadowAlertDialog.getLatestAlertDialog().getButton(-2).performClick();
    idle();
    assertEquals(1, o.titles.size());
    FolderPicker picker =
        new FolderPicker(m.drive, (id, stop) -> id.equals("a") ? a : id.equals("b") ? b : root);
    picker.show("root", "Main", root);
    pickerRow(1).getChildAt(0).performClick();
    pickerRow(1).getChildAt(1).performClick();
    waitFolders();
    assertTrue(((CheckBox) pickerRow(0).getChildAt(0)).isChecked());
    pickerRow(1).getChildAt(0).performClick();
    ShadowAlertDialog.getLatestAlertDialog().getButton(-3).performClick();
    waitFolders();
    assertEquals(2, picker.chosen.size());
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    waitFolders();
    assertEquals(3, o.titles.size());
    assertTrue(o.stars.contains("demo:old"));
    picker.fetch("root", "Main", true);
    waitFolders();
    Catalog.load();
    assertEquals(3, o.titles.size());
    assertEquals(3, Catalog.folders.size());
    assertEquals("drive:b", Catalog.parents.get("drive:y"));
    m.folderTab.performClick();
    idle();
    assertEquals(3, m.list.getCount());
    assertEquals(Integer.valueOf(1), m.sources.counts.get("drive:a"));
    m.sources.getView(1, null, m.list).performClick();
    assertEquals(4, m.tab);
    assertEquals(1, m.visible.size());
    m.sources.back.performClick();
    assertEquals(3, m.tab);
  }

  @Test
  public void failedBatchIsAtomic() throws Exception {
    Main m = launch();
    FolderPicker picker =
        new FolderPicker(
            m.drive,
            (id, stop) -> {
              if (id.equals("err")) throw new IOException();
              Drive.Page page = new Drive.Page();
              page.tracks.put("drive:x", "One.wav");
              return page;
            });
    picker.chosen.put("a", "A");
    picker.chosen.put("err", "B");
    picker.fetch("root", "Main", true);
    waitFolders();
    assertTrue(o.titles.isEmpty());
    assertTrue(Catalog.folders.isEmpty());
    assertNotNull(find(content(ShadowAlertDialog.getLatestAlertDialog()), "Kitaplık değişmedi"));
    picker.chosen.clear();
    picker.chosen.put("empty", "Empty");
    picker.commit(java.util.Collections.singletonMap("empty", new Drive.Page()));
    assertTrue(Catalog.folders.isEmpty());
  }

  @Test
  public void addDriveFolder() throws Exception {
    Main m = launch();
    Drive.Page page = new Drive.Page();
    page.parse(
        new JSONArray(
            "[{id:'ok',name:'Tone',mimeType:'audio/wav',capabilities:{canDownload:true}}]"));
    m.drive.showPage("root", "Demo", null, page);
    ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
    idle();
    assertEquals("Tone", o.titles.get("drive:ok"));
    assertTrue(m.visible.contains("drive:ok"));
  }

  @Test
  public void updates() throws Exception {
    assertTrue(Updates.newer("v0.10.0", "0.2.1"));
    assertFalse(Updates.newer("v0.2.0", "0.2.0"));
    assertFalse(Updates.newer("v1.2.3/evil", "0.2.0"));
    JSONArray data =
        new JSONArray(
            "[{tag_name:'v0.3.0',prerelease:true},{tag_name:'v0.4.0',draft:true},{tag_name:'v0.2.1'}]");
    assertEquals("v0.2.1", Updates.latest(data, "0.2.0", false).getString("tag_name"));
    assertEquals("v0.3.0", Updates.latest(data, "0.2.0", true).getString("tag_name"));
    assertTrue(Updates.newer("v1.1.0", "1.0.0"));
    assertTrue(Updates.newer("v1.2.0", "1.1.0"));
    assertTrue(Updates.newer("v1.2.0", "1.2.0-beta.3"));
    assertFalse(Updates.newer("v1.2.0", "1.2.0"));
    assertEquals("a".repeat(64), Updates.checksum("APK SHA-256 " + "a".repeat(64)));
    assertThrows(IOException.class, () -> Updates.checksum("bad"));
  }

  @Test
  public void drivePage() throws Exception {
    Drive.Page page = new Drive.Page();
    page.parse(
        new JSONArray(
            "[{id:'a',name:'Music',mimeType:'application/vnd.google-apps.folder'},{id:'b',name:'Tone',mimeType:'audio/wav',capabilities:{canDownload:true}},{id:'c',name:'Blocked',mimeType:'audio/wav',capabilities:{canDownload:false}}]"));
    assertEquals(2, page.ids.size());
    assertEquals(1, page.tracks.size());
    assertEquals("Tone", page.tracks.get("drive:b"));
  }

  @Test
  public void driveFromAdd() {
    Main m = Robolectric.buildActivity(Main.class).setup().get();
    m.empty.performClick();
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    dialog.getListView().performItemClick(null, 0, 0);
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    AlertDialog auth = ShadowAlertDialog.getLatestAlertDialog();
    assertNotSame(dialog, auth);
    auth.getButton(-1).performClick();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    Intent intent = Shadows.shadowOf(m).getNextStartedActivity();
    assertNotNull(intent);
    assertArrayEquals(
        new String[] {"com.google"}, intent.getStringArrayExtra("allowableAccountTypes"));
    assertNotEquals(Intent.ACTION_OPEN_DOCUMENT, intent.getAction());
    assertNotEquals(Intent.ACTION_OPEN_DOCUMENT_TREE, intent.getAction());
  }

  @Test
  public void localSelectionRemainsSeparate() {
    Main m = Robolectric.buildActivity(Main.class).setup().get();
    for (int i = 1; i < 3; i++) {
      m.empty.performClick();
      ShadowAlertDialog.getLatestAlertDialog().getListView().performItemClick(null, i, i);
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
      Intent picked = Shadows.shadowOf(m).getNextStartedActivity();
      assertEquals(
          i == 1 ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT_TREE,
          picked.getAction());
    }
  }

  @Test
  public void updatePathRestricted() throws Exception {
    Main m = Robolectric.buildActivity(Main.class).setup().get();
    String authority = m.getPackageName() + ".updates";
    File inside = new File(m.getCacheDir(), "updates/test.apk");
    assertEquals(
        "content",
        androidx.core.content.FileProvider.getUriForFile(m, authority, inside).getScheme());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            androidx.core.content.FileProvider.getUriForFile(
                m, authority, new File(m.getCacheDir(), "other")));
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h780dp-xhdpi")
  public void compactFoldersQueue() throws Exception {
    prefs.edit().putBoolean("oled", true).apply();
    Main m = launch();
    o.current = "demo:1";
    o.titles.put(o.current, "Gece Treni.mp3");
    o.titles.put("demo:2", "Kuzey.wav");
    o.titles.put("demo:3", "Yol.m4a");
    Catalog.attach("drive:sample", "Akşam Yolu", java.util.Arrays.asList(o.current, "demo:2"));
    Catalog.attach("demo:local", "Hafta Sonu", java.util.Collections.singleton("demo:3"));
    o.queue.add("demo:2");
    save(true);
    m.folderTab.performClick();
    idle();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    render(m.root, "folders");
    assertEquals(3, m.tab);
    assertTrue(m.folderTab.isSelected());
    assertEquals(2, m.list.getCount());
    assertEquals(View.VISIBLE, m.mini.getVisibility());
    for (View v : new View[] {m.shuffle, m.repeat, m.queue, m.play, m.previous, m.next}) {
      assertTrue(v.getWidth() >= m.dp(48));
      assertTrue(v.getHeight() >= m.dp(48));
      assertTrue(v.getRight() <= ((View) v.getParent()).getWidth());
    }
    m.list.getChildAt(0).performClick();
    idle();
    assertEquals(4, m.tab);
    assertEquals(2, m.visible.size());
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    render(m.root, "in-folder");
    m.sources.action.performClick();
    idle();
    AlertDialog sheet = ShadowAlertDialog.getLatestAlertDialog();
    assertEquals(5, sheet.getListView().getCount());
    assertEquals(t("Otomatik eşitleme", "Auto sync"), sheet.getListView().getItemAtPosition(4));
    assertEquals(
        Gravity.BOTTOM, sheet.getWindow().getAttributes().gravity & Gravity.VERTICAL_GRAVITY_MASK);
    sheet.dismiss();
    m.queue.performClick();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    render(m.root, "queue");
    assertTrue(m.queue.isSelected());
    assertEquals(1, m.visible.size());
    m.title.performClick();
    idle();
    assertTrue(m.playing.queue.isSelected());
    m.playing.close();
    m.onBackPressed();
    assertEquals(4, m.tab);
    m.title.performClick();
    idle();
    assertFalse(m.playing.queue.isSelected());
    assertEquals(View.GONE, m.sources.add.getVisibility());
    for (int speed : new int[] {0, 1, 2, 3}) {
      prefs.edit().putInt("speed", speed).apply();
      int y = m.playing.art.getTop();
      m.playing.queue.performClick();
      idle();
      AlertDialog active = m.playing.panel;
      assertTrue(active.isShowing());
      assertTrue(m.playing.dialog.isShowing());
      assertEquals(4, m.tab);
      assertEquals(y, m.playing.art.getTop());
      assertEquals(2, active.getListView().getCount());
      if (speed == 0) assertNull(m.transition.owner);
      active.onBackPressed();
      m.playing.queue.performClick();
      idle();
      assertTrue(m.playing.panel.isShowing());
      assertTrue(m.playing.dialog.isShowing());
      m.playing.panel.dismiss();
      idle();
    }
    prefs.edit().putInt("speed", 1).apply();
    m.playing.close();
    m.queue.performClick();
    idle();
    ((ViewGroup) m.adapter.getView(0, null, m.list)).getChildAt(3).performClick();
    assertTrue(o.queue.isEmpty());
    assertTrue(o.titles.containsKey("demo:2"));
    m.sources.back.performClick();
    m.sources.back.performClick();
    assertEquals(3, m.tab);
    m.sources.action.performClick();
    idle();
    AlertDialog add = ShadowAlertDialog.getLatestAlertDialog();
    assertEquals(3, add.getListView().getCount());
    assertEquals(m.accent, add.getButton(-2).getCurrentTextColor());
    View panel = add.getWindow().getDecorView();
    panel.measure(
        View.MeasureSpec.makeMeasureSpec(m.dp(340), View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(m.dp(690), View.MeasureSpec.AT_MOST));
    panel.layout(0, 0, panel.getMeasuredWidth(), panel.getMeasuredHeight());
    assertTrue(panel.getHeight() > m.dp(180));
    Bitmap img = Bitmap.createBitmap(panel.getWidth(), panel.getHeight(), Bitmap.Config.ARGB_8888);
    panel.draw(new Canvas(img));
    try (FileOutputStream out = new FileOutputStream("build/screens/source-panel.png")) {
      img.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
    add.dismiss();
    english = true;
    prefs
        .edit()
        .putBoolean("custom", true)
        .putInt("background", 0xff071e2b)
        .putInt("surface", 0xff103149)
        .putInt("accent", 0xff76cbff)
        .apply();
    m.render();
    idle();
    m.carButton.performClick();
    idle();
    assertEquals(0xff76cbff, m.car.cover.theme);
    assertEquals("Exit", m.car.exit.getText().toString());
    settle();
    render(m.car.screen, "car-custom");
    m.car.exit.performClick();
    m.queue.performClick();
    assertTrue(m.queue.getContentDescription().toString().startsWith("Queue"));
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  public void screens() throws Exception {
    prefs.edit().putBoolean("oled", true).commit();
    Main m = Robolectric.buildActivity(Main.class).setup().get();
    assertEquals(Color.BLACK, m.bg);
    for (String song :
        new String[] {
          "Mavi Saat",
          "Sabah Işığı",
          "Kuzey",
          "Okyanus",
          "Sakin Yol",
          "Yansımalar",
          "Gün Batımı",
          "Gece Treni"
        }) o.titles.put("demo:" + song, song);
    o.current = "demo:Kuzey";
    o.stars.add(o.current);
    o.stars.add("demo:Okyanus");
    Catalog.attach("demo:folder", "Gün Batımı", o.titles.keySet());
    m.shuffle.performClick();
    m.repeat.performClick();
    assertTrue(m.shuffle.isSelected());
    assertTrue(m.repeat.isSelected());
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    render(m.root, "library");
    m.title.performClick();
    idle();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    render(m.playing.page, "playing");
    m.playing.close();
    m.carButton.performClick();
    assertTrue(m.car.shown);
    settle();
    render(m.car.screen, "car");
    m.car.exit.performClick();
    assertFalse(m.car.shown);
    m.repeat.performClick();
    assertEquals(2, o.repeat);
    m.repeat.performClick();
    assertFalse(m.repeat.isSelected());
    m.settings();
    Dialog d = ShadowDialog.getLatestDialog();
    assertTrue(d.isShowing());
    View settings = ((ViewGroup) d.findViewById(android.R.id.content)).getChildAt(0);
    settle();
    render(settings, "settings");
    TextView fade = find(content(d), "Yumuşak geçiş");
    settings.scrollTo(0, fade.getTop() - m.dp(140));
    settle();
    render(settings, "playback-settings");
    settings.scrollTo(0, 0);
    find(content(d), "Tema").performClick();
    clickItem(4);
    AlertDialog editor = ShadowAlertDialog.getLatestAlertDialog();
    EditText color = (EditText) find(content(editor), "#C5A8FF");
    color.setText("#76CBFF");
    settle();
    render(editor.getWindow().getDecorView(), "colors");
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h780dp-xhdpi")
  public void glassTour() throws Exception {
    Main m = launch();
    assertFalse(m.glass);
    m.gear.performClick();
    Dialog d = ShadowDialog.getLatestDialog();
    find(content(d), "Tema").performClick();
    clickItem(3);
    assertTrue(m.frost);
    settle();
    render(content(d).getChildAt(0), "glass-settings");
    find(content(d), "Saydamlığı azalt").performClick();
    assertFalse(m.frost);
    find(content(d), "Saydamlığı azalt").performClick();
    assertTrue(m.frost);
    d.dismiss();
    for (String song :
        new String[] {
          "Mavi Saat",
          "Sabah Işığı",
          "Kuzey",
          "Okyanus",
          "Sakin Yol",
          "Yansımalar",
          "Gün Batımı",
          "Gece Treni"
        }) o.titles.put("demo:" + song, song);
    o.current = "demo:Kuzey";
    o.stars.add(o.current);
    o.stars.add("demo:Okyanus");
    Catalog.attach("demo:folder", "Gün Batımı", o.titles.keySet());
    m.shuffle.performClick();
    m.repeat.performClick();
    assertTrue(m.shuffle.isSelected());
    assertTrue(m.repeat.isSelected());
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    render(m.root, "glass-home");
    m.shelf.actions("demo:folder");
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
    AlertDialog panel = ShadowAlertDialog.getLatestAlertDialog();
    View decor = panel.getWindow().getDecorView();
    Bitmap shot =
        Bitmap.createBitmap(m.root.getWidth(), m.root.getHeight(), Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(shot);
    m.root.draw(canvas);
    canvas.drawColor(0x87000000);
    canvas.translate(
        (shot.getWidth() - decor.getWidth()) / 2f, shot.getHeight() - decor.getHeight() - m.dp(10));
    decor.draw(canvas);
    try (FileOutputStream out = new FileOutputStream("build/screens/glass-dialog.png")) {
      shot.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
    panel.dismiss();
    m.title.performClick();
    idle();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    render(m.playing.page, "glass-playing");
    assertNotSame(m.playing.toggle.getParent(), m.playing.shuffle.getParent());
    for (View control :
        new View[] {m.playing.toggle, m.playing.repeat, m.playing.shuffle, m.playing.queue}) {
      assertTrue(control.getWidth() >= m.dp(48));
      assertTrue(control.getHeight() >= m.dp(48));
    }
    m.playing.close();
    m.carButton.performClick();
    assertTrue(m.car.shown);
    settle();
    render(m.car.screen, "glass-car");
    m.car.exit.performClick();
    assertFalse(m.car.shown);

    english = true;
    m.render();
    m.settings();
    d = ShadowDialog.getLatestDialog();
    find(content(d), "Theme").performClick();
    clickItem(2);
    assertEquals(Color.BLACK, m.bg);
    assertFalse(m.glass);
    assertEquals("demo:Kuzey", o.current);
    assertTrue(o.stars.contains(o.current));
    find(content(d), "Theme").performClick();
    clickItem(1);
    assertTrue(mint);
    assertFalse(m.glass);
  }

  @Test
  @Config(qualifiers = "w360dp-h780dp-night-xhdpi")
  public void glassCustomDialog() {
    prefs.edit().putBoolean("glass", true).putBoolean("solidGlass", true).apply();
    Main m = launch();
    assertTrue(m.glass);
    assertFalse(m.frost);
    m.settings();
    Dialog d = ShadowDialog.getLatestDialog();
    find(content(d), "Saydamlığı azalt").performClick();
    assertTrue(m.frost);
    find(content(d), "Tema").performClick();
    clickItem(4);
    AlertDialog editor = ShadowAlertDialog.getLatestAlertDialog();
    assertEquals(
        android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
        editor.getWindow().getAttributes().softInputMode & 0xf0);
    EditText field = (EditText) find(content(editor), "#C5A8FF");
    field.requestFocus();
    field.setText("#83FFD0");
    editor.getButton(-1).performClick();
    idle();
    assertFalse(m.glass);
    assertEquals(0xff83ffd0, m.accent);
    find(content(d), "Tema").performClick();
    clickItem(3);
    assertTrue(m.glass);
    assertEquals(0xff83ffd0, Palette.saved()[2]);
  }

  @Test
  public void vividEntry() {
    Main m = launch();
    m.gear.performClick();
    Dialog d = ShadowDialog.getLatestDialog();
    assertNull(find(content(d), "✦"));
    find(content(d), "Tema").performClick();
    clickItem(3);
    assertTrue(m.glass);
    find(content(d), "Animasyonlar").performClick();
    clickItem(0);
    assertFalse(Motion.on());
    find(content(d), "Animasyonlar").performClick();
    clickItem(3);
    assertEquals(470, Motion.ms(235));
    d.dismiss();
    m.carButton.performClick();
    find(m.car.screen, "♫").performClick();
    clickItem(0);
    assertTrue(m.car.shown);
    m.car.exit.performClick();
    assertFalse(m.car.shown);
  }

  @Test
  public void vividPicker() throws Exception {
    assertEquals(1, Songs.folderRequest("test@example.org", "abc").getRequestedScopes().size());
    Bundle b = new Bundle();
    b.putString("picked_file_ids", "abc,def");
    assertFalse(Songs.exact(b, "drive:abc"));
    b.putString("picked_file_ids", "abc");
    assertTrue(Songs.exact(b, "drive:abc"));
    JSONObject f =
        new JSONObject()
            .put("id", "abc")
            .put("mimeType", Drive.FOLDER)
            .put("capabilities", new JSONObject().put("canAddChildren", false));
    assertFalse(Songs.allowed(f, "drive:abc"));
    f.getJSONObject("capabilities").put("canAddChildren", true);
    assertTrue(Songs.allowed(f, "drive:abc"));
    assertFalse(Songs.allowed(f, "drive:def"));
    Main m = launch();
    m.shelf.edit.open("drive:abc");
    Intent i = Shadows.shadowOf(m).getNextStartedActivity();
    assertEquals("com.google.android.apps.docs", i.getPackage());
    assertEquals("https://drive.google.com/drive/folders/abc", i.getDataString());
  }

  @Test
  public void vividDownloads() {
    Main m = launch();
    for (String id : new String[] {"a", "b", "c"}) o.titles.put(id, id);
    Catalog.attach("demo:g", "Group", java.util.Arrays.asList("a", "b"));
    Downloads.mark("demo:g");
    prefs
        .edit()
        .putString(Offline.PREFIX + "a", "content://demo/a")
        .putString(Offline.PREFIX + "c", "content://demo/c")
        .apply();
    m.downloads.collect();
    assertEquals(java.util.Arrays.asList("a"), m.downloads.folders.get("demo:g"));
    assertEquals(java.util.Arrays.asList("c"), m.downloads.single);
    m.downloads.show();
    clickItem(1);
    assertEquals(
        "Group   ·   1 / 2",
        ShadowAlertDialog.getLatestAlertDialog().getListView().getAdapter().getItem(0));
  }

  @Test
  public void networkTransitions() {
    Main m = launch();
    o.titles.put("demo:t", "a");
    prefs.edit().putString(Offline.PREFIX + "demo:t", "content://sample/id").apply();
    m.downloads.changed(false);
    m.downloads.changed(true);
    assertEquals(7, m.tab);
    assertEquals(View.VISIBLE, m.downloaded.getVisibility());
    m.shelves.performClick();
    m.downloads.changed(true);
    assertEquals(5, m.tab);
    m.downloads.changed(false);
    assertEquals(View.GONE, m.downloaded.getVisibility());
    assertEquals(5, m.tab);
    m.downloads.changed(true);
    assertEquals(5, m.tab);
    assertNull(Shadows.shadowOf(m).getNextStartedService());
  }

  @Test
  public void rotationStops() {
    Main m = launch();
    o.current = "demo:r";
    o.titles.put(o.current, "Record");
    save(true);
    org.robolectric.android.controller.ServiceController<Audio> ctl =
        Robolectric.buildService(Audio.class).create();
    try {
      Audio a = ctl.get();
      m.carButton.performClick();
      idle();
      CarScreen.Dial dial = (CarScreen.Dial) m.car.cover;
      a.playing = true;
      m.car.refresh();
      assertNotNull(
          "shown="
              + m.car.shown
              + " active="
              + (CarLink.visible == m)
              + " service="
              + (Audio.live == a)
              + " motion="
              + Motion.on(),
          dial.rotation);
      a.playing = false;
      m.car.refresh();
      assertNull(dial.rotation);
      prefs.edit().putInt("speed", 0).apply();
      a.playing = true;
      m.car.refresh();
      assertNull(dial.rotation);
      a.playing = false;
      m.car.leave();
    } finally {
      ctl.destroy();
    }
  }

  @Test
  public void downloadShortcut() {
    Main m = launch();
    o.titles.put("demo:d", "Demo");
    save(true);
    prefs.edit().putString(Offline.PREFIX + "demo:d", "content://demo/d").apply();
    ((ViewGroup) m.adapter.getView(0, null, m.list)).getChildAt(5).performClick();
    AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
    d.getButton(-2).performClick();
    assertTrue(Offline.has("demo:d"));
  }

  void settle() {
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(480));
  }

  SeekBar findSlider(View v) {
    if (v instanceof SeekBar) return (SeekBar) v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        SeekBar r = findSlider(g.getChildAt(i));
        if (r != null) return r;
      }
    }
    return null;
  }

  @Test
  public void stableUpgrade() throws Exception {
    JSONObject release = new JSONObject().put("tag_name", "v1.0.0").put("prerelease", false);
    JSONArray versions =
        new JSONArray()
            .put(release)
            .put(new JSONObject().put("tag_name", "v0.10.0-beta.9").put("prerelease", true));
    for (boolean preview : new boolean[] {true, false}) {
      assertSame(release, Updates.latest(versions, "0.10.0-beta.9", preview));
      assertSame(release, Updates.latest(versions, "0.9.0", preview));
      assertNull(Updates.latest(versions, "1.0.0", preview));
    }
    assertEquals("a".repeat(64), Updates.checksum("Android 1.0\nAPK SHA-256 " + "a".repeat(64)));
  }

  @Test
  public void cleanLocalCancelAndRetry() {
    Main m = launch();
    assertTrue(o.titles.isEmpty());
    for (int i : new int[] {1, 2, 1}) {
      m.empty.performClick();
      clickItem(i);
      Intent picker = Shadows.shadowOf(m).getNextStartedActivityForResult().intent;
      assertEquals(
          i == 1 ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT_TREE,
          picker.getAction());
      assertTrue((picker.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
      assertTrue((picker.getFlags() & Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0);
      m.onActivityResult(99 + i, Activity.RESULT_CANCELED, null);
      idle();
      assertTrue(o.titles.isEmpty());
    }
  }

  @Test
  public void retainedLibraryAndTheme() {
    var controller = Robolectric.buildActivity(Main.class).setup();
    Main m = controller.get();
    o.titles.put("demo:first", "Yelken");
    o.titles.put("demo:last", "Mavi Saat");
    o.current = "demo:first";
    o.queue.add("demo:last");
    o.stars.add("demo:first");
    Catalog.lists.put("Demo", new java.util.ArrayList<>(o.titles.keySet()));
    prefs.edit().putBoolean("oled", true).putInt("wall", 13).apply();
    save(true);
    controller.recreate();
    Main next = controller.get();
    assertTrue(m.isDestroyed());
    assertEquals(Color.BLACK, next.bg);
    assertEquals(13, Backdrop.choice());
    Catalog.lists.clear();
    Catalog.load();
    assertEquals(2, Catalog.lists.get("Demo").size());
    assertTrue(
        prefs.getStringSet("stars", java.util.Collections.emptySet()).contains("demo:first"));
    assertTrue(prefs.getString("queue", "").contains("demo:last"));
    next.title.performClick();
    settle();
    assertTrue(next.playing.dialog.isShowing());
    next.playing.queue.performClick();
    next.playing.panel.onBackPressed();
    ((ViewGroup) next.playing.queue.getParent()).getChildAt(2).performClick();
    assertTrue(next.car.shown);
    next.playing.dialog.onBackPressed();
    settle();
    assertFalse(next.car.shown);
    assertEquals(View.VISIBLE, next.playing.page.getVisibility());
    assertNull(next.transition.owner);
  }

  @Test
  public void betaUpdate() throws Exception {
    assertTrue(Updates.newer("v0.10.0-beta.1", "0.9.0"));
    assertTrue(Updates.newer("v0.10.0-beta.10", "0.10.0-beta.2"));
    assertTrue(Updates.newer("v0.10.0", "0.10.0-beta.1"));
    assertFalse(Updates.newer("v0.10.0-beta.1", "0.10.0"));
    JSONArray releases = new JSONArray("[{tag_name:'v0.10.0-beta.1',prerelease:true}]");
    assertNull(Updates.latest(releases, "0.9.0", false));
    assertNotNull(Updates.latest(releases, "0.9.0", true));
    releases.put(new JSONObject().put("tag_name", "v0.10.0-beta.2").put("prerelease", true));
    assertEquals(
        "v0.10.0-beta.2", Updates.latest(releases, "0.10.0-beta.1", true).getString("tag_name"));
    assertNull(Updates.latest(releases, "0.10.0-beta.1", false));
    assertFalse(Updates.due(0, 0, 100));
    assertFalse(Updates.due(7, 100, 86400001));
    assertTrue(Updates.due(1, 100, 86400100));
    Main m = launch();
    m.settings();
    find(content(ShadowDialog.getLatestDialog()), "Kontrol sıklığı").performClick();
    clickItem(2);
    assertEquals(7, prefs.getInt("checkDays", 0));
    prefs.edit().remove("checkDays").apply();
  }

  @Test
  public void betaGrant() {
    Main m = launch();
    m.grant.pending = Songs.WRITE;
    m.grant.key = m.songs.key = "drive:abc";
    m.grant.owner = m.songs.owner = "demo";
    m.songs.raw = "Tone.wav";
    m.songs.track = "demo:t";
    Bundle state = new Bundle();
    m.onSaveInstanceState(state);
    Main next =
        Robolectric.buildActivity(Main.class).create(state).start().resume().visible().get();
    assertEquals("demo:t", next.songs.track);
    assertEquals("drive:abc", next.grant.key);
    next.onActivityResult(Songs.WRITE, Activity.RESULT_OK, null);
    AlertDialog error = ShadowAlertDialog.getLatestAlertDialog();
    assertTrue(error.isShowing());
    error.dismiss();
    next.onActivityResult(Songs.WRITE, Activity.RESULT_OK, null);
    assertFalse(error.isShowing());
    assertEquals(0, next.grant.pending);
    Bundle b = new Bundle();
    b.putStringArray("picked_file_ids", new String[] {"abc"});
    assertTrue(Songs.exact(b, "drive:abc"));
    b.putStringArray("picked_file_ids", new String[] {"abc", "other"});
    assertFalse(Songs.exact(b, "drive:abc"));
  }

  @Test
  public void betaRename() throws Exception {
    JSONObject f =
        new JSONObject()
            .put("id", "abc")
            .put("mimeType", Drive.FOLDER)
            .put("capabilities", new JSONObject().put("canRename", true));
    assertTrue(FolderGrant.allowed(f, "drive:abc", FolderEdit.CONSENT));
    assertFalse(FolderGrant.allowed(f, "drive:abc", Songs.WRITE));
    assertFalse(FolderGrant.allowed(f, "drive:other", FolderEdit.CONSENT));
    f.put("trashed", true);
    assertFalse(FolderGrant.allowed(f, "drive:abc", FolderEdit.CONSENT));
    Main m = launch();
    m.shelf.edit.key = m.grant.key = "drive:abc";
    m.shelf.edit.name = "New";
    m.grant.pending = FolderEdit.CONSENT;
    Bundle b = new Bundle();
    m.grant.save(b);
    m.shelf.edit.saveState(b);
    Main n = launch();
    n.grant.restore(b);
    n.shelf.edit.restore(b);
    assertEquals("New", n.shelf.edit.name);
    assertTrue(n.grant.consume(FolderEdit.CONSENT));
    assertFalse(n.grant.consume(FolderEdit.CONSENT));
  }

  @Test
  public void betaRecents() throws Exception {
    Main m = launch();
    o.current = "demo:record";
    o.titles.put(o.current, "Plak.mp3");
    Catalog.attach("demo:f", "Yol", o.titles.keySet());
    org.robolectric.android.controller.ServiceController<Audio> ctl =
        Robolectric.buildService(Audio.class).create();
    Audio a = ctl.get();
    try {
      a.player = simulated(4000);
      a.ready = a.playing = true;
      a.update();
      android.media.MediaMetadata meta = a.metadata();
      Notification active = Shadows.shadowOf(a).getLastForegroundNotification();
      assertEquals(3, active.actions.length);
      assertEquals("Plak", active.extras.getString(Notification.EXTRA_TITLE));
      assertEquals("Plak", meta.getString(android.media.MediaMetadata.METADATA_KEY_TITLE));
      assertNotNull(meta.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART));
      assertEquals(30000, meta.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION));
      a.mix.next = simulated(0);
      a.onTaskRemoved(new Intent());
      assertNull(a.mix.next);
      assertNull(a.player);
      assertFalse(a.playing);
      assertFalse(a.session.isActive());
      assertTrue(o.titles.containsKey(o.current));
    } finally {
      ctl.destroy();
    }
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h780dp-xhdpi")
  public void betaLists() throws Exception {
    prefs.edit().putBoolean("oled", true).apply();
    Main m = launch();
    o.titles.put("drive:one", "Gece");
    o.titles.put("demo:two", "Sabah");
    Catalog.lists.put("Yolculuk", new java.util.ArrayList<>(o.titles.keySet()));
    Catalog.lists.put("Hafta sonu", new java.util.ArrayList<>(o.titles.keySet()));
    o.current = "demo:two";
    save(true);
    m.shelves.performClick();
    settle();
    render(m.root, "playlists");
    assertNotNull(m.sources.action.getCompoundDrawables()[0]);
    assertNotNull(m.sources.back.getCompoundDrawables()[0]);
    assertEquals(5, m.tab);
    m.sources.getView(1, null, m.list).performClick();
    assertEquals(2, m.visible.size());
    m.onBackPressed();
    assertEquals(5, m.tab);
    m.section(0, null);
    m.downloads.changed(true);
    settle();
    render(m.root, "offline");
    assertEquals(View.VISIBLE, m.downloaded.getVisibility());
    ((ViewGroup) m.adapter.getView(0, null, m.list)).getChildAt(0).performClick();
    assertNull(Shadows.shadowOf(m).getNextStartedService());
  }

  void render(View v, String name) throws Exception {
    int width = v.getResources().getConfiguration().screenWidthDp * 2,
        height = v.getResources().getConfiguration().screenHeightDp * 2;
    v.measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
    v.layout(0, 0, width, height);
    Bitmap b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
    v.draw(new Canvas(b));
    File dir = new File("build/screens");
    dir.mkdirs();
    try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
      b.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h780dp-xhdpi")
  public void backgroundPicker() throws Exception {
    Main m = launch();
    m.gear.performClick();
    Options settings = m.options;
    find(settings.body, "Tema").performClick();
    clickItem(3);
    find(settings.body, "Arka plan").performClick();
    wall(2);
    assertEquals(2, Backdrop.choice());
    SeekBar slider =
        (SeekBar)
            settings.body.getChildAt(
                settings.body.indexOfChild(find(settings.body, "Görünürlük")) + 1);
    slider.setProgress(0);
    assertEquals(0, prefs.getInt("visibility", -1));
    slider.setProgress(100);
    settle();
    render(settings.scroll, "background");
    find(settings.body, "Arka plan").performClick();
    wall(4);
    Intent intent = Shadows.shadowOf(m).getNextStartedActivityForResult().intent;
    assertEquals(android.provider.MediaStore.ACTION_PICK_IMAGES, intent.getAction());
    assertEquals("image/*", intent.getType());
    m.onActivityResult(Backdrop.PICK, Activity.RESULT_CANCELED, null);
    assertEquals(2, Backdrop.choice());
    File sample = new File(m.getCacheDir(), "plain.png");
    Bitmap plain = Bitmap.createBitmap(2048, 128, Bitmap.Config.ARGB_8888);
    plain.eraseColor(Color.BLUE);
    try (FileOutputStream out = new FileOutputStream(sample)) {
      plain.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
    m.onActivityResult(
        Backdrop.PICK, Activity.RESULT_OK, new Intent().setData(Uri.fromFile(sample)));
    Backdrop.disk.submit(() -> {}).get();
    idle();
    assertEquals(2, Backdrop.choice());
    Dialog crop = ShadowDialog.getLatestDialog();
    settle();
    find(content(crop), "Uygula").performClick();
    Backdrop.disk.submit(() -> {}).get();
    idle();
    assertEquals(4, Backdrop.choice());
    assertTrue(Backdrop.photo.getWidth() <= 1440);
    slider =
        (SeekBar)
            settings.body.getChildAt(
                settings.body.indexOfChild(find(settings.body, "Görünürlük")) + 1);
    slider.setProgress(32);
    settings.dialog.dismiss();
    Backdrop.photo = null;
    o.titles.put("demo:t", "Tone");
    Catalog.lists.put(
        "Mix", new java.util.ArrayList<>(java.util.Collections.singletonList("demo:t")));
    save(true);
    Catalog.load();
    Main next = launch();
    Backdrop.disk.submit(() -> {}).get();
    idle();
    assertNotNull(Backdrop.photo);
    assertEquals(32, prefs.getInt("visibility", -1));
    assertEquals("demo:t", Catalog.lists.get("Mix").get(0));
    next.gear.performClick();
    find(next.options.body, "Arka plan").performClick();
    wall(16);
    Backdrop.disk.submit(() -> {}).get();
    assertFalse(Backdrop.file(next).getBaseFile().exists());
    assertTrue(sample.exists());
    assertEquals(0, Backdrop.choice());
  }

  @Test
  public void pendingIntentIntegrity() throws Exception {
    Main m = launch();
    prefs.edit().putString("account", "demo").apply();
    Catalog.folders.put("drive:abc", "Sample");
    for (int code : new int[] {Songs.WRITE, FolderEdit.CONSENT}) {
      m.shelf.edit.owner = m.songs.owner = "demo";
      m.shelf.edit.key = m.songs.key = "drive:abc";
      m.shelf.edit.name = "New";
      m.songs.track = "demo:t";
      m.songs.raw = "Tone.wav";
      m.grant.capture(code, "drive:abc", "demo");
      m.grant.pending = code;
      Bundle state = new Bundle();
      m.onSaveInstanceState(state);
      Main next =
          Robolectric.buildActivity(Main.class).create(state).start().resume().visible().get();
      assertTrue(next.grant.matches(code));
      assertTrue(next.grant.consume(code));
      assertFalse(next.grant.consume(code));
      prefs.edit().putString("account", "other").apply();
      assertFalse(next.grant.matches(code));
      prefs.edit().putString("account", "demo").apply();
      next.songs.key = next.shelf.edit.key = "drive:other";
      assertFalse(next.grant.matches(code));
      next.songs.key = next.shelf.edit.key = "drive:abc";
      next.songs.track = next.shelf.edit.name = "changed";
      assertFalse(next.grant.matches(code));
    }
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h720dp-xhdpi")
  public void betaThreePlayer() throws Exception {
    Main m = launch();
    m.gear.performClick();
    Options settings = m.options;
    for (int i = 5; i < 10; i++) {
      find(settings.body, "Arka plan").performClick();
      settle();

      if (i == 5)
        render(ShadowAlertDialog.getLatestAlertDialog().getWindow().getDecorView(), "palettes");
      wall(i);
      assertEquals(i, Backdrop.choice());
    }
    settings.dialog.dismiss();
    o.current = "demo:long";
    o.titles.put(o.current, "Ufukta Yavaşça Kaybolan Yıldızların Ardında · Akşam Yolculuğu");
    m.refreshList();
    m.title.performClick();
    settle();
    render(m.playing.page, "long-title");
    assertTrue(m.playing.title.getLineCount() <= 3);
    assertEquals(1, m.playing.title.getLineCount());
    assertEquals(
        24 * (int) m.getResources().getDisplayMetrics().density,
        m.playing.title.getAutoSizeMaxTextSize());
    ViewGroup row = (ViewGroup) m.playing.toggle.getParent();
    assertEquals(m.dp(56), row.getChildAt(0).getWidth());
    assertEquals(row.getChildAt(0).getWidth(), m.playing.toggle.getWidth());
    assertEquals(row.getChildAt(4).getWidth(), m.playing.toggle.getWidth());
    assertEquals(m.dp(212), m.playing.art.getHeight());
    assertTrue(((View) m.playing.title.getParent()).getHeight() < m.playing.page.getHeight() / 2);
  }

  static class Reply extends java.net.HttpURLConnection {
    ByteArrayOutputStream body = new ByteArrayOutputStream();
    int status;
    String response;

    Reply(String url, int code, String json) throws Exception {
      super(new java.net.URL(url));
      status = code;
      response = json;
    }

    public void connect() {}

    public void disconnect() {}

    public boolean usingProxy() {
      return false;
    }

    public OutputStream getOutputStream() {
      return body;
    }

    public int getResponseCode() {
      return status;
    }

    public InputStream getErrorStream() {
      return new ByteArrayInputStream(response.getBytes());
    }

    public InputStream getInputStream() throws IOException {
      if (body.size() > 0) {
        try {
          String posted = body.toString("UTF-8");
          JSONObject meta =
              new JSONObject(posted.substring(posted.indexOf("{"), posted.indexOf("}") + 1));
          return new ByteArrayInputStream(
              meta.put("size", 4).put("id", "copy").toString().getBytes());
        } catch (Exception ex) {
          throw new IOException();
        }
      }
      return getErrorStream();
    }
  }

  @Test
  public void betaThreeWrite() throws Exception {
    Main m = launch();
    prefs.edit().putString("account", "demo").apply();
    Catalog.folders.put("drive:abc", "Demo");
    m.songs.key = "drive:abc";
    m.songs.owner = "demo";
    Uri source = Uri.parse("content://test.local/test.wav");
    Shadows.shadowOf(m.getContentResolver())
        .registerInputStreamSupplier(
            source, () -> new ByteArrayInputStream(new byte[] {1, 2, 3, 4}));
    m.onActivityResult(
        Songs.FILE,
        Activity.RESULT_OK,
        new Intent().setData(source).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    worker.submit(() -> {}).get();
    idle();
    assertEquals(source.toString(), m.songs.track);
    assertNotNull(m.songs.raw);
    ShadowAlertDialog.getLatestAlertDialog().dismiss();
    m.songs.raw = "Tone.wav";
    m.grant.capture(Songs.WRITE, "drive:abc", "demo");
    m.grant.pending = Songs.WRITE;
    Bundle saved = new Bundle();
    m.onSaveInstanceState(saved);
    Main next =
        Robolectric.buildActivity(Main.class).create(saved).start().resume().visible().get();
    assertTrue(next.grant.consume(Songs.WRITE));
    java.util.List<Reply> calls = new java.util.ArrayList<>();
    next.grant.api =
        new WriteApi() {
          java.net.HttpURLConnection connect(String url) throws IOException {
            try {
              Reply reply =
                  new Reply(
                      url,
                      200,
                      url.contains("about?")
                          ? "{user:{emailAddress:'demo'}}"
                          : "{id:'abc',mimeType:'application/vnd.google-apps.folder',isAppAuthorized:true,capabilities:{canAddChildren:true}}");
              calls.add(reply);
              return reply;
            } catch (Exception ex) {
              throw new IOException();
            }
          }
        };
    Bundle params = new Bundle();
    params.putString("picked_file_ids", "abc");
    next.grant.verify(
        Songs.WRITE,
        new com.google.android.gms.auth.api.identity.AuthorizationResult(
            null,
            "mock",
            null,
            java.util.Collections.singletonList(FolderEdit.WRITE),
            null,
            null,
            params));
    worker.submit(() -> {}).get();
    idle();
    Offline.jobs.submit(() -> {}).get();
    idle();
    assertEquals(3, calls.size());
    assertTrue(calls.get(1).getURL().toString().contains("isAppAuthorized"));
    assertTrue(calls.get(2).body.toString("UTF-8").contains("\"parents\":[\"abc\"]"));
    assertEquals("drive:abc", Catalog.parents.get("drive:copy"));
    assertFalse(next.grant.consume(Songs.WRITE));
    params.putString("picked_file_ids", "xyz");
    next.grant.verify(
        Songs.WRITE,
        new com.google.android.gms.auth.api.identity.AuthorizationResult(
            null,
            "mock",
            null,
            java.util.Collections.singletonList(FolderEdit.WRITE),
            null,
            null,
            params));
    assertTrue(ShadowAlertDialog.getLatestAlertDialog().isShowing());
    assertEquals(3, calls.size());
  }

  @Test
  public void betaThreeErrors() throws Exception {
    Main m = launch();
    for (String reason :
        new String[] {
          "authError", "appNotAuthorizedToFile", "insufficientFilePermissions", "private-value"
        }) {
      int code = reason.equals("authError") ? 401 : 403;
      Reply r =
          new Reply(
              "https://example.org",
              code,
              "{error:{errors:[{reason:'" + reason + "',message:'private-value'}]}}");
      WriteApi.Rejection e = WriteApi.rejection(r, "files.create");
      assertTrue(e.detail.contains("HTTP " + code));
      assertEquals(reason.equals("appNotAuthorizedToFile"), e.needsPicker());
      assertFalse(e.detail.contains("private-value"));
    }
    Uri denied = Uri.parse("content://test.local/unreadable");
    Shadows.shadowOf(m.getContentResolver())
        .registerInputStreamSupplier(
            denied,
            () -> {
              throw new SecurityException("private-value");
            });
    try {
      Songs.local(m.getContentResolver(), denied);
      fail();
    } catch (Drive.Problem ex) {
      assertEquals(Songs.sourceError(), ex.detail);
    }
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h800dp-xhdpi")
  public void fourthTour() throws Exception {
    Main m = launch();
    m.gear.performClick();
    Options settings = m.options;
    find(settings.body, "Tema").performClick();
    clickItem(3);
    for (int i = 5; i >= 0; i--) {
      find(settings.body, "Arka plan").performClick();
      wall(i + 10);
      assertEquals(10 + i, Backdrop.choice());
      assertEquals(92, Backdrop.visibility(10 + i));
    }
    settings.dialog.dismiss();
    o.current = "demo:0";
    for (int i = 0; i < 4; i++)
      o.titles.put(
          "demo:" + i, new String[] {"Mavi Saat", "Güneşin Ardında", "Yelken", "Sakin Yol"}[i]);
    Catalog.attach("demo:f", "Yolculuk", o.titles.keySet());
    m.refreshList();
    settle();
    render(m.root, "ice");
    m.title.performClick();
    settle();
    render(m.playing.page, "square");
    assertFalse(m.playing.art.circular);
    assertTrue(((View) m.playing.title.getParent()).getHeight() < m.playing.page.getHeight() / 2);
    ((ViewGroup) m.playing.queue.getParent()).getChildAt(2).performClick();
    assertTrue(m.car.shown);
    assertEquals(View.GONE, m.playing.page.getVisibility());
    m.car.exit.performClick();
    o.queue.add("demo:1");
    o.queue.add("demo:2");
    m.title.performClick();
    settle();
    m.playing.queue.performClick();
    settle();
    assertTrue(m.playing.panel.isShowing());
    View decor = m.playing.panel.getWindow().getDecorView();
    Bitmap overlay =
        Bitmap.createBitmap(
            m.playing.page.getWidth(), m.playing.page.getHeight(), Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(overlay);
    m.playing.page.draw(c);
    c.drawColor(0x87000000);
    c.translate(
        (overlay.getWidth() - decor.getWidth()) / 2f,
        overlay.getHeight() - decor.getHeight() - m.dp(10));
    decor.draw(c);
    try (FileOutputStream out = new FileOutputStream("build/screens/now-queue.png")) {
      overlay.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
    m.playing.panel.onBackPressed();
    idle();
    assertTrue(m.playing.dialog.isShowing());
    m.playing.close();
    m.carButton.performClick();
    settle();
    assertEquals(1, m.car.screen.getAlpha(), .01);
    find(m.car.screen, "♫").performClick();
    clickItem(0);
    settle();
    assertEquals(4, m.car.music.getListView().getCount());
    View panel = m.car.music.getWindow().getDecorView();
    panel.measure(
        View.MeasureSpec.makeMeasureSpec(m.dp(340), View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(m.dp(700), View.MeasureSpec.AT_MOST));
    panel.layout(0, 0, panel.getMeasuredWidth(), panel.getMeasuredHeight());
    Bitmap shot = Bitmap.createBitmap(panel.getWidth(), panel.getHeight(), Bitmap.Config.ARGB_8888);
    panel.draw(new Canvas(shot));
    try (FileOutputStream out = new FileOutputStream("build/screens/car-music.png")) {
      shot.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
    m.car.leave();
    assertFalse(m.car.music.isShowing());
    prefs.edit().putInt("speed", 0).apply();
    m.title.performClick();
    assertNull(m.transition.owner);
    m.car.enter();
    assertNull(m.transition.owner);
    assertEquals(1, m.car.screen.getAlpha(), 0);
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h760dp-xhdpi")
  public void cropTour() throws Exception {
    Main m = launch();
    Framing f = new Framing(m, Backdrop.art(m, 11));
    f.show();
    settle();
    render(content(f.dialog).getChildAt(0), "editor");
    f.scale(100, 20, 20);
    assertEquals(6, f.zoom, 0);
    f.dx = 50000;
    f.dy = -50000;
    f.fit();
    for (int i = 0; i < 4; i++) {
      find(content(f.dialog), "Döndür").performClick();
      RectF area = new RectF(0, 0, f.image.getWidth(), f.image.getHeight());
      f.matrix.mapRect(area);
      area.inset(-1, -1);
      assertTrue(area.contains(f.bounds));
    }
    find(content(f.dialog), "Sıfırla").performClick();
    assertEquals(1, f.zoom, 0);
    find(content(f.dialog), "Vazgeç").performClick();
    assertEquals(0, Backdrop.choice());
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h800dp-xhdpi")
  public void oledAndCarLibrary() throws Exception {
    prefs.edit().putInt("wall", 12).putInt("visibility", 83).putBoolean("glass", true).apply();
    Main m = launch();
    o.current = "demo:first";
    o.titles.put(o.current, "Mavi Saat");
    o.titles.put("demo:second", "Yelken");
    m.refreshList();
    m.gear.performClick();
    Options settings = m.options;
    find(settings.body, "Tema").performClick();
    clickItem(2);
    for (View v : new View[] {settings.scroll, m.root})
      assertEquals(
          Color.BLACK, ((android.graphics.drawable.ColorDrawable) v.getBackground()).getColor());
    settings.dialog.dismiss();
    m.render();
    assertEquals(
        Color.BLACK, ((android.graphics.drawable.ColorDrawable) m.root.getBackground()).getColor());
    m.title.performClick();
    settle();
    assertEquals(
        Color.BLACK,
        ((android.graphics.drawable.ColorDrawable) m.playing.page.getBackground()).getColor());
    render(m.playing.page, "oled-player");
    ((ViewGroup) m.playing.queue.getParent()).getChildAt(2).performClick();
    settle();
    assertEquals(
        Color.BLACK,
        ((android.graphics.drawable.ColorDrawable) m.car.screen.getBackground()).getColor());
    find(m.car.screen, "♫").performClick();
    settle();
    ListView music = m.car.music.getListView();
    ViewGroup first = (ViewGroup) music.getAdapter().getView(0, null, music);
    ImageView glyph = (ImageView) first.getChildAt(0);
    assertEquals(m.dp(52), glyph.getLayoutParams().height);
    assertNotNull(glyph.getDrawable());
    render(m.car.music.getWindow().getDecorView(), "music-library");
    m.car.music.dismiss();
    m.car.exit.performClick();
    settle();
    m.playing.close();
    m.gear.performClick();
    find(m.options.body, "Tema").performClick();
    clickItem(3);
    assertTrue(m.glass);
    assertEquals(12, Backdrop.choice());
    assertEquals(83, Backdrop.visibility(12));
    assertFalse(m.root.getBackground() instanceof android.graphics.drawable.ColorDrawable);
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h800dp-xhdpi")
  public void carTrackMotion() throws Exception {
    Main m = launch();
    o.current = "demo:a";
    o.titles.put(o.current, "Mavi Saat");
    o.titles.put("demo:b", "Yelken");
    o.titles.put("demo:c", "Gün Batımı");
    m.refreshList();
    m.carButton.performClick();
    settle();
    CarScreen car = m.car;
    assertNull(car.trackMotion);
    for (int speed : new int[] {0, 1, 2, 3}) {
      prefs.edit().putInt("speed", speed).apply();
      o.current = "demo:b";
      m.refreshList();
      android.animation.ValueAnimator a = car.trackMotion;
      if (Motion.on()) {
        assertNotNull(a);
        a.setCurrentPlayTime(a.getDuration() / 2);
        assertTrue(car.title.getTranslationX() > 0);
        assertEquals(car.title.getTranslationX(), car.cover.getTranslationX(), 0);
        assertEquals(0, car.play.getTranslationX(), 0);
        car.refresh();
        assertSame(a, car.trackMotion);
        if (speed == 2) render(car.screen, "track-middle");
      } else assertNull(a);
      o.current = "demo:c";
      car.refresh();
      o.current = "demo:a";
      car.refresh();
      settle();
      assertEquals(o.current, car.cover.key);
      assertEquals("Mavi Saat", car.title.getText().toString());
      assertEquals(0, car.title.getTranslationX(), .01);
    }
    car.exit.performClick();
    assertNull(car.trackMotion);
  }

  private void verifyDock(Main m, String name) throws Exception {
    prefs.edit().putBoolean("glass", true).putInt("wall", 12).apply();
    m.render();
    o.current = "demo:blue";
    o.titles.put(o.current, "Gece Yolculuğu");
    Catalog.attach("demo:f", "Sahil", o.titles.keySet());
    m.refreshList();
    m.search.requestFocus();
    m.title.performClick();
    settle();
    Playing p = m.playing;
    assertFalse(m.search.hasFocus());
    assertEquals(
        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN,
        p.dialog.getWindow().getAttributes().softInputMode
            & WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE);
    WindowInsets insets =
        new WindowInsets.Builder()
            .setInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars(), Insets.of(0, m.dp(26), 0, m.dp(24)))
            .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, m.dp(26), 0, m.dp(24)))
            .build();
    p.page.dispatchApplyWindowInsets(insets);
    assertTrue(p.download.getBackground() instanceof Glass);
    prefs.edit().putString(Offline.PREFIX + o.current, "test-copy").apply();
    p.refresh();
    assertTrue(p.download.isActivated());
    assertTrue(p.download.getBackground() instanceof Glass);
    assertTrue(p.download.getContentDescription().toString().contains("İndirildi"));
    render(p.page, name);
    View card = (View) p.title.getParent();
    int width = m.getResources().getConfiguration().screenWidthDp;
    int height = m.getResources().getConfiguration().screenHeightDp;
    assertEquals(
        m.dp(height <= 620 ? 50 : height <= 660 ? 64 : 66), p.page.getHeight() - card.getBottom());
    assertEquals(m.dp(width < 340 ? 18 : 22), card.getLeft());
    assertEquals(card.getLeft(), p.page.getWidth() - card.getRight());
    assertEquals(m.dp(14), card.getPaddingBottom());
    assertEquals(p.title.getBottom() + m.dp(5), p.folder.getTop() + p.folder.getPaddingTop());
    assertEquals(p.title.getBottom() + m.dp(30), p.folder.getBottom());
    assertEquals(p.folder.getBottom(), ((View) p.position.getParent()).getTop());
    assertTrue(((View) p.toggle.getParent()).getPaddingBottom() >= m.dp(20));
    assertTrue(p.folder.getHeight() >= m.dp(48));
    assertEquals(
        m.dp(Math.min(220, Math.round(width * .56f)) + (height >= 660 ? 10 : 0)), p.art.getWidth());
    assertEquals(p.art.getWidth(), p.art.getHeight());
    assertTrue(p.art.getWidth() <= m.dp(230) && p.art.getWidth() > 0);
    ViewGroup controls = (ViewGroup) p.download.getParent();
    for (int i = 0; i < 5; i++) {
      View control = controls.getChildAt(i);
      assertTrue(control.getHeight() >= m.dp(48));
      assertTrue(control.getWidth() >= m.dp(48));
      assertTrue(Math.abs(control.getWidth() - controls.getChildAt(0).getWidth()) <= 1);
      assertTrue(control.getRight() <= controls.getWidth());
      assertNotNull(control.getBackground());
    }
    int speed = width == 320 ? 0 : width == 393 ? 3 : height <= 620 ? 1 : 2;
    prefs.edit().putInt("speed", speed).apply();
    View original = p.page;
    controls.getChildAt(2).performClick();
    assertTrue(m.car.shown);
    assertTrue(p.dialog.isShowing());
    assertSame(p.stage, m.car.screen.getParent());
    assertEquals(View.GONE, p.page.getVisibility());
    assertSame(Motion.on() ? m.car.screen : null, m.transition.owner);
    assertEquals(1, m.car.screen.getAlpha(), 0);
    if (Motion.on()) {
      android.animation.ValueAnimator slide = m.transition.slide;
      assertEquals(speed == 1 ? 300 : speed == 2 ? 360 : 450, slide.getDuration());
      slide.setCurrentPlayTime(slide.getDuration() / 4);
      float first = m.car.screen.getChildAt(0).getTranslationY();
      assertTrue(first > m.dp(4) && first < m.dp(6));
      slide.setCurrentPlayTime(slide.getDuration() / 2);
      float y = m.car.screen.getChildAt(0).getTranslationY();
      assertEquals(m.dp(3), y, .1);
      m.car.refresh();
      assertEquals(y, m.car.screen.getChildAt(0).getTranslationY(), .01);
      if (height == 850) render(p.stage, "car-middle");
    }
    p.dialog.onBackPressed();
    assertFalse(m.car.shown);
    assertSame(m.host, m.car.screen.getParent());
    assertEquals(View.VISIBLE, p.page.getVisibility());
    if (Motion.on()) {
      android.animation.ValueAnimator slide = m.transition.slide;
      slide.setCurrentPlayTime(slide.getDuration() / 2);
      assertTrue(card.getTranslationY() > 0 && card.getTranslationY() < m.dp(10));
      assertEquals(1, p.page.getAlpha(), 0);
      if (height == 850) render(p.stage, "return-middle");
    }
    assertTrue(p.dialog.isShowing());
    assertSame(original, p.page);
    assertSame(Motion.on() ? original : null, m.transition.owner);
    p.queue.performClick();
    assertTrue(p.panel.isShowing());
    p.panel.onBackPressed();
    idle();
    assertTrue(p.dialog.isShowing());
    controls.getChildAt(2).performClick();
    assertTrue(m.car.shown);
    m.car.exit.performClick();
    settle();
    assertTrue(p.dialog.isShowing());
    assertSame(original, p.page);
    assertEquals(1, p.page.getAlpha(), .01);
    assertNull(m.transition.owner);
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w320dp-h568dp-xhdpi")
  public void narrowDock() throws Exception {
    verifyDock(launch(), "narrow-player");
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w393dp-h852dp-xhdpi")
  public void wideDock() throws Exception {
    verifyDock(launch(), "wide-player");
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h850dp-xhdpi")
  public void tallDock() throws Exception {
    verifyDock(launch(), "tall-player");
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w360dp-h600dp-xhdpi")
  public void shortDock() throws Exception {
    verifyDock(launch(), "short-player");
  }
}
