package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.PendingIntent;
import android.content.*;
import android.media.*;
import android.media.session.MediaSession;
import android.os.Build;
import android.view.KeyEvent;

// Android selects the recipient. A Bluetooth connection alone is never a play request.
public final class CarMediaButton extends BroadcastReceiver {
  static void register(Context c, MediaSession session) {
    ComponentName receiver = new ComponentName(c, CarMediaButton.class);
    if (Build.VERSION.SDK_INT >= 31) session.setMediaButtonBroadcastReceiver(receiver);
    else
      session.setMediaButtonReceiver(
          PendingIntent.getBroadcast(
              c,
              0,
              new Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(receiver),
              PendingIntent.FLAG_UPDATE_CURRENT));
  }

  static boolean selectedOutput(Context c) {
    String address = CarLink.selected();
    if (address.isEmpty() || !CarLink.allowed(c)) return false;
    try {
      for (AudioDeviceInfo device :
          c.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS))
        if (device.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
            && address.equalsIgnoreCase(device.getAddress())) return true;
    } catch (SecurityException ignored) {
    }
    return false;
  }

  static boolean eligible() {
    return !o.current.isEmpty()
        && o.titles.containsKey(o.current)
        && o.current.equals(prefs.getString("carResumeTrack", ""));
  }

  static boolean playRequest(Intent i) {
    if (i == null || !Intent.ACTION_MEDIA_BUTTON.equals(i.getAction())) return false;
    KeyEvent key = i.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
    return key != null
        && key.getAction() == KeyEvent.ACTION_DOWN
        && key.getRepeatCount() == 0
        && !key.isCanceled()
        && (key.getKeyCode() == KeyEvent.KEYCODE_MEDIA_PLAY
            || key.getKeyCode() == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
  }

  public void onReceive(Context c, Intent i) {
    if (!playRequest(i) || !eligible() || !selectedOutput(c)) return;
    try {
      c.startForegroundService(new Intent(c, Audio.class).setAction("carResume"));
    } catch (IllegalStateException | SecurityException denied) {
      /* Respect background start limits. */
    }
  }
}
