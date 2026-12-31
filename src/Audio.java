package io.github.bnt001.driveplayermobile;

import static android.media.session.PlaybackState.*;
import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import android.widget.Toast;

public class Audio extends Service {
  static Audio live;
  boolean dismissed;
  int restoreMs;

  void rememberCarPosition(int ms) {
    prefs.edit().putString("carResumeTrack", o.current).putInt("carResumeMs", ms).apply();
  }

  void forgetCarPosition() {
    prefs.edit().remove("carResumeTrack").remove("carResumeMs").apply();
  }

  final java.util.Map<MediaPlayer, MediaArt> artwork = new java.util.WeakHashMap<>();
  android.graphics.Bitmap placeholder;
  String placeholderId = "";

  android.graphics.Bitmap currentImage(String key) {
    MediaArt data = artwork.get(player);
    return key.equals(o.current) && data != null ? data.image : null;
  }

  public void onTaskRemoved(Intent root) {
    dismissed = true;
    forgetCarPosition();
    clear();
    session.setActive(false);
    session.setCallback(null);
    manager.abandonAudioFocusRequest(focus);
    stopForeground(STOP_FOREGROUND_REMOVE);
    getSystemService(NotificationManager.class).cancel(1);
    stopSelf();
    super.onTaskRemoved(root);
  }

  final Mix mix = new Mix(this);

  boolean accepts(MediaPlayer p) {
    return p == player || p == mix.next;
  }

  volatile MediaPlayer player;
  MediaSession session;
  AudioManager manager;
  AudioFocusRequest focus;
  boolean ready, playing;
  Handler main = new Handler(Looper.getMainLooper());
  BroadcastReceiver noisy =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          pause();
        }
      };

  public IBinder onBind(Intent intent) {
    return null;
  }

  public void onCreate() {
    super.onCreate();
    live = this;
    CarLink.sync(this);
    manager = getSystemService(AudioManager.class);
    focus =
        new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setOnAudioFocusChangeListener(
                change -> {
                  if (change < 0) pause();
                })
            .build();
    if (Build.VERSION.SDK_INT >= 33)
      registerReceiver(
          noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), RECEIVER_NOT_EXPORTED);
    else registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
    getSystemService(NotificationManager.class)
        .createNotificationChannel(new NotificationChannel("audio", "Drive Player", 2));
    session = new MediaSession(this, "Drive Player");
    CarMediaButton.register(this, session);
    session.setCallback(
        new MediaSession.Callback() {
          public void onPlay() {
            resume();
          }

          public void onPause() {
            pause();
          }

          public void onStop() {
            forgetCarPosition();
            stopSelf();
          }

          public void onSkipToNext() {
            step(1, false);
          }

          public void onSkipToPrevious() {
            step(-1, false);
          }

          public void onSeekTo(long ms) {
            seek((int) ms);
          }
        });
    session.setActive(true);
  }

  public int onStartCommand(Intent i, int flags, int id) {
    if (dismissed || i == null) return START_NOT_STICKY;
    String action = i.getAction();
    if ("carResume".equals(action)) {
      if (!CarMediaButton.eligible() || !CarMediaButton.selectedOutput(this)) {
        if (player == null) stopSelf();
        return START_NOT_STICKY;
      }
      if (player == null) restoreMs = prefs.getInt("carResumeMs", 0);
      resume();
      return START_NOT_STICKY;
    }
    restoreMs = 0;
    if ("open".equals(action)) {
      o.current = i.getStringExtra("id");
      o.history.clear();
      o.refill();
      load();
    } else if ("next".equals(action)) step(1, false);
    else if ("prev".equals(action)) step(-1, false);
    else if (playing) pause();
    else resume();
    return START_NOT_STICKY;
  }

  void step(int d, boolean automatic) {
    String id = o.step(d, automatic);
    if (id == null) {
      forgetCarPosition();
      stopSelf();
      return;
    }
    o.current = id;
    load();
  }

  void clear() {
    mix.reset();
    ready = playing = false;
    if (player != null) player.release();
    player = null;
  }

  void load() {
    clear();
    update();
    save(false);
    String id = o.current;
    MediaPlayer p = new MediaPlayer();
    player = p;
    p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
    listen(p);
    fetch(p, id);
  }

  void listen(MediaPlayer p) {
    p.setOnPreparedListener(
        m -> {
          if (m == player) {
            ready = true;
            if (restoreMs > 0 && restoreMs < m.getDuration()) m.seekTo(restoreMs);
            restoreMs = 0;
            resume();
          }
        });
    p.setOnCompletionListener(
        m -> {
          if (m == player) {
            if (mix.promote()) return;
            if (prefs.getBoolean("autoplay", true)) step(1, true);
            else {
              forgetCarPosition();
              stopSelf();
            }
          }
        });
    p.setOnErrorListener(
        (m, a, b) -> {
          failed(m);
          return true;
        });
  }

  void fetch(MediaPlayer p, String id) {
    worker.execute(
        () -> {
          if (!accepts(p)) return;
          java.io.File synced = FolderSync.local(this, id);
          if (synced != null)
            try {
              prepare(
                  p,
                  ParcelFileDescriptor.open(synced, ParcelFileDescriptor.MODE_READ_ONLY),
                  0,
                  synced.length());
              return;
            } catch (java.io.IOException ignored) {
            }
          java.io.File local = Offline.file(this, id);
          if (local != null) {
            try {
              if (local.length() > 0) {
                prepare(
                    p,
                    ParcelFileDescriptor.open(local, ParcelFileDescriptor.MODE_READ_ONLY),
                    0,
                    local.length());
                return;
              }
              prefs.edit().remove(Offline.PREFIX + id).apply();
            } catch (java.io.IOException missing) {
              prefs.edit().remove(Offline.PREFIX + id).apply();
            }
          }
          android.net.Uri stored = Storage.copyUri(id);
          if (stored != null) {
            try (android.content.res.AssetFileDescriptor src =
                getContentResolver().openAssetFileDescriptor(stored, "r")) {
              if (src == null) throw new java.io.IOException();
              android.system.Os.lseek(
                  src.getFileDescriptor(), 0, android.system.OsConstants.SEEK_CUR);
              prepare(
                  p,
                  ParcelFileDescriptor.dup(src.getFileDescriptor()),
                  src.getStartOffset(),
                  src.getLength());
              return;
            } catch (Exception lost) {
              if (p == player)
                main.post(
                    () ->
                        android.widget.Toast.makeText(
                                this,
                                t(
                                    "İndirme konumu açılamadı. Kaynak deneniyor.",
                                    "Download folder unavailable. Trying source."),
                                1)
                            .show());
            }
          }
          if (id.startsWith("drive:")) {
            try {
              Drive.play(this, p, id);
            } catch (Exception ex) {
              main.post(
                  () -> {
                    if (p != player) {
                      mix.failed(p);
                      return;
                    }
                    Toast.makeText(this, Drive.describe(ex), Toast.LENGTH_LONG).show();
                    clear();
                    stopSelf();
                  });
            }
            return;
          }
          try (android.content.res.AssetFileDescriptor fd =
              getContentResolver().openAssetFileDescriptor(Uri.parse(id), "r")) {
            if (fd == null) throw new java.io.IOException();
            // Some cloud providers return a non-seekable pipe. Stage only this track.
            try {
              android.system.Os.lseek(
                  fd.getFileDescriptor(), 0, android.system.OsConstants.SEEK_CUR);
            } catch (android.system.ErrnoException e) {
              java.io.File tmp = java.io.File.createTempFile("track", ".tmp", getCacheDir());
              try (java.io.InputStream in = fd.createInputStream();
                  java.io.FileOutputStream out = new java.io.FileOutputStream(tmp)) {
                byte[] buffer = new byte[65536];
                int count;
                long total = 0;
                while ((count = in.read(buffer)) != -1) {
                  if (!accepts(p)) return;
                  if ((total += count) > 268435456L) throw new java.io.IOException();
                  out.write(buffer, 0, count);
                }
                final ParcelFileDescriptor staged =
                    ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY);
                prepare(p, staged, 0, total);
              } finally {
                tmp.delete();
              }
              return;
            }
            final ParcelFileDescriptor copy = ParcelFileDescriptor.dup(fd.getFileDescriptor());
            long offset = fd.getStartOffset(), length = fd.getLength();
            prepare(p, copy, offset, length);
          } catch (Exception ex) {
            main.post(() -> failed(p));
          }
        });
  }

  void prepare(MediaPlayer p, ParcelFileDescriptor copy, long offset, long length) {
    MediaArt art = accepts(p) ? MediaArt.read(copy, offset, length) : null;
    main.post(
        () -> {
          try (ParcelFileDescriptor f = copy) {
            if (!accepts(p)) return;
            artwork.put(p, art);
            if (length < 0) p.setDataSource(f.getFileDescriptor());
            else p.setDataSource(f.getFileDescriptor(), offset, length);
            p.prepareAsync();
          } catch (Exception ex) {
            failed(p);
          }
        });
  }

  void failed(MediaPlayer p) {
    String failedKey = p == player ? o.current : p == mix.next ? mix.key : null;
    DriveCache.remove(this, Drive.user(), failedKey);
    if (p != player) {
      mix.failed(p);
      return;
    }
    Toast.makeText(
            this,
            o.current.startsWith("drive:")
                ? t(
                    "Drive açılamadı. Ağı kontrol et ve Drive bağlantısını yenile.",
                    "Check network and reconnect Drive.")
                : t("Açılamadı. Dosyayı tekrar seçin.", "Cannot open. Select the file again."),
            1)
        .show();
    clear();
    stopSelf();
  }

  void resume() {
    if (player == null) {
      load();
      return;
    }
    if (!ready || playing) return;
    update();
    if (manager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
      stopSelf();
      return;
    }
    player.start();
    playing = true;
    rememberCarPosition(0);
    mix.sync();
    update();
  }

  void pause() {
    mix.reset();
    if (!ready) {
      stopSelf();
      return;
    }
    if (playing) {
      player.pause();
      rememberCarPosition(player.getCurrentPosition());
      playing = false;
      manager.abandonAudioFocusRequest(focus);
      update();
      stopForeground(STOP_FOREGROUND_DETACH);
    }
  }

  void seek(int ms) {
    if (ready) {
      mix.reset();
      player.setOnSeekCompleteListener(
          p -> {
            if (p == player) mix.sync();
          });
      player.seekTo(ms);
      update();
      if (!playing) stopForeground(STOP_FOREGROUND_DETACH);
    }
  }

  Notification.Action button(String action, int icon, String label) {
    return new Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(this, icon),
            label,
            PendingIntent.getService(
                this,
                0,
                new Intent(this, Audio.class).setAction(action),
                PendingIntent.FLAG_IMMUTABLE))
        .build();
  }

  MediaMetadata metadata() {
    String title = Catalog.title(o.current);
    String folder = Catalog.folderName(o.current);
    MediaArt data = artwork.get(player);
    String artist =
        data != null && data.artist != null && !data.artist.trim().isEmpty() ? data.artist : folder;
    android.graphics.Bitmap image = currentImage(o.current);
    if (image == null) {
      if (placeholder == null || !placeholderId.equals(o.current)) {
        placeholderId = o.current;
        placeholder = MediaArt.fallback(this, o.current);
      }
      image = placeholder;
    }

    return new MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, title)
        .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
        .putString(
            MediaMetadata.METADATA_KEY_ALBUM,
            data != null && data.album != null ? data.album : folder)
        .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, artist)
        .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, image)
        .putLong(MediaMetadata.METADATA_KEY_DURATION, ready ? player.getDuration() : -1)
        .build();
  }

  void update() {
    if (dismissed) return;
    MediaMetadata info = metadata();
    session.setMetadata(info);
    String title = info.getString(MediaMetadata.METADATA_KEY_TITLE),
        artist = info.getString(MediaMetadata.METADATA_KEY_ARTIST),
        folder = Catalog.folderName(o.current);
    android.graphics.Bitmap image = info.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
    session.setPlaybackState(
        new PlaybackState.Builder()
            .setActions(
                ACTION_PLAY
                    | ACTION_PAUSE
                    | ACTION_PLAY_PAUSE
                    | ACTION_SKIP_TO_NEXT
                    | ACTION_SKIP_TO_PREVIOUS
                    | ACTION_SEEK_TO
                    | ACTION_STOP)
            .setState(
                !ready ? STATE_BUFFERING : playing ? STATE_PLAYING : STATE_PAUSED,
                ready ? player.getCurrentPosition() : 0,
                playing ? 1f : 0f)
            .build());
    Notification n =
        new Notification.Builder(this, "audio")
            .setSmallIcon(R.drawable.note)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setLargeIcon(image)
            .setContentText(artist)
            .setSubText(folder)
            .setShowWhen(false)
            .setContentTitle(title)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    new Intent(this, Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE))
            .addAction(button("prev", R.drawable.previous, t("Önceki", "Previous")))
            .addAction(
                button(
                    "toggle",
                    playing ? R.drawable.pause : R.drawable.start,
                    playing ? t("Duraklat", "Pause") : t("Çal", "Play")))
            .addAction(button("next", R.drawable.skip, t("Sonraki", "Next")))
            .setStyle(
                new Notification.MediaStyle()
                    .setMediaSession(session.getSessionToken())
                    .setShowActionsInCompactView(0, 1, 2))
            .build();
    startForeground(1, n);
    if (refresh != null) refresh.run();
  }

  public void onDestroy() {
    live = null;
    CarLink.sync(this);
    clear();
    manager.abandonAudioFocusRequest(focus);
    session.release();
    unregisterReceiver(noisy);
    getSystemService(NotificationManager.class).cancel(1);
    if (refresh != null) refresh.run();
    super.onDestroy();
  }
}
