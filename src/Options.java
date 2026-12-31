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
    dialog =
        new Dialog(m, android.R.style.Theme_Material_NoActionBar) {
          public void onBackPressed() {
            leave();
          }
        };
    scroll = new ScrollView(m);
    Glass.backdrop(m, scroll);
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

  void note(String tr, String en) {
    TextView v = new TextView(m);
    v.setText(t(tr, en));
    v.setTextSize(14);
    v.setTextColor(m.muted);
    v.setPadding(m.dp(10), m.dp(3), m.dp(8), m.dp(12));
    body.addView(v);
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
          if (key.equals("autoCar")) CarLink.sync(m);
          if (Audio.live != null && (key.equals("autoplay") || key.equals("crossfade")))
            Audio.live.mix.sync();
          if (key.equals("solidGlass")) apply();
          else if (reload) m.render();
        });
  }

  void apply() {
    int y = scroll.getScrollY();
    m.render();
    Glass.backdrop(m, scroll);
    body.removeAllViews();
    populate();
    scroll.post(() -> scroll.scrollTo(0, y));
  }

  void show() {
    populate();
    dialog.getWindow().setWindowAnimations(0);
    dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    dialog.getWindow().setDimAmount(0);
    dialog.setOnDismissListener(d -> m.transition.release(scroll));
    dialog.show();
    m.transition.enter(scroll, 0, m.dp(36), 1, 390);
  }

  void leave() {
    m.transition.exit(scroll, m.dp(36), false, 360, dialog::dismiss);
  }

  void populate() {
    local("‹    " + t("Kitaplığa dön", "Back to library"), this::leave);
    heading(t("Görünüm", "Appearance"));
    String[] themes = {
      t("Mor", "Lilac"),
      t("Nane", "Mint"),
      "OLED • " + t("Tam siyah", "Pure black"),
      t("Glass · Cam", "Glass"),
      t("Özel", "Custom")
    };
    int index =
        m.glass
            ? 3
            : prefs.getBoolean("custom", false)
                ? 4
                : prefs.getBoolean("oled", false) ? 2 : mint ? 1 : 0;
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
                      if (i == 4) {
                        new Palette(this).show();
                        return;
                      }
                      mint = i == 1;
                      prefs
                          .edit()
                          .putBoolean("glass", i == 3)
                          .putBoolean("custom", false)
                          .putBoolean("oled", i == 2)
                          .apply();
                      save(false);
                      apply();
                    })
                .show());
    Backdrop.controls(this);
    String[] speeds = {
      t("Kapalı", "Off"), t("Hızlı", "Fast"), t("Orta", "Medium"), t("Yavaş", "Slow")
    };
    local(
        t("Animasyonlar", "Animations") + "   ·   " + speeds[Motion.speed()],
        () ->
            new Sheet(m)
                .setTitle(t("Animasyonlar", "Animations"))
                .setSingleChoiceItems(
                    speeds,
                    Motion.speed(),
                    (d, i) -> {
                      d.dismiss();
                      prefs.edit().putInt("speed", i).apply();
                      apply();
                    })
                .show());
    if (m.glass) {
      if (!m.frost && !prefs.getBoolean("solidGlass", false))
        note(
            "Sistem kontrastı nedeniyle cam yüzeyler opak.", "System contrast makes Glass opaque.");
      toggle(t("Saydamlığı azalt", "Reduce transparency"), "solidGlass", false, true);
      note("Cam düğmeleri ve panelleri opak yapar.", "Makes Glass buttons and panels opaque.");
    }
    toggle(t("Sık liste", "Compact rows"), "compact", false, true);
    toggle(t("Büyük parça adları", "Large track titles"), "large", false, true);
    note(
        "Sık liste klasör satırını gizler. Büyük adlar başlığı büyütür.",
        "Compact rows hide folder names. Large titles enlarge track names.");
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
    toggle(
        t(
            "Seçili Bluetooth’a bağlanınca araba modunu aç",
            "Open car mode when selected Bluetooth connects"),
        "autoCar",
        true,
        false);
    note(
        "Seçilen aracın medya bağlantısını izler, müziği başlatmaz. Plağı yalnızca park"
            + " halindeyken veya yolcu olarak çevir. Bir tur 60 saniye.",
        "Uses the selected car’s media connection without starting playback. Turn the record"
            + " only when parked or as a passenger. One turn is 60 seconds.");
    if (!CarLink.selected().isEmpty())
      action(t("Seçili cihazı unut", "Forget selected device"), () -> CarLink.select(m, ""));
    heading(t("Oynatma", "Playback"));
    toggle(t("Sonraki parçayı otomatik çal", "Autoplay next track"), "autoplay", true, false);
    toggle(t("Yumuşak geçiş", "Crossfade"), "crossfade", false, false);
    local(
        t("Geçiş süresi", "Fade length") + "  ·  " + Mix.duration() / 1000 + " s",
        () -> {
          LinearLayout box = new LinearLayout(m);
          box.setOrientation(1);
          box.setPadding(m.dp(16), 0, m.dp(16), 0);
          TextView value = new TextView(m);
          value.setTextSize(22);
          value.setGravity(Gravity.CENTER);
          value.setTextColor(m.accent);
          box.addView(value);
          SeekBar slider = new SeekBar(m);
          slider.setMin(1);
          slider.setMax(10);
          slider.setProgress(Mix.duration() / 1000);
          slider.setContentDescription(t("Geçiş süresi, saniye", "Fade length, seconds"));
          android.content.res.ColorStateList color =
              android.content.res.ColorStateList.valueOf(m.accent);
          slider.setThumbTintList(color);
          slider.setProgressTintList(color);
          box.addView(slider, -1, m.dp(54));
          value.setText(slider.getProgress() + " s");
          slider.setOnSeekBarChangeListener(
              new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int n, boolean u) {
                  value.setText(n + " s");
                }

                public void onStartTrackingTouch(SeekBar s) {}

                public void onStopTrackingTouch(SeekBar s) {}
              });
          new Sheet(m)
              .setTitle(t("Geçiş süresi", "Fade length"))
              .setView(box)
              .setNegativeButton(android.R.string.cancel, null)
              .setPositiveButton(
                  t("Kaydet", "Save"),
                  (d, i) -> {
                    prefs.edit().putInt("fadeSeconds", slider.getProgress()).apply();
                    if (Audio.live != null) Audio.live.mix.sync();
                    apply();
                  })
              .show();
        });
    note(
        "Otomatik çalmada iki parçanın sesini üst üste geçirir. Drive’da sıradaki parçayı önceden"
            + " indirir. Kısa veya hazır olmayan parçalarda normal geçiş yapılır.",
        "Overlaps two tracks during autoplay. Drive preloads the next track. Short or unavailable"
            + " tracks switch normally.");
    action(
        t("Sırayı boşalt", "Clear queue") + "    ·    " + o.queue.size(),
        () -> {
          o.queue.clear();
          save(false);
        });
    action(t("Oynatmayı durdur", "Stop playback"), () -> m.stopService(new Intent(m, Audio.class)));
    note(
        "Sırayı boşaltmak müziği kesmez. Durdurmak oynatma hizmetini kapatır.",
        "Clearing the queue keeps playback going. Stop ends the playback service.");
    heading(t("Müzik önbelleği", "Music cache"));
    int cacheLimit = DriveCache.limitMb();
    String cacheLabel = t("Önbellek sınırı", "Cache limit");
    String[] cacheChoices = new String[DriveCache.SIZES.length];
    int checkedCache = 0;
    for (int i = 0; i < DriveCache.SIZES.length; i++) {
      int mb = DriveCache.SIZES[i];
      cacheChoices[i] = mb == 0 ? t("Kapalı", "Off") : mb + " MB";
      if (cacheLimit == mb) checkedCache = i;
    }
    final int selectedCache = checkedCache;
    local(
        cacheLabel + "   ·   " + cacheChoices[selectedCache],
        () ->
            new Sheet(m)
                .setTitle(cacheLabel)
                .setSingleChoiceItems(
                    cacheChoices,
                    selectedCache,
                    (d, i) -> {
                      d.dismiss();
                      DriveCache.setLimit(m, DriveCache.SIZES[i]);
                      apply();
                    })
                .show());
    String used = String.format(java.util.Locale.ROOT, "%.1f MB", DriveCache.bytes(m) / 1000000d);
    local(
        t("Önbelleği temizle", "Clear cache") + "   ·   " + used,
        () ->
            new Sheet(m)
                .setTitle(t("Müzik önbelleğini temizle?", "Clear music cache?"))
                .setMessage(t("Çevrimdışı indirmeler korunur.", "Offline downloads are kept."))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(
                    t("Temizle", "Clear"),
                    (d, i) -> {
                      DriveCache.clear(m);
                      apply();
                    })
                .show());
    note(
        "Yeniden dinlerken Drive’dan tekrar indirmemek için son çalınan şarkılar geçici saklanır."
            + " Sınır dolunca en eski kullanılan parçalar silinir. İndirmelerin etkilenmez.",
        "Recently played Drive tracks are temporarily retained to avoid downloading them again."
            + " Least recently used tracks are removed when full. Offline downloads stay.");
    heading(t("İndirmeler", "Downloads"));
    action(t("Konumu aç", "Open location") + "  ·  " + Storage.label(), () -> Storage.open(m));
    action(t("İndirme konumunu değiştir", "Change download folder"), () -> Storage.choose(m));
    note(
        "Yeni konum sadece sonraki indirmeler içindir. Özel alandaki parçalar uygulamada açılır."
            + " Tüm kayıtlar Listeler → İndirilenler altında.",
        "Only new downloads use this location. Private storage opens in the app. See all copies in"
            + " Lists → Downloads.");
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
    note(
        "Temizleme kayıtları ve özel kopyaları siler. Kaynak dosyalar ve seçtiğin klasördeki"
            + " kopyalar kalır.",
        "Clearing removes entries and private copies. Originals and copies in your chosen folder"
            + " stay.");
    heading(t("Güncellemeler", "Updates") + "    ·    v1.2.1-beta.2");
    int[] periods = {0, 1, 7, 30};
    String[] choices = {
      t("Elle", "Manual"),
      t("Günlük", "Daily"),
      t("Haftalık", "Weekly"),
      t("30 günde bir", "Every 30 days")
    };
    int indexDays = java.util.Arrays.binarySearch(periods, prefs.getInt("checkDays", 0));
    String cadence = t("Kontrol sıklığı", "Check frequency");
    local(
        cadence + "   ·   " + choices[Math.max(0, indexDays)],
        () ->
            new Sheet(m)
                .setTitle(cadence)
                .setSingleChoiceItems(
                    choices,
                    indexDays,
                    (d, i) -> {
                      d.dismiss();
                      prefs.edit().putInt("checkDays", periods[i]).apply();
                      apply();
                    })
                .show());
    note(
        "Süre dolunca açılışta kontrol eder. Kendiliğinden indirmez.",
        "Checks on launch when due. No automatic downloads.");
    toggle(t("Önizleme sürümlerini dahil et", "Include previews"), "preview", true, false);
    note(
        "Önizlemeler henüz test aşamasındaki sürümleri de gösterir.",
        "Previews include releases still being tested.");
    action(t("Güncellemeleri kontrol et", "Check for updates"), m.updates::check);
  }
}
