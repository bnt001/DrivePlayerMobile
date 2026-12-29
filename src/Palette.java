package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.core.graphics.ColorUtils;
import java.util.Locale;

final class Palette {
  static final int[] defaults = {0xff14131d, 0xff242130, 0xffc5a8ff};
  static final String[] keys = {"background", "surface", "accent"};
  static final int[][] colors = {
    {0xff000000, 0xff14131d, 0xff071e2b, 0xff0c2219, 0xff2a1020, 0xff241908},
    {0xff151515, 0xff242130, 0xff103149, 0xff123a30, 0xff401734, 0xff3b2c1b},
    {0xffffffff, 0xffc5a8ff, 0xff76cbff, 0xff6de8c3, 0xffff99bc, 0xffffcc73}
  };
  final Options options;
  final Main m;
  final EditText[] fields = new EditText[3];
  final int[] values = saved();
  final String[] names = {
    t("Arka plan", "Background"), t("Kartlar", "Cards"), t("Vurgu", "Accent")
  };
  TextView sample, error;
  FrameLayout preview;
  AlertDialog dialog;

  Palette(Options options) {
    this.options = options;
    m = options.m;
  }

  static int[] saved() {
    int[] result = defaults.clone();
    for (int i = 0; i < 3; i++) result[i] = prefs.getInt(keys[i], defaults[i]);
    return result;
  }

  static String hex(int c) {
    return String.format(Locale.ROOT, "#%06X", c & 0xffffff);
  }

  static boolean readable(int[] c) {
    for (int i = 0; i < 2; i++)
      if (ColorUtils.calculateContrast(c[2], c[i]) < 4.5
          || ColorUtils.calculateContrast(0xffbdb8cf, c[i]) < 4.5) return false;
    return true;
  }

  void update() {
    for (int i = 0; i < 3; i++) {
      String text = fields[i].getText().toString().trim();
      if (!text.matches("#?[0-9a-fA-F]{6}")) {
        error.setText(names[i] + " • #RRGGBB");
        dialog.getButton(-1).setEnabled(false);
        return;
      }
      values[i] = Color.parseColor(text.startsWith("#") ? text : "#" + text);
    }
    preview.setBackgroundColor(values[0]);
    sample.setBackground(m.round(values[1]));
    sample.setTextColor(values[2]);
    boolean ok = readable(values);
    error.setText(
        ok
            ? ""
            : t(
                "Kart ve arka planı koyulaştır veya vurguyu aç. En az 4,5:1 kontrast gerekli.",
                "Darken the background and cards or lighten the accent. Minimum contrast 4.5:1."));
    dialog.getButton(-1).setEnabled(ok);
  }

  void show() {
    ScrollView scroll = new ScrollView(m);
    LinearLayout body = new LinearLayout(m);
    body.setOrientation(LinearLayout.VERTICAL);
    int pad = m.dp(16);
    body.setPadding(pad, pad, pad, 0);
    scroll.addView(body);
    preview = new FrameLayout(m);
    preview.setPadding(pad, pad, pad, pad);
    sample = new TextView(m);
    sample.setText("  ▶    Drive Player      ♡");
    sample.setGravity(Gravity.CENTER_VERTICAL);
    sample.setTextSize(18);
    preview.addView(sample, -1, m.dp(54));
    body.addView(preview);
    for (int i = 0; i < 3; i++) {
      LinearLayout line = new LinearLayout(m);
      line.setGravity(Gravity.CENTER_VERTICAL);
      TextView label = new TextView(m);
      label.setText(names[i]);
      label.setId(View.generateViewId());
      line.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
      EditText field = fields[i] = new EditText(m);
      field.setId(View.generateViewId());
      label.setLabelFor(field.getId());
      field.setSingleLine();
      field.setText(hex(values[i]));
      field.setHint("#RRGGBB");
      field.setTextSize(16);
      field.setMinHeight(m.dp(48));
      line.addView(field, new LinearLayout.LayoutParams(0, -2, 1));
      body.addView(line);
      LinearLayout swatches = new LinearLayout(m);
      body.addView(swatches);
      for (int color : colors[i]) {
        View chip = new View(m);
        chip.setContentDescription(names[i] + " " + hex(color));
        chip.setFocusable(true);
        chip.setBackground(m.round(color));
        chip.setOnClickListener(v -> field.setText(hex(color)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, m.dp(48), 1);
        lp.setMargins(m.dp(2), 0, m.dp(2), 0);
        swatches.addView(chip, lp);
      }
    }
    error = new TextView(m);
    error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    body.addView(error);
    dialog =
        new Sheet(m)
            .setTitle(t("Özel renkler", "Custom colors"))
            .setView(scroll)
            .setPositiveButton(
                t("Kaydet", "Save"),
                (d, i) -> {
                  android.content.SharedPreferences.Editor e =
                      prefs.edit().putBoolean("glass", false).putBoolean("custom", true);
                  for (int j = 0; j < 3; j++) e.putInt(keys[j], values[j]);
                  e.apply();
                  options.apply();
                })
            .setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(t("Sıfırla", "Reset"), null)
            .show();
    dialog
        .getButton(-3)
        .setOnClickListener(
            v -> {
              for (int i = 0; i < 3; i++) fields[i].setText(hex(defaults[i]));
            });
    for (EditText field : fields)
      field.addTextChangedListener(
          new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

            public void onTextChanged(CharSequence s, int a, int b, int c) {}

            public void afterTextChanged(Editable s) {
              update();
            }
          });
    update();
  }
}
