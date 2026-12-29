package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;

final class Options {
  final Main m;
  final Dialog dialog;
  final LinearLayout body;
  final ScrollView scroll;

  Options(Main m) {
    this.m = m;
    dialog = new Dialog(m, android.R.style.Theme_Material_NoActionBar);
    scroll = new ScrollView(m);
    scroll.setBackgroundColor(m.bg);
    scroll.setFitsSystemWindows(true);
    body = new LinearLayout(m);
    body.setOrientation(LinearLayout.VERTICAL);
    body.setPadding(m.dp(18), m.dp(12), m.dp(18), m.dp(26));
    scroll.addView(body);
    dialog.setContentView(scroll);
  }

  void heading(String name) {
    TextView v = new TextView(m);
    v.setText(name);
    v.setTextSize(16);
    v.setTextColor(m.accent);
    v.setTypeface(null, 1);
    v.setPadding(0, m.dp(20), 0, m.dp(10));
    v.setAccessibilityHeading(true);
    body.addView(v);
  }

  void style(TextView v, String label) {
    v.setText(label);
    v.setTextSize(16);
    v.setTextColor(Color.WHITE);
    v.setGravity(Gravity.CENTER_VERTICAL);
    v.setMinHeight(m.dp(52));
    v.setPadding(m.dp(16), m.dp(10), m.dp(16), m.dp(10));
    v.setBackground(m.round(m.panel));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.bottomMargin = m.dp(4);
    body.addView(v, lp);
  }

  void local(String label, Runnable run) {
    TextView v = new TextView(m);
    style(v, label);
    v.setOnClickListener(x -> run.run());
  }

  void action(String label, Runnable run) {
    TextView v = new TextView(m);
    style(v, label);
    v.setOnClickListener(
        x -> {
          dialog.dismiss();
          run.run();
        });
  }

  void toggle(String label, String key, boolean initial, boolean reload) {
    Switch v = new Switch(m);
    style(v, label);
    v.setSwitchPadding(m.dp(12));
    v.setChecked(prefs.getBoolean(key, initial));
    v.setThumbTintList(
        new android.content.res.ColorStateList(
            new int[][] {{android.R.attr.state_checked}, {}}, new int[] {m.accent, m.muted}));
    v.setTrackTintList(
        android.content.res.ColorStateList.valueOf(Main.tint(m.panel, m.accent, .32f)));
    v.setOnCheckedChangeListener(
        (button, value) -> {
          prefs.edit().putBoolean(key, value).apply();
          if (reload) m.render();
        });
  }

  void apply() {
    int y = scroll.getScrollY();
    m.render();
    scroll.setBackgroundColor(m.bg);
    body.removeAllViews();
    populate();
    scroll.post(() -> scroll.scrollTo(0, y));
  }

  void show() {
    populate();
    dialog.show();
  }

  void populate() {
    action("‹    " + t("Kitaplığa dön", "Back to library"), () -> {});
    heading(t("Görünüm", "Appearance"));
    String[] themes = {
      t("Mor", "Lilac"),
      t("Nane", "Mint"),
      "OLED • " + t("Tam siyah", "Pure black"),
      t("Özel", "Custom")
    };
    int index =
        prefs.getBoolean("custom", false) ? 3 : prefs.getBoolean("oled", false) ? 2 : mint ? 1 : 0;
    local(
        t("Tema", "Theme") + "    ·    " + themes[index],
        () ->
            new Sheet(m)
                .setTitle(t("Tema", "Theme"))
                .setSingleChoiceItems(
                    themes,
                    index,
                    (d, i) -> {
                      d.dismiss();
                      if (i == 3) {
                        new Palette(this).show();
                        return;
                      }
                      mint = i == 1;
                      prefs.edit().putBoolean("custom", false).putBoolean("oled", i == 2).apply();
                      save(false);
                      apply();
                    })
                .show());
    local(t("Özel renkler", "Custom colors"), () -> new Palette(this).show());
    toggle(t("Sık liste", "Compact rows"), "compact", false, true);
    toggle(t("Büyük parça adları", "Large track titles"), "large", false, true);
    local(
        t("Dil    ·    Türkçe", "Language    ·    English"),
        () -> {
          english = !english;
          save(false);
          apply();
        });
    heading(t("Araba modu · Park halinde ayarla", "Car mode · Set up while parked"));
    action(t("Araba modunu aç", "Enter car mode"), () -> m.car.enter());
    action(t("Bluetooth cihazı seç", "Choose Bluetooth device"), () -> CarLink.choose(m));
    if (!CarLink.selected().isEmpty()) {
      String device = CarLink.selected();
      action(
          t("Otomatik geçişi kapat", "Disable automatic mode")
              + " · "
              + device.substring(Math.max(0, device.length() - 5)),
          () -> CarLink.select(m, ""));
    }
    heading(t("Oynatma", "Playback"));
    toggle(t("Sonraki parçayı otomatik çal", "Autoplay next track"), "autoplay", true, false);
    action(
        t("Sırayı boşalt", "Clear queue") + "    ·    " + o.queue.size(),
        () -> {
          o.queue.clear();
          save(false);
        });
    action(t("Oynatmayı durdur", "Stop playback"), () -> m.stopService(new Intent(m, Audio.class)));
    heading(t("Kaynaklar ve gizlilik", "Sources and privacy"));
    action(
        Drive.user().isEmpty()
            ? t("Google Drive bağla", "Connect Google Drive")
            : t("Drive klasörleri", "Drive folders"),
        m.drive::connect);
    if (!Drive.user().isEmpty())
      action(t("Hesabı ayır", "Disconnect") + " · " + Drive.user(), m.drive::disconnect);
    action(t("Kaynak ekle", "Add source"), m::add);
    action(
        t("Kitaplığı temizle", "Clear library") + "    ·    " + o.titles.size(), m::clearLibrary);
    heading(t("Güncellemeler", "Updates") + "    ·    v0.6.0");
    toggle(t("Önizleme sürümlerini dahil et", "Include previews"), "preview", true, false);
    action(t("Güncellemeleri kontrol et", "Check for updates"), m.updates::check);
  }
}
