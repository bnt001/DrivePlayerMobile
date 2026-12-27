package io.github.bnt001.driveplayermobile;

import static org.junit.Assert.*;

import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, application = Library.class, manifest = Config.NONE)
public class Smoke {
  @Test
  public void launch() {
    Main m = Robolectric.buildActivity(Main.class).setup().get();
    assertTrue(m.visible.isEmpty());
    m.empty.performClick();
    assertTrue(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().isShowing());
    Library.o.titles.put("content://test/1", "Tone");
    Library.save(true);
    assertEquals(1, m.visible.size());
    m.tabs[1].performClick();
    assertTrue(m.visible.isEmpty());
    m.tabs[0].performClick();
    m.search.setText("xyz");
    assertTrue(m.visible.isEmpty());
    m.search.setText("tone");
    assertEquals(1, m.visible.size());
    m.play.performClick();
    assertEquals("open", Shadows.shadowOf(m).getNextStartedService().getAction());
  }
}
