package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;
import static org.junit.Assert.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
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
    m.shuffle.performClick();
    m.repeat.performClick();
    assertTrue(m.shuffle.isSelected());
    assertTrue(m.repeat.isSelected());
    render(m.root, "library");
    m.repeat.performClick();
    assertEquals(2, o.repeat);
    m.repeat.performClick();
    assertFalse(m.repeat.isSelected());
    m.settings();
    Dialog d = ShadowDialog.getLatestDialog();
    assertTrue(d.isShowing());
    render(((ViewGroup) d.findViewById(android.R.id.content)).getChildAt(0), "settings");
  }

  void render(View v, String name) throws Exception {
    v.measure(
        View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(1688, View.MeasureSpec.EXACTLY));
    v.layout(0, 0, 780, 1688);
    Bitmap b = Bitmap.createBitmap(780, 1688, Bitmap.Config.ARGB_8888);
    v.draw(new Canvas(b));
    File dir = new File("build/screens");
    dir.mkdirs();
    try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
      b.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
  }
}
