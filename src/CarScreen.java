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
  CheckBox keep;

  final class ScreenButton extends CheckBox {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] rays = {
      -8, -10, -10, -13, 0, -11, 0, -15, 8, -10, 10, -13, -14, -6, -17, -8, 14, -6, 17, -8, -14, 1,
      -18, 1, 14, 1, 18, 1
    };

    ScreenButton() {
      super(CarScreen.this.m);
      setButtonDrawable(null);
      setBackground(m.round(m.panel));
      setContentDescription(t("Ekranı açık tut", "Keep screen on"));
      setMinHeight(m.dp(48));
      setMinWidth(m.dp(48));
      pen.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
      int state = canvas.save();
      canvas.translate(getWidth() / 2f, getHeight() / 2f + m.dp(2));
      float scale = getResources().getDisplayMetrics().density;
      canvas.scale(scale, scale);
      boolean bright = Color.luminance(m.panel) > .18f;
      pen.setStyle(Paint.Style.STROKE);
      pen.setStrokeWidth(1.8f);
      pen.setColor(bright ? Color.BLACK : Color.WHITE);
      canvas.drawLine(0, 6, 0, 10, pen);
      canvas.drawLine(-5, 10, 5, 10, pen);
      if (isChecked()) {
        canvas.drawLines(rays, pen);
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(Color.WHITE);
        canvas.drawRoundRect(-11, -7, 11, 6, 2.4f, 2.4f, pen);
      }
      pen.setColor(bright ? Color.BLACK : Color.WHITE);
      pen.setStyle(Paint.Style.STROKE);
      canvas.drawRoundRect(-11, -7, 11, 6, 2.4f, 2.4f, pen);
      canvas.restoreToCount(state);
    }
  }

  // Apply to the actual host, including when the car view replaces the full player.
  void applyScreenPolicy() {
    if (screen == null) return;
    Window host = returning == null ? m.getWindow() : returning.dialog.getWindow();
    int flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
    boolean awake = shown && m.foreground && keep.isChecked();
    host.setFlags(awake ? flag : 0, flag);
  }

  private Playing returning;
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
            || distance > radius * .93) return false;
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
      circular = true;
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
      rim.setStrokeWidth(Math.max(1, r * .006f));
      rim.setStrokeCap(Paint.Cap.ROUND);
      canvas.save();
      for (int i = 0; i < 72; i++) {
        rim.setColor(i % 6 == 0 ? m.accent : Main.tint(m.panel, m.accent, .38f));
        canvas.drawLine(x, y - r * .995f, x, y - r * (i % 6 == 0 ? .95f : .972f), rim);
        canvas.rotate(5, x, y);
      }
      canvas.restore();
      rim.setColor(m.accent);
      canvas.drawCircle(x, y, r * .939f, rim);
      circle.reset();
      circle.addCircle(x, y, r * .93f, Path.Direction.CW);
      canvas.save();
      canvas.clipPath(circle);
      canvas.scale(.96f, .96f, x, y);
      super.onDraw(canvas);
      canvas.restore();
      rim.setColor(0x88ffffff);
      canvas.drawCircle(x, y, r * .068f, rim);
      rim.setColor(0xff07091c);
      canvas.drawCircle(x, y, r * .055f, rim);
      rim.setColor(m.bg);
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
      if (active)
        returning = m.playing.dialog != null && m.playing.dialog.isShowing() ? m.playing : null;
      stopTrackMotion();
      m.transition.cancel();
      displayed = "";
      shown = active;
      applyScreenPolicy();
      if (music != null) music.dismiss();
      if (active && m.options != null && m.options.dialog.isShowing()) m.options.dialog.dismiss();
      if (!active && cover != null) ((Dial) cover).cancelScrub();
      if (active) {
        if (returning != null) {
          if (returning.panel != null) returning.panel.dismiss();
          returning.page.animate().cancel();
          returning.page.setTranslationY(0);
          returning.page.setAlpha(1);
          returning.page.setVisibility(View.GONE);
          m.host.removeView(screen);
          returning.stage.addView(screen, -1, -1);
        } else m.playing.close();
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
      View incoming = active ? screen : m.root;
      if (!active && returning != null) {
        Playing player = returning;
        returning = null;
        player.stage.removeView(screen);
        m.host.addView(screen, -1, -1);
        if (player == m.playing
            && player.dialog.isShowing()
            && o.titles.containsKey(o.current)
            && !m.isFinishing()
            && !m.isDestroyed()) {
          player.page.setVisibility(View.VISIBLE);
          incoming = player.page;
        } else player.close();
      }
      m.transition.slide((ViewGroup) incoming, m.dp(6));
      if (incoming != screen && incoming != m.root) m.playing.refresh();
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

  android.app.AlertDialog music;

  void browse() {
    java.util.ArrayList<String> folders = new java.util.ArrayList<>(Catalog.folders.keySet());
    showMusic(
        t("Park halindeyken seç", "Browse while parked"),
        java.util.Arrays.asList(
            t("Tüm şarkılar", "All tracks"), t("Klasörler", "Folders"), t("Sıra", "Queue")),
        null,
        i -> {
          if (i == 1)
            showMusic(
                t("Klasörler", "Folders"),
                new java.util.ArrayList<>(Catalog.folders.values()),
                null,
                j -> songs(Catalog.folders.get(folders.get(j)), Catalog.members(folders.get(j))));
          else
            songs(
                i == 0 ? t("Tüm şarkılar", "All tracks") : t("Sıra", "Queue"),
                new java.util.ArrayList<>(i == 0 ? o.titles.keySet() : o.queue));
        });
  }

  void songs(String name, java.util.List<String> tracks) {
    java.util.ArrayList<String> ids = new java.util.ArrayList<>(),
        labels = new java.util.ArrayList<>();
    for (String id : tracks)
      if (o.titles.containsKey(id)) {
        ids.add(id);
        labels.add(Catalog.title(id));
      }
    showMusic(
        name,
        labels,
        ids,
        i -> {
          if (!m.unavailable(ids.get(i))) m.shelf.play(ids, i);
          else m.shelf.toast(t("Çevrimdışı kullanılamıyor", "Unavailable offline"));
        });
  }

  void showMusic(
      String name,
      java.util.List<String> labels,
      java.util.List<String> ids,
      java.util.function.IntConsumer choose) {
    if (labels.isEmpty()) {
      m.shelf.toast(t("Henüz öğe yok", "Nothing here yet"));
      return;
    }
    boolean home = ids == null && name.equals(t("Park halindeyken seç", "Browse while parked"));
    Sheet panel = new Sheet(m).setTitle(name);
    panel.setAdapter(
        new ArrayAdapter<String>(m, android.R.layout.simple_list_item_1, labels) {
          public View getView(int i, View old, ViewGroup parent) {
            String id = ids == null ? null : ids.get(i);
            LinearLayout row = new LinearLayout(m);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(m.dp(12), m.dp(10), m.dp(12), m.dp(10));
            row.setBackground(
                m.round(
                    id != null && id.equals(o.current)
                        ? Main.tint(m.panel, m.accent, .18f)
                        : m.panel));
            if (id != null) {
              Playing.Cover art = new Playing.Cover(m);
              art.bind(id);
              row.addView(art, m.dp(58), m.dp(58));
            } else {
              ImageView glyph = new ImageView(m);
              glyph.setImageResource(
                  home
                      ? (i == 0
                          ? R.drawable.music_library
                          : i == 1 ? R.drawable.folder : R.drawable.queue)
                      : R.drawable.folder);
              glyph.setColorFilter(m.accent);
              glyph.setBackground(m.round(Main.tint(m.panel, m.accent, .13f)));
              glyph.setPadding(m.dp(12), m.dp(12), m.dp(12), m.dp(12));
              row.addView(glyph, m.dp(52), m.dp(52));
            }
            LinearLayout words = new LinearLayout(m);
            words.setOrientation(1);
            words.setPadding(m.dp(12), 0, m.dp(6), 0);
            row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
            TextView label = new TextView(m);
            label.setText(getItem(i));
            label.setMaxLines(2);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setTextSize(19);
            label.setTypeface(null, 1);
            label.setTextColor(Color.WHITE);
            words.addView(label);
            if (home || id != null) {
              TextView context = new TextView(m);
              context.setTextSize(14);
              context.setTextColor(m.muted);
              context.setSingleLine();
              context.setEllipsize(TextUtils.TruncateAt.END);
              context.setText(
                  home
                      ? String.valueOf(
                          i == 0
                              ? o.titles.size()
                              : i == 1 ? Catalog.folders.size() : o.queue.size())
                      : Catalog.folderName(id));
              words.addView(context);
            }
            TextView mark = new TextView(m);
            mark.setText(id == null ? "›" : id.equals(o.current) ? "●" : "›");
            mark.setTextSize(24);
            mark.setTextColor(m.accent);
            row.addView(mark);
            return row;
          }
        },
        (d, i) -> {
          d.dismiss();
          if (shown) choose.accept(i);
        });
    panel.setNegativeButton(t("Kapat", "Close"), null);
    music = panel.show();
  }

  void build() {
    boolean shortScreen = m.getResources().getConfiguration().screenHeightDp < 480;
    screen = new LinearLayout(m);
    screen.setOrientation(LinearLayout.VERTICAL);
    screen.setBackgroundColor(m.bg);
    int pad = m.dp(12);
    Playing.insets(screen, pad);
    if (m.frost || Backdrop.choice() != 0) Glass.backdrop(m, screen);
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
    keep = new ScreenButton();
    keep.setChecked(prefs.getBoolean("carKeepScreen", true));
    keep.setOnCheckedChangeListener(
        (v, on) -> {
          // There is no stateful button drawable to invalidate our custom canvas.
          v.invalidate();
          prefs.edit().putBoolean("carKeepScreen", on).apply();
          applyScreenPolicy();
        });
    LinearLayout.LayoutParams keepLayout = new LinearLayout.LayoutParams(m.dp(64), -1);
    keepLayout.setMargins(m.dp(4), 0, m.dp(4), 0);
    modes.addView(keep, keepLayout);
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

  android.animation.ValueAnimator trackMotion;
  private String displayed = "";

  void stopTrackMotion() {
    if (trackMotion == null) return;
    trackMotion.cancel();
    trackMotion = null;
    trackFrame(1);
  }

  private void trackFrame(float fraction) {
    float dx = (1 - fraction) * m.dp(6);
    cover.setTranslationX(dx);
    title.setTranslationX(dx);
    if (folder != null) folder.setTranslationX(dx);
  }

  private void trackChanged(String key) {
    if (displayed.equals(key)) return;
    boolean animate =
        !displayed.isEmpty() && !key.isEmpty() && Motion.on() && m.transition.owner == null;
    displayed = key;
    stopTrackMotion();
    if (!animate) return;
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0, 1);
    trackMotion = a;
    a.setDuration(Motion.ms(145));
    a.setInterpolator(new android.view.animation.DecelerateInterpolator());
    a.addUpdateListener(frame -> trackFrame((Float) frame.getAnimatedValue()));
    trackFrame(0);
    a.start();
  }

  void refresh() {
    if (!shown) return;
    boolean has = !o.titles.isEmpty();
    String key = o.current.isEmpty() && has ? o.titles.keySet().iterator().next() : o.current;
    trackChanged(key);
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
