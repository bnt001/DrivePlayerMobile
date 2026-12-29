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
      m.car.exit.performClick();
      CarLink.observer.receiver.onReceive(m, event);
      assertFalse(m.car.shown);
      connected.remove(car);
      CarLink.observer.receiver.onReceive(m, event);
      connected.add(car);
      CarLink.observer.receiver.onReceive(m, event);
      assertTrue(m.car.shown);
      connected.remove(car);
      CarLink.observer.receiver.onReceive(m, event);
      assertFalse(m.car.shown);
      m.carButton.performClick();
      connected.add(car);
      CarLink.observer.receiver.onReceive(m, event);
      connected.clear();
      CarLink.observer.receiver.onReceive(m, event);
      assertTrue(m.car.shown);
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

  void clickItem(int n) {
    AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
    d.getListView().performItemClick(null, n, n);
    idle();
  }

  void plus(Main m, int index) {
    ((ViewGroup) m.adapter.getView(index, null, m.list)).getChildAt(2).performClick();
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
    clickItem(2);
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
    clickItem(2);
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
    assertFalse(FolderEdit.writable(info));
    assertTrue(FolderEdit.writable(info.put("isAppAuthorized", true)));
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
    find(content(d), "Özel renkler").performClick();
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
    m.sources.action.performClick();
    idle();
    AlertDialog sheet = ShadowAlertDialog.getLatestAlertDialog();
    assertEquals(3, sheet.getListView().getCount());
    assertEquals(
        Gravity.BOTTOM, sheet.getWindow().getAttributes().gravity & Gravity.VERTICAL_GRAVITY_MASK);
    sheet.dismiss();
    m.queue.performClick();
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
    m.playing.queue.performClick();
    idle();
    assertEquals(2, m.tab);
    assertFalse(m.playing.dialog.isShowing());
    ((ViewGroup) m.adapter.getView(0, null, m.list)).getChildAt(2).performClick();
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
    render(((ViewGroup) d.findViewById(android.R.id.content)).getChildAt(0), "settings");
    find(content(d), "Özel renkler").performClick();
    AlertDialog editor = ShadowAlertDialog.getLatestAlertDialog();
    EditText color = (EditText) find(content(editor), "#C5A8FF");
    color.setText("#76CBFF");
    render(editor.getWindow().getDecorView(), "colors");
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
}
