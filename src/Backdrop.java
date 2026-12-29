package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.util.AtomicFile;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

final class Backdrop {
  static final int PICK = 776, PHOTO = 4;
  static final ExecutorService disk = Executors.newSingleThreadExecutor();
  static Bitmap photo;
  static final int[] artwork = {
    R.drawable.veil0,
    R.drawable.veil1,
    R.drawable.veil2,
    R.drawable.veil3,
    R.drawable.veil4,
    R.drawable.veil5
  };
  static int cacheId;
  static Bitmap cached;

  static Bitmap art(Main m, int id) {
    if (cacheId != id || cached == null) {
      cached = BitmapFactory.decodeResource(m.getResources(), artwork[id - 10]);
      cacheId = id;
    }
    return cached;
  }

  static void pick(Main m) {
    Intent i =
        new Intent(
                android.os.Build.VERSION.SDK_INT >= 33
                    ? android.provider.MediaStore.ACTION_PICK_IMAGES
                    : Intent.ACTION_PICK)
            .setType("image/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    try {
      m.startActivityForResult(i, PICK);
    } catch (ActivityNotFoundException e) {
      m.startActivityForResult(
          new Intent(Intent.ACTION_OPEN_DOCUMENT)
              .addCategory(Intent.CATEGORY_OPENABLE)
              .setType("image/*")
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
          PICK);
    }
  }

  static int generation;

  static int choice() {
    // Existing wallpaper slots 10–15 now resolve to the new local collection.
    int value = prefs.getInt("wall", 0);
    return value >= 0 && value <= 15 ? value : 0;
  }

  static AtomicFile file(Context c) {
    return new AtomicFile(new File(c.getNoBackupFilesDir(), "backdrop.jpg"));
  }

  static final int[][] colors = {
    {0xff25262a, 0xff08090b, 0xff131416},
    {0xff41454b, 0xff101316, 0xff22252a},
    {0xff223855, 0xff0b1221, 0xff25223d},
    {0xff473138, 0xff1a101b, 0xff302536},
    {}, // Keep the existing photo preference at index 4.
    {0xff835066, 0xff57324c, 0xff211620, 0xff633844},
    {0xff3977a4, 0xff2d4776, 0xff101d38, 0xff335a73},
    {0xff367965, 0xff215056, 0xff102426, 0xff38554b},
    {0xff975540, 0xff68373e, 0xff29152a, 0xff723d2c},
    {0xff765296, 0xff443373, 0xff201736, 0xff463768}
  };

  static Drawable sky(int id) {
    GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors[id]);
    if (id < 5) return base;
    GradientDrawable glow = new GradientDrawable();
    glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
    glow.setGradientCenter(.86f, .27f);
    glow.setGradientRadius(260);
    glow.setColors(new int[] {0x2affffff, 0x00ffffff});
    return new LayerDrawable(new Drawable[] {base, glow});
  }

  static void gallery(Main m, String[] names) {
    ScrollView scroll = new ScrollView(m);
    LinearLayout box = new LinearLayout(m);
    box.setOrientation(1);
    scroll.addView(box);
    Sheet panel = new Sheet(m).setTitle(t("Arka plan", "Background"));
    panel.setView(scroll);
    android.app.AlertDialog dialog = panel.create();
    int[][] sections = {{10, 11, 12, 13, 14, 15}, {PHOTO}, {5, 6, 7, 8, 9, 0, 1, 2, 3}, {16}};
    String[] titles = {
      t("3B koleksiyonu", "3D collection"),
      t("Kendi fotoğrafın", "Your photo"),
      t("Renkler ve sade tonlar", "Colors and neutrals"),
      ""
    };
    for (int g = 0; g < sections.length; g++) {
      if (g != 3) {
        TextView header = new TextView(m);
        header.setText(titles[g]);
        header.setTextColor(m.accent);
        header.setTypeface(null, 1);
        header.setPadding(m.dp(8), m.dp(12), 0, m.dp(6));
        box.addView(header);
      }
      LinearLayout line = null;
      int n = 0;
      for (int i : sections[g]) {
        if (n++ % 3 == 0) {
          line = new LinearLayout(m);
          box.addView(line, -1, -2);
        }
        LinearLayout tile = new LinearLayout(m);
        tile.setTag("wall" + i);
        tile.setOrientation(1);
        tile.setSelected(i == choice());
        GradientDrawable bg = m.round(m.panel);
        if (i == choice()) bg.setStroke(m.dp(2), m.accent);
        tile.setBackground(bg);
        tile.setPadding(m.dp(5), m.dp(5), m.dp(5), m.dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(m.dp(3), m.dp(3), m.dp(3), m.dp(3));
        line.addView(tile, lp);
        if (g == 0 || g == 2) {
          ImageView image = new ImageView(m);
          image.setScaleType(ImageView.ScaleType.CENTER_CROP);
          if (g == 0) {
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inSampleSize = 4;
            image.setImageBitmap(
                BitmapFactory.decodeResource(m.getResources(), artwork[i - 10], opt));
          } else image.setBackground(i == 0 ? new ColorDrawable(m.bg) : sky(i));
          tile.addView(image, -1, m.dp(g == 0 ? 94 : 32));
        }
        TextView label = new TextView(m);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(i == choice() ? m.accent : Color.WHITE);
        label.setText((i == choice() ? "✓ " : "") + names[i]);
        label.setTextSize(g == 0 || g == 2 ? 13 : 15);
        label.setMaxLines(2);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.addView(label, -1, m.dp(40));
        tile.setOnClickListener(
            v -> {
              dialog.dismiss();
              if (i == PHOTO) {
                try {
                  pick(m);
                } catch (ActivityNotFoundException ex) {
                  m.shelf.toast(t("Sistem seçici bulunamadı.", "System picker unavailable."));
                }
                return;
              }
              generation++;
              photo = null;
              if (i < 10 || i == 16) cached = null;
              if (i == 16) {
                disk.execute(() -> file(m).delete());
                prefs.edit().remove("wall").remove("visibility").apply();
              } else prefs.edit().putInt("wall", i).apply();
              refresh(m);
            });
      }
    }
    dialog.getWindow().setWindowAnimations(0);
    dialog.show();
    panel.style(dialog);
  }

  static int visibility(int id) {
    return Math.max(
        0, Math.min(100, prefs.getInt("visibility", id == PHOTO || id >= 10 ? 92 : 70)));
  }

  static void paint(Main m, View v) {
    if (prefs.getBoolean("oled", false) && !m.glass && !prefs.getBoolean("custom", false)) {
      v.setBackgroundColor(android.graphics.Color.BLACK);
      return;
    }
    int id = choice();
    if (id == 0 && !m.frost) {
      v.setBackgroundColor(m.bg);
      return;
    }
    Drawable field;
    if (id >= 10 || id == PHOTO && photo != null) {
      field =
          new BitmapDrawable(m.getResources(), id >= 10 ? art(m, id) : photo) {
            final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            final Matrix transform = new Matrix();

            public int getIntrinsicWidth() {
              return -1;
            }

            public int getIntrinsicHeight() {
              return -1;
            }

            protected void onBoundsChange(Rect r) {
              super.onBoundsChange(r);
              Bitmap b = getBitmap();
              float scale =
                  Math.max((float) r.width() / b.getWidth(), (float) r.height() / b.getHeight());
              transform.setScale(scale, scale);
              transform.postTranslate(
                  r.centerX() - b.getWidth() * scale / 2, r.centerY() - b.getHeight() * scale / 2);
            }

            public void draw(Canvas c) {
              p.setAlpha(getAlpha());
              int n = c.save();
              c.clipRect(getBounds());
              c.drawBitmap(getBitmap(), transform, p);
              c.restoreToCount(n);
            }
          };
    } else field = sky(id == PHOTO ? 0 : id);
    field.setAlpha(id == 0 ? 255 : visibility(id) * (id == PHOTO ? 196 : 255) / 100);
    v.setBackground(
        new LayerDrawable(new Drawable[] {new ColorDrawable(id == 0 ? m.bg : Color.BLACK), field}));
  }

  static void refresh(Main m) {
    if (m.isDestroyed()) return;
    paint(m, m.root);
    if (m.options != null && m.options.dialog.isShowing()) m.options.apply();
    if (m.car.screen != null) paint(m, m.car.screen);
  }

  static Bitmap decode(ContentResolver resolver, Uri uri) throws IOException {
    try {
      return ImageDecoder.decodeBitmap(
          ImageDecoder.createSource(resolver, uri),
          (decoder, info, source) -> {
            int w = info.getSize().getWidth(), h = info.getSize().getHeight();
            double ratio = Math.min(1, 1440d / Math.max(w, h));
            decoder.setTargetSize(Math.max(1, (int) (w * ratio)), Math.max(1, (int) (h * ratio)));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
          });
    } catch (IOException | RuntimeException unsupported) {
      // Some document providers expose only a stream, not a seekable descriptor.
      BitmapFactory.Options bounds = new BitmapFactory.Options();
      bounds.inJustDecodeBounds = true;
      try (InputStream stream = resolver.openInputStream(uri)) {
        BitmapFactory.decodeStream(stream, null, bounds);
      }
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw new IOException();
      bounds.inJustDecodeBounds = false;
      bounds.inSampleSize = 1;
      while (Math.max(bounds.outWidth, bounds.outHeight) / (long) bounds.inSampleSize > 1440)
        bounds.inSampleSize *= 2;
      try (InputStream stream = resolver.openInputStream(uri)) {
        Bitmap b = BitmapFactory.decodeStream(stream, null, bounds);
        if (b == null) throw new IOException();
        return b;
      }
    }
  }

  static void load(Main m, Uri uri) {
    if (uri == null && (choice() != PHOTO || photo != null)) return;
    int id = uri == null ? generation : ++generation;
    disk.execute(
        () -> {
          try {
            Bitmap b;
            if (uri == null) {
              try (InputStream in = file(m).openRead()) {
                b = BitmapFactory.decodeStream(in);
              }
            } else {
              Bitmap chosen = decode(m.getContentResolver(), uri);
              m.runOnUiThread(
                  () -> {
                    if (!m.isDestroyed() && !m.isFinishing() && generation == id)
                      new Framing(m, chosen).show();
                  });
              return;
            }
            if (b == null) throw new IOException();
            m.runOnUiThread(
                () -> {
                  if (generation != id) return;
                  photo = b;

                  refresh(m.isDestroyed() && CarLink.visible != null ? CarLink.visible : m);
                });
          } catch (Exception e) {
            m.runOnUiThread(
                () -> {
                  if (!m.isDestroyed() && generation == id)
                    m.shelf.toast(
                        t(
                            "Fotoğraf açılamadı. Başka bir görsel seç.",
                            "Cannot open photo. Choose another image."));
                });
          }
        });
  }

  static void save(Main m, Bitmap src, Matrix transform, int width, int height) {
    int id = ++generation;
    disk.execute(
        () -> {
          try {
            Bitmap b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            new Canvas(b).drawBitmap(src, transform, new Paint(Paint.FILTER_BITMAP_FLAG));
            AtomicFile f = file(m);
            FileOutputStream out = f.startWrite();
            try {
              if (!b.compress(Bitmap.CompressFormat.JPEG, 91, out)) throw new IOException();
              f.finishWrite(out);
            } catch (Exception e) {
              f.failWrite(out);
              throw e;
            }
            m.runOnUiThread(
                () -> {
                  if (generation != id) return;
                  photo = b;
                  cached = null;
                  prefs.edit().putInt("wall", PHOTO).apply();
                  refresh(m.isDestroyed() && CarLink.visible != null ? CarLink.visible : m);
                });
          } catch (Exception ex) {
            m.runOnUiThread(
                () -> {
                  if (!m.isDestroyed())
                    m.shelf.toast(t("Fotoğraf kaydedilemedi.", "Photo could not be saved."));
                });
          }
        });
  }

  static void controls(Options o) {
    Main m = o.m;
    String[] names = {
      t("Tema varsayılanı", "Theme default"),
      t("Grafit", "Graphite"),
      t("Gece", "Midnight"),
      t("Alacakaranlık", "Twilight"),
      t("Fotoğraf seç", "Choose photo"),
      t("Gül incisi", "Rose pearl"),
      t("Gök mavisi", "Sky blue"),
      t("Nane", "Mint"),
      t("Şeftali", "Peach"),
      t("Leylak", "Lilac"),
      t("Füme", "Smoke"),
      t("Bordo", "Burgundy"),
      t("Gece mavisi", "Midnight blue"),
      t("Petrol", "Teal"),
      t("Ametist", "Amethyst"),
      t("Bronz", "Bronze"),
      t("Sıfırla ve yerel kopyayı sil", "Reset and delete local copy")
    };

    o.local(
        t("Arka plan", "Background")
            + "    ·    "
            + (choice() == PHOTO ? t("Fotoğraf", "Photo") : names[choice()]),
        () -> gallery(m, names));
    if (choice() == 0) return;
    String title = t("Görünürlük", "Visibility");
    TextView label = new TextView(m);
    o.body.addView(label);
    label.setTextColor(Color.WHITE);
    SeekBar slider = new SeekBar(m);
    slider.setThumbTintList(android.content.res.ColorStateList.valueOf(m.accent));
    slider.setProgressTintList(android.content.res.ColorStateList.valueOf(m.accent));
    slider.setContentDescription(title);
    slider.setMax(100);
    slider.setProgress(visibility(choice()));
    label.setText(title + "  " + slider.getProgress() + "%");
    slider.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar v) {}

          public void onStopTrackingTouch(SeekBar v) {}

          public void onProgressChanged(SeekBar v, int value, boolean user) {
            label.setText(title + "  " + value + "%");
            prefs.edit().putInt("visibility", value).apply();
            paint(m, o.scroll);
            paint(m, m.root);
            if (m.car.screen != null) paint(m, m.car.screen);
          }
        });
    o.body.addView(slider, -1, m.dp(48));
    if (choice() == PHOTO)
      o.note(
          "Fotoğraf cihazda kalır. Yazılar için koyu katman korunur.",
          "Photo stays on this device. A dark layer keeps text readable.");
  }
}
