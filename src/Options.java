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

  Options(Main m) {
    this.m = m;
    dialog = new Dialog(m, android.R.style.Theme_Material_NoActionBar);
    ScrollView scroll = new ScrollView(m);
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
    v.setOnCheckedChangeListener(
        (button, value) -> {
          prefs.edit().putBoolean(key, value).apply();
          if (reload) restart();
        });
  }

  void restart() {
    dialog.dismiss();
    prefs.edit().putBoolean("reopen", true).apply();
    m.recreate();
  }

  void show() {
    action("‹    " + t("Kitaplığa dön", "Back to library"), () -> {});
    heading(t("Görünüm", "Appearance"));
    String[] themes = {
      t("Mor", "Lilac"), t("Nane", "Mint"), "OLED • " + t("Tam siyah", "Pure black")
    };
    int index = prefs.getBoolean("oled", false) ? 2 : mint ? 1 : 0;
    action(
        t("Tema", "Theme") + "    ·    " + themes[index],
        () ->
            new AlertDialog.Builder(m)
                .setTitle(t("Tema", "Theme"))
                .setSingleChoiceItems(
                    themes,
                    index,
                    (d, i) -> {
                      mint = i == 1;
                      prefs.edit().putBoolean("oled", i == 2).apply();
                      save(false);
                      d.dismiss();
                      restart();
                    })
                .show());
    toggle(t("Sık liste", "Compact rows"), "compact", false, true);
    toggle(t("Büyük parça adları", "Large track titles"), "large", false, true);
    action(
        t("Dil    ·    Türkçe", "Language    ·    English"),
        () -> {
          english = !english;
          save(false);
          restart();
        });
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
    heading(t("Güncellemeler", "Updates") + "    ·    v0.2.0");
    toggle(t("Önizleme sürümlerini dahil et", "Include previews"), "preview", true, false);
    action(t("Güncellemeleri kontrol et", "Check for updates"), m.updates::check);
    dialog.show();
  }
}
