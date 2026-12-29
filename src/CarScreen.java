package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.graphics.*;
import android.text.TextUtils;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

final class CarScreen {
  final Main m;
  LinearLayout screen;
  TextView title, exit;
  ImageButton play, previous, next;
  ImageButton shuffle, repeat;
  boolean shown;
  Playing.Cover cover;
  TextView folder;

  static double delta(double last, double angle) {
    return Math.atan2(Math.sin(angle - last), Math.cos(angle - last));
  }

  static int target(int start, double radians, int duration) {
    return (int)
        Math.max(0, Math.min(duration - 1L, start + Math.round(radians * 60000 / (2 * Math.PI))));
  }

  // Seek once, on release of a deliberate arc on the vinyl.

  final class Dial extends Playing.Cover {
    final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path circle = new Path();

    double angle, turn;
    int start, total, preview;
    boolean tracking, moved;
    android.media.MediaPlayer owner;

    public boolean onTouchEvent(MotionEvent e) {
      float dx = e.getX() - getWidth() / 2f, dy = e.getY() - getHeight() / 2f;
      float radius = Math.min(getWidth(), getHeight()) * .48f;
      double distance = Math.hypot(dx, dy), now = Math.atan2(dy, dx);
      Audio a = Audio.live;
      if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
        tracking = moved = false;
        if (a == null
            || !a.ready
            || radius < 1
            || distance < radius * .19
            || distance > radius * .88) return false;
        owner = a.player;
        total = owner.getDuration();
        if (total <= 0) return false;
        start = preview = owner.getCurrentPosition();
        turn = 0;
        angle = now;
        tracking = true;
        spin();
        return true;
      }
      if (!tracking) return false;
      if (e.getPointerCount() != 1
          || e.getActionMasked() == MotionEvent.ACTION_CANCEL
          || a == null
          || !a.ready
          || a.player != owner
          || distance < radius * .16
          || distance > radius * 1.13) {
        tracking = moved = false;
        owner = null;
        spin();
        invalidate();
        return true;
      }
      turn += delta(angle, now);
      angle = now;
      if (Math.abs(turn) > .14) moved = true;
      preview = target(start, turn, total);
      if (e.getActionMasked() == MotionEvent.ACTION_UP) {
        if (moved) {
          a.seek(preview);
          setRotation((getRotation() + (float) Math.toDegrees(turn)) % 360);
        }
        tracking = moved = false;
        owner = null;
        spin();
      }
      invalidate();
      return true;
    }

    void cancelScrub() {
      tracking = moved = false;
      owner = null;
      spin();
      invalidate();
    }

    android.animation.ObjectAnimator rotation;

    void spin() {
      boolean run =
          shown
              && CarLink.visible == m
              && m.car == CarScreen.this
              && !tracking
              && Audio.live != null
              && Audio.live.playing
              && Motion.on();
      if (!run && rotation != null) {
        rotation.cancel();
        rotation = null;
      }
      if (run && rotation == null) {
        rotation =
            android.animation.ObjectAnimator.ofFloat(
                this, "rotation", getRotation(), getRotation() + 360);
        rotation.setDuration(Motion.ms(17000));
        rotation.setInterpolator(new android.view.animation.LinearInterpolator());
        rotation.setRepeatCount(-1);
        rotation.start();
      }
    }

    protected void onDetachedFromWindow() {
      if (rotation != null) {
        rotation.cancel();
        rotation = null;
      }
      super.onDetachedFromWindow();
    }

    Dial() {
      super(m);
      theme = m.accent;
      setContentDescription(t("Plak. Park halindeyken çevir.", "Vinyl. Turn only when parked."));
    }

    protected void onDraw(Canvas canvas) {
      float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(x, y) * .96f;
      if (r <= 1) return;
      canvas.save();
      if (tracking) canvas.rotate((float) Math.toDegrees(turn), x, y);
      rim.setStyle(Paint.Style.FILL);
      rim.setColor(m.panel);
      canvas.drawCircle(x, y, r, rim);
      rim.setStrokeWidth(Math.max(1, r * .009f));
      rim.setStrokeCap(Paint.Cap.ROUND);
      canvas.save();
      for (int i = 0; i < 72; i++) {
        rim.setColor(i % 6 == 0 ? m.accent : Main.tint(m.panel, m.accent, .38f));
        canvas.drawLine(x, y - r * .97f, x, y - r * (i % 6 == 0 ? .905f : .935f), rim);
        canvas.rotate(5, x, y);
      }
      canvas.restore();
      rim.setShader(
          new SweepGradient(
              x,
              y,
              new int[] {
                0xff080818,
                0xff2b2648,
                0xff72789d,
                0xff19172c,
                0xff050612,
                0xff19162f,
                0xff534c79,
                0xff14172b,
                0xff080818
              },
              new float[] {0, .09f, .14f, .21f, .43f, .56f, .62f, .74f, 1}));
      canvas.drawCircle(x, y, r * .87f, rim);
      rim.setShader(null);
      rim.setStyle(Paint.Style.STROKE);
      rim.setStrokeWidth(Math.max(1, r * .004f));
      for (int i = 38; i < 87; i++) {
        rim.setColor(i % 7 == 0 ? 0x4bffffff : 0x66110d20);
        canvas.drawCircle(x, y, r * i / 100, rim);
      }
      rim.setStyle(Paint.Style.FILL);
      rim.setColor(m.accent);
      canvas.drawCircle(x, y, r * .368f, rim);
      circle.reset();
      circle.addCircle(x, y, r * .354f, Path.Direction.CW);
      canvas.save();
      canvas.clipPath(circle);
      canvas.scale(.40f, .40f, x, y);
      super.onDraw(canvas);
      canvas.restore();
      rim.setColor(0xff07091c);
      canvas.drawCircle(x, y, r * .055f, rim);
      rim.setColor(0xffc9dbff);
      canvas.drawCircle(x, y, r * .022f, rim);
      canvas.restore();
      if (tracking && moved) {
        canvas.save();
        canvas.rotate(-getRotation(), x, y);
        rim.setColor(0xec090910);
        rim.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(
            x - r * .82f, y - r * .24f, x + r * .82f, y + r * .24f, r * .1f, r * .1f, rim);
        rim.setTextAlign(Paint.Align.CENTER);
        rim.setTypeface(Typeface.DEFAULT_BOLD);
        String timing = Playing.clock(preview) + " / " + Playing.clock(total);
        rim.setColor(Color.WHITE);
        rim.setTextSize(r * .20f);
        if (rim.measureText(timing) > r * 1.52f)
          rim.setTextSize(rim.getTextSize() * r * 1.52f / rim.measureText(timing));
        canvas.drawText(timing, x, y - (rim.ascent() + rim.descent()) / 2, rim);
        rim.setColor(m.accent);
        canvas.drawCircle(
            x + (float) Math.cos(angle + Math.toRadians(getRotation())) * r * .93f,
            y + (float) Math.sin(angle + Math.toRadians(getRotation())) * r * .93f,
            r * .056f,
            rim);
        canvas.restore();
      }
    }
  }

  ImageButton transport(LinearLayout parent, int drawable, float weight, Runnable onClick) {
    ImageButton b = modeButton(parent, onClick);
    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
    lp.weight = weight;
    b.setImageResource(drawable);
    b.setColorFilter(Color.WHITE);
    b.setScaleType(ImageView.ScaleType.FIT_CENTER);
    int pad = m.dp(m.getResources().getConfiguration().screenHeightDp < 480 ? 17 : 22);
    b.setPadding(pad, pad, pad, pad);
    android.graphics.drawable.GradientDrawable tile = m.round(m.panel);
    tile.setCornerRadius(m.dp(30));
    b.setBackground(tile);
    return b;
  }

  CarScreen(Main m) {
    this.m = m;
  }

  void enter() {
    CarLink.mode.enter();
    display();
  }

  void leave() {
    CarLink.mode.exit();
    display();
  }

  void display() {
    boolean active = CarLink.mode.active();
    if (active && screen == null) build();
    if (active != shown) {
      shown = active;
      if (!active && cover != null) ((Dial) cover).cancelScrub();
      if (active) {
        m.playing.close();
        m.search.clearFocus();
        m.getSystemService(InputMethodManager.class)
            .hideSoftInputFromWindow(m.root.getWindowToken(), 0);
        m.handler.removeCallbacks(m.tick);
      }
      m.root.setVisibility(active ? View.GONE : View.VISIBLE);
      if (screen != null) {
        screen.setVisibility(active ? View.VISIBLE : View.GONE);
        if (active) Playing.insets(screen, m.dp(12));
      }
      if (!active && CarLink.visible == m) {
        m.refreshList();
        m.handler.removeCallbacks(m.tick);
        m.tick.run();
      }
    }
    if (active) refresh();
  }

  TextView button(LinearLayout parent, String text, int size, float weight, Runnable click) {
    TextView v = new TextView(m);
    v.setText(text);
    v.setGravity(Gravity.CENTER);
    v.setTextSize(size);
    v.setTextColor(Color.WHITE);
    v.setTypeface(null, 1);
    v.setBackground(m.round(m.panel));
    v.setOnClickListener(x -> click.run());
    v.setAutoSizeTextTypeUniformWithConfiguration(
        14, size, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, weight);
    lp.setMargins(m.dp(4), 0, m.dp(4), 0);
    parent.addView(v, lp);
    return v;
  }

  LinearLayout row(int height) {
    LinearLayout r = new LinearLayout(m);
    r.setGravity(Gravity.CENTER);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, m.dp(height));
    lp.setMargins(0, m.dp(4), 0, m.dp(4));
    screen.addView(r, lp);
    return r;
  }

  ImageButton modeButton(LinearLayout r, Runnable run) {
    ImageButton v = new ImageButton(m);
    v.setOnClickListener(x -> run.run());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
    lp.setMargins(m.dp(4), 0, m.dp(4), 0);
    r.addView(v, lp);
    return v;
  }

  void browse() {
    m.shelf.menu(
        t("Park halindeyken seç", "Browse while parked"),
        java.util.Arrays.asList(
            t("Tüm şarkılar", "All tracks"), t("Klasörler", "Folders"), t("Sıra", "Queue")),
        i -> {
          if (i == 1) {
            java.util.ArrayList<String> keys = new java.util.ArrayList<>(Catalog.folders.keySet());
            m.shelf.menu(
                t("Klasörler", "Folders"),
                new java.util.ArrayList<>(Catalog.folders.values()),
                j ->
                    m.shelf.tracks(Catalog.folders.get(keys.get(j)), Catalog.members(keys.get(j))));
          } else
            m.shelf.tracks(
                t("Müzik", "Music"),
                i == 0
                    ? new java.util.ArrayList<>(o.titles.keySet())
                    : new java.util.ArrayList<>(o.queue));
        });
  }

  void build() {
    boolean shortScreen = m.getResources().getConfiguration().screenHeightDp < 480;
    screen = new LinearLayout(m);
    screen.setOrientation(LinearLayout.VERTICAL);
    screen.setBackgroundColor(m.bg);
    int pad = m.dp(12);
    Playing.insets(screen, pad);
    if (m.frost) Glass.backdrop(m, screen);
    else if (m.bg != Color.BLACK)
      screen.setBackground(
          new android.graphics.drawable.GradientDrawable(
              android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
              new int[] {Main.tint(m.bg, m.accent, .14f), m.bg, m.bg}));
    LinearLayout top = row(shortScreen ? 48 : 58);
    TextView tag = new TextView(m);
    tag.setText(t("  ARAÇ", "  CAR"));
    tag.setLetterSpacing(.08f);
    tag.setCompoundDrawablesWithIntrinsicBounds(R.drawable.car, 0, 0, 0);
    tag.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(m.accent));
    tag.setTextColor(m.accent);
    tag.setTextSize(16);
    tag.setTypeface(null, 1);
    tag.setGravity(Gravity.CENTER);
    top.addView(tag, new LinearLayout.LayoutParams(0, -1, 1));
    button(top, t("♫  Müzik", "♫  Music"), 18, 1.1f, this::browse);
    exit = button(top, t("Çık", "Exit"), 20, 0.65f, this::leave);
    title = new TextView(m);
    title.setTextColor(Color.WHITE);
    title.setTypeface(null, 1);
    title.setGravity(Gravity.CENTER);
    title.setMaxLines(shortScreen ? 1 : 3);
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setAutoSizeTextTypeUniformWithConfiguration(
        22, 42, 2, android.util.TypedValue.COMPLEX_UNIT_SP);
    cover = new Dial();
    if (!shortScreen) {
      screen.addView(cover, new LinearLayout.LayoutParams(-1, 0, 3));
      screen.addView(title, new LinearLayout.LayoutParams(-1, 0, 1));
      folder = new TextView(m);
      folder.setTextSize(17);
      folder.setSingleLine();
      folder.setEllipsize(TextUtils.TruncateAt.END);
      folder.setGravity(Gravity.CENTER);
      folder.setTextColor(m.accent);
      screen.addView(folder, -1, m.dp(36));
    } else {
      LinearLayout middle = new LinearLayout(m);
      middle.setGravity(Gravity.CENTER);
      screen.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));
      middle.addView(cover, new LinearLayout.LayoutParams(0, -1, 1));
      middle.addView(title, new LinearLayout.LayoutParams(0, -1, 3));
    }
    LinearLayout controls = row(shortScreen ? 84 : 120);
    previous = transport(controls, R.drawable.previous, 1, () -> m.command("prev", null));
    previous.setContentDescription(t("Önceki", "Previous"));
    play = transport(controls, R.drawable.start, 1.28f, () -> m.command("toggle", null));
    play.setColorFilter(m.bg);
    android.graphics.drawable.GradientDrawable shape = m.round(m.accent);
    shape.setCornerRadius(m.dp(64));
    play.setBackground(shape);
    next = transport(controls, R.drawable.skip, 1, () -> m.command("next", null));
    next.setContentDescription(t("Sonraki", "Next"));
    LinearLayout modes = row(shortScreen ? 52 : 68);
    shuffle = modeButton(modes, () -> m.shuffle.performClick());
    repeat = modeButton(modes, () -> m.repeat.performClick());
    m.host.addView(screen, -1, -1);
  }

  void mode(ImageButton button, int drawable, boolean on, CharSequence label) {
    button.setImageResource(drawable);
    button.setColorFilter(on ? m.accent : m.muted);
    button.setSelected(on);
    android.graphics.drawable.GradientDrawable tile =
        m.round(on ? Main.tint(m.panel, m.accent, .09f) : m.panel);
    if (on) tile.setStroke(m.dp(2), m.accent);
    button.setBackground(tile);
    button.setContentDescription(label);
  }

  void refresh() {
    if (!shown) return;
    boolean has = !o.titles.isEmpty();
    String key = o.current.isEmpty() && has ? o.titles.keySet().iterator().next() : o.current;
    title.setText(
        has ? Catalog.title(key) : t("Park halindeyken müzik ekle", "Add music while parked"));
    if (!key.equals(cover.key)) ((Dial) cover).cancelScrub();
    cover.bind(key);
    ((Dial) cover).spin();
    if (folder != null) folder.setText(has ? Catalog.folderName(key) : "");
    for (View v : new View[] {previous, play, next, shuffle, repeat}) {
      v.setEnabled(has);
      v.setAlpha(has ? 1f : 0.4f);
    }
    play.setImageResource(
        Audio.live != null && Audio.live.playing ? R.drawable.pause : R.drawable.start);
    play.setContentDescription(m.play.getContentDescription());
    mode(shuffle, R.drawable.shuffle, o.shuffle, m.shuffle.getContentDescription());
    mode(
        repeat,
        o.repeat == 2 ? R.drawable.one : R.drawable.repeat,
        o.repeat != 0,
        m.repeat.getContentDescription());
  }
}
