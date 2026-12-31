package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.media.MediaPlayer;
import java.util.Objects;

// Only the main looper changes players or consumes the queue. One bounded lookahead.
final class Mix implements Runnable {
  final Audio a;
  volatile MediaPlayer next;
  String key;
  boolean prepared, started;
  int span;

  Mix(Audio a) {
    this.a = a;
  }

  static int duration() {
    return Math.max(1, Math.min(10, prefs.getInt("fadeSeconds", 5))) * 1000;
  }

  static float gain(int left, int span) {
    return Math.max(0f, Math.min(1f, 1 - left / (float) span));
  }

  boolean enabled() {
    return prefs.getBoolean("crossfade", false)
        && prefs.getBoolean("autoplay", true)
        && o.repeat != 2;
  }

  void reset() {
    a.main.removeCallbacks(this);
    MediaPlayer p = next;
    next = null;
    key = null;
    if (p != null) p.release();
    if (started && a.player != null)
      try {
        a.player.setVolume(1, 1);
      } catch (RuntimeException ignored) {
      }
    prepared = started = false;
  }

  void sync() {
    if (!a.playing || !a.ready || !enabled()) {
      reset();
      return;
    }
    if (key != null && (!key.equals(o.peek()) || duration() != span)) reset();
    a.main.removeCallbacks(this);
    a.main.post(this);
  }

  void failed(MediaPlayer p) {
    if (p == next) reset();
  }

  public void run() {
    if (!a.playing || !a.ready || !enabled()) {
      reset();
      return;
    }
    try {
      int total = a.player.getDuration(), left = total - a.player.getCurrentPosition();
      if (total <= 0 || left <= 0) return;
      if (next == null) {
        span = duration();
        if (total < span * 2) return;
        if (left > span + 10000) {
          a.main.postDelayed(this, left - span - 10000);
          return;
        }
        if (o.shuffle && o.repeat == 1 && o.bag.isEmpty() && o.queue.isEmpty()) o.refill();
        key = o.peek();
        if (key == null || key.equals(o.current)) {
          key = null;
          return;
        }
        next = new MediaPlayer();
        next.setWakeMode(a, android.os.PowerManager.PARTIAL_WAKE_LOCK);
        next.setOnErrorListener(
            (p, x, y) -> {
              failed(p);
              return true;
            });
        next.setOnCompletionListener(this::failed);
        next.setOnPreparedListener(
            p -> {
              if (p != next) return;
              if (p.getDuration() < span * 2) {
                reset();
                return;
              }
              prepared = true;
              sync();
            });
        a.fetch(next, key);
        return;
      }
      if (!Objects.equals(key, o.peek())) {
        reset();
        return;
      }
      if (!prepared) return;
      if (left > span) {
        a.main.postDelayed(this, left - span);
        return;
      }
      if (!started) {
        if (left < Math.max(400, span / 2)) {
          reset();
          return;
        }
        next.setVolume(0, 0);
        next.start();
        started = true;
      }
      float v = gain(left, span);
      next.setVolume(v, v);
      a.player.setVolume(1 - v, 1 - v);
      a.main.postDelayed(this, 40);
    } catch (RuntimeException unavailable) {
      reset();
    }
  }

  boolean promote() {
    if (!started || !enabled() || !a.playing || !Objects.equals(key, o.peek())) return false;
    MediaPlayer p = next;
    try {
      if (!p.isPlaying()) return false;
      p.setVolume(1, 1);
    } catch (RuntimeException e) {
      return false;
    }
    a.main.removeCallbacks(this);
    next = null;
    key = null;
    started = prepared = false;
    o.current = o.step(1, true);
    MediaPlayer old = a.player;
    a.player = p;
    old.release();
    a.listen(p);
    a.rememberCarPosition(0);
    save(false);
    a.update();
    return true;
  }
}
