package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.util.*;

final class CarLink {
  static final int REQUEST = 303;
  static final String KEY = "carAudioDevice";

  static final class Mode {
    boolean connected, manual, suppressed;

    boolean active() {
      return manual || (connected && !suppressed);
    }

    void link(boolean now) {
      if (!now) suppressed = false;
      connected = now;
    }

    void enter() {
      manual = true;
      suppressed = false;
    }

    void exit() {
      manual = false;
      suppressed = connected;
    }
  }

  static final Mode mode = new Mode();
  static Main visible;
  static CarLink observer;
  final Context context;
  final BluetoothAdapter adapter;
  BluetoothProfile proxy;
  boolean registered, opening;

  CarLink(Context context, BluetoothAdapter adapter) {
    this.context = context;
    this.adapter = adapter;
  }

  static boolean allowed(Context c) {
    return Build.VERSION.SDK_INT < 31
        || c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
            == PackageManager.PERMISSION_GRANTED;
  }

  static BluetoothAdapter adapter(Context c) {
    BluetoothManager manager = c.getSystemService(BluetoothManager.class);
    return manager == null ? null : manager.getAdapter();
  }

  static String selected() {
    return prefs.getString(KEY, "");
  }

  static void notice(Main m, String message, boolean permission) {
    AlertDialog.Builder d =
        new Sheet(m)
            .setTitle("Bluetooth")
            .setMessage(message)
            .setNegativeButton(t("Kapat", "Close"), null);
    if (permission)
      d.setPositiveButton(
          t("Uygulama izinleri", "App permissions"),
          (x, i) -> {
            try {
              m.startActivity(
                  new Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.parse("package:" + m.getPackageName())));
            } catch (ActivityNotFoundException ignored) {
            }
          });
    d.show();
  }

  static void denied(Main m) {
    notice(
        m,
        t(
            "Yakındaki cihazlar izni kapalı. Otomatik geçiş için Bluetooth bağlantı izni gerekir."
                + " Araba modunu elle kullanabilirsin.",
            "Nearby devices permission is off. Automatic switching needs Bluetooth access. Manual"
                + " car mode still works."),
        true);
  }

  static void choose(Main m) {
    BluetoothAdapter a = adapter(m);
    if (a == null) {
      notice(m, t("Bluetooth desteklenmiyor.", "Bluetooth is not supported."), false);
      return;
    }
    if (!allowed(m)) {
      m.requestPermissions(new String[] {Manifest.permission.BLUETOOTH_CONNECT}, REQUEST);
      return;
    }
    try {
      if (!a.isEnabled()) {
        notice(
            m,
            t(
                "Park halindeyken Bluetooth'u aç ve tekrar dene.",
                "Turn on Bluetooth while parked and retry."),
            false);
        return;
      }
      List<BluetoothDevice> devices = new ArrayList<>(a.getBondedDevices());
      if (devices.isEmpty()) {
        notice(
            m,
            t(
                "Önce Android ayarlarından aracını eşleştir.",
                "Pair your car in Android settings first."),
            false);
        return;
      }
      List<String> labels = new ArrayList<>();
      int current = -1;
      for (BluetoothDevice d : devices) {
        String address = d.getAddress();
        if (selected().equals(address)) current = labels.size();
        labels.add(
            (d.getName() == null ? "Bluetooth" : d.getName())
                + "  ·  "
                + address.substring(address.length() - 5));
      }
      new Sheet(m)
          .setTitle(t("Park halindeyken araç seç", "Choose a car while parked"))
          .setSingleChoiceItems(
              labels.toArray(new String[0]),
              current,
              (dialog, index) -> {
                try {
                  select(m, devices.get(index).getAddress());
                  dialog.dismiss();
                } catch (SecurityException e) {
                  denied(m);
                }
              })
          .setNegativeButton(android.R.string.cancel, null)
          .show();
    } catch (SecurityException e) {
      denied(m);
    }
  }

  static void select(Context c, String address) {
    if (!address.equals(selected())) mode.link(false);
    prefs.edit().putString(KEY, address).apply();
    sync(c);
    draw();
  }

  static void draw() {
    if (visible != null) visible.car.display();
  }

  static void sync(Context c) {
    boolean running = visible != null || Audio.live != null;
    if (!running || !prefs.getBoolean("autoCar", true) || selected().isEmpty() || !allowed(c)) {
      if (observer != null) {
        CarLink old = observer;
        observer = null;
        old.close();
      }
      // No observer means our previous connection information is stale.
      // Keep a manual exit suppressed until a real disconnect is observed.
      if (!running) mode.connected = false;
      if (!prefs.getBoolean("autoCar", true) || selected().isEmpty() || !allowed(c))
        mode.link(false);
      draw();
      return;
    }
    if (observer == null) {
      BluetoothAdapter a = adapter(c);
      if (a == null) {
        mode.link(false);
        draw();
        return;
      }
      observer = new CarLink(c.getApplicationContext(), a);
    }
    observer.check();
  }

  final BluetoothProfile.ServiceListener listener =
      new BluetoothProfile.ServiceListener() {
        public void onServiceConnected(int id, BluetoothProfile p) {
          if (observer != CarLink.this) {
            release(p);
            return;
          }
          opening = false;
          proxy = p;
          check();
        }

        public void onServiceDisconnected(int id) {
          if (observer == CarLink.this) {
            mode.link(false);
            draw();
          }
        }
      };
  // Treat broadcasts only as a prompt to query Android's actual media profile.
  final BroadcastReceiver receiver =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          if (observer == CarLink.this) check();
        }
      };

  void check() {
    try {
      if (!registered) {
        IntentFilter f = new IntentFilter(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33)
          context.registerReceiver(receiver, f, Context.RECEIVER_EXPORTED);
        else context.registerReceiver(receiver, f);
        registered = true;
      }
      if (!allowed(context) || !adapter.isEnabled()) {
        mode.link(false);
        draw();
        return;
      }
      if (proxy == null) {
        if (!opening) opening = adapter.getProfileProxy(context, listener, BluetoothProfile.A2DP);
        if (!opening) mode.link(false);
      } else {
        boolean found = false;
        for (BluetoothDevice device : proxy.getConnectedDevices()) {
          if (selected().equals(device.getAddress())
              && device.getBondState() == BluetoothDevice.BOND_BONDED) {
            found = true;
            break;
          }
        }
        mode.link(found);
      }
    } catch (SecurityException | IllegalStateException e) {
      mode.link(false);
    }
    draw();
  }

  void release(BluetoothProfile p) {
    try {
      adapter.closeProfileProxy(BluetoothProfile.A2DP, p);
    } catch (SecurityException ignored) {
    }
  }

  void close() {
    if (registered) context.unregisterReceiver(receiver);
    if (proxy != null) release(proxy);
  }
}
