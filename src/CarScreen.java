package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.graphics.Color;
import android.text.TextUtils;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

final class CarScreen {
  final Main m;
  LinearLayout screen;
  TextView title, play, exit, previous, next;
  ImageButton shuffle, repeat;
  boolean shown;
  Playing.Cover cover;
  TextView folder;
  static final int MINT = 0xff79ffd0, CARD = 0xff20262b;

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
    v.setBackground(m.round(CARD));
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

  void build() {
    boolean shortScreen = m.getResources().getConfiguration().screenHeightDp < 480;
    screen = new LinearLayout(m);
    screen.setOrientation(LinearLayout.VERTICAL);
    screen.setBackgroundColor(Color.BLACK);
    int pad = m.dp(12);
    Playing.insets(screen, pad);
    if (!m.getSharedPreferences("library", 0).getBoolean("oled", false))
      screen.setBackground(
          new android.graphics.drawable.GradientDrawable(
              android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
              new int[] {0xff102c30, 0xff080d13, Color.BLACK}));
    LinearLayout top = row(shortScreen ? 48 : 58);
    TextView tag = new TextView(m);
    tag.setText(t("  ARABA MODU", "  CAR MODE"));
    tag.setLetterSpacing(.08f);
    tag.setCompoundDrawablesWithIntrinsicBounds(R.drawable.car, 0, 0, 0);
    tag.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(MINT));
    tag.setTextColor(MINT);
    tag.setTextSize(16);
    tag.setTypeface(null, 1);
    tag.setGravity(Gravity.CENTER);
    top.addView(tag, new LinearLayout.LayoutParams(0, -1, 1));
    exit = button(top, t("Çık", "Exit"), 20, 0.65f, this::leave);
    title = new TextView(m);
    title.setTextColor(Color.WHITE);
    title.setTypeface(null, 1);
    title.setGravity(Gravity.CENTER);
    title.setMaxLines(shortScreen ? 1 : 3);
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setAutoSizeTextTypeUniformWithConfiguration(
        22, 42, 2, android.util.TypedValue.COMPLEX_UNIT_SP);
    cover = new Playing.Cover(m);
    if (!shortScreen) {
      screen.addView(cover, new LinearLayout.LayoutParams(-1, 0, 3));
      screen.addView(title, new LinearLayout.LayoutParams(-1, 0, 1));
      folder = new TextView(m);
      folder.setTextSize(17);
      folder.setSingleLine();
      folder.setEllipsize(TextUtils.TruncateAt.END);
      folder.setGravity(Gravity.CENTER);
      folder.setTextColor(MINT);
      screen.addView(folder, -1, m.dp(36));
    } else {
      LinearLayout middle = new LinearLayout(m);
      middle.setGravity(Gravity.CENTER);
      screen.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));
      middle.addView(cover, new LinearLayout.LayoutParams(0, -1, 1));
      middle.addView(title, new LinearLayout.LayoutParams(0, -1, 3));
    }
    LinearLayout controls = row(shortScreen ? 86 : 148);
    previous = button(controls, "|◀", 34, 1, () -> m.command("prev", null));
    previous.setContentDescription(t("Önceki", "Previous"));
    play = button(controls, "▶", 54, 1.5f, () -> m.command("toggle", null));
    play.setTextColor(Color.BLACK);
    android.graphics.drawable.GradientDrawable shape = m.round(MINT);
    shape.setCornerRadius(m.dp(64));
    play.setBackground(shape);
    next = button(controls, "▶|", 34, 1, () -> m.command("next", null));
    next.setContentDescription(t("Sonraki", "Next"));
    LinearLayout modes = row(shortScreen ? 54 : 82);
    shuffle = modeButton(modes, () -> m.shuffle.performClick());
    repeat = modeButton(modes, () -> m.repeat.performClick());
    m.host.addView(screen, -1, -1);
  }

  void mode(ImageButton button, int drawable, boolean on, CharSequence label) {
    button.setImageResource(drawable);
    button.setColorFilter(on ? Color.BLACK : Color.WHITE);
    button.setSelected(on);
    button.setBackground(m.round(on ? MINT : CARD));
    button.setContentDescription(label);
  }

  void refresh() {
    if (!shown) return;
    boolean has = !o.titles.isEmpty();
    String key = o.current.isEmpty() && has ? o.titles.keySet().iterator().next() : o.current;
    title.setText(
        has ? Catalog.title(key) : t("Park halindeyken müzik ekle", "Add music while parked"));
    cover.bind(key);
    if (folder != null) folder.setText(has ? Catalog.folderName(key) : "");
    for (View v : new View[] {previous, play, next, shuffle, repeat}) {
      v.setEnabled(has);
      v.setAlpha(has ? 1f : 0.4f);
    }
    play.setText(Audio.live != null && Audio.live.playing ? "Ⅱ" : "▶");
    play.setContentDescription(m.play.getContentDescription());
    mode(shuffle, R.drawable.shuffle, o.shuffle, m.shuffle.getContentDescription());
    mode(
        repeat,
        o.repeat == 2 ? R.drawable.one : R.drawable.repeat,
        o.repeat != 0,
        m.repeat.getContentDescription());
  }
}
