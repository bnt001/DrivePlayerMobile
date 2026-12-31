package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

final class Playing {
  final Main m;
  Dialog dialog;
  LinearLayout page;
  FrameLayout stage;
  Cover art;
  TextView title, folder, time;
  ImageButton download;
  ImageButton toggle;
  SeekBar position;
  ImageButton shuffle, repeat, queue;
  String shown = "";

  Playing(Main m) {
    this.m = m;
  }

  static void insets(View v, int base) {
    v.setPadding(base, base, base, base);
    if (Build.VERSION.SDK_INT >= 30) {
      v.setOnApplyWindowInsetsListener(
          (view, i) -> {
            Insets a =
                i.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout()
                        | WindowInsets.Type.mandatorySystemGestures());
            view.setPadding(a.left + base, a.top + base, a.right + base, a.bottom + base);
            return i;
          });
      v.post(
          () -> {
            WindowInsets i = v.getRootWindowInsets();
            if (i != null) v.dispatchApplyWindowInsets(i);
            v.requestApplyInsets();
          });
    } else v.setFitsSystemWindows(true);
  }

  static void reveal(View v) {
    if (!Motion.on()) return;
    v.animate().cancel();
    v.setAlpha(.25f);
    v.setTranslationY(14 * v.getResources().getDisplayMetrics().density);
    v.animate().alpha(1).translationY(0).setDuration(Motion.ms(175)).start();
  }

  static class Cover extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    String key = "";
    Bitmap bitmap;
    private int binding;
    int theme;
    boolean circular;

    Cover(Context c) {
      super(c);
    }

    void bind(String id) {
      Bitmap active = Audio.live == null ? null : Audio.live.currentImage(id);
      if (active != null) {
        if (bitmap != active || !key.equals(id)) {
          binding++;
          key = id;
          bitmap = active;
          invalidate();
        }
        return;
      }
      if (key.equals(id)) return;
      int request = ++binding;
      key = id;
      bitmap = null;
      invalidate();
      if (id.isEmpty() || id.startsWith("demo:")) return;
      Context app = getContext().getApplicationContext();
      worker.execute(
          () -> {
            File saved = FolderSync.local(app, id);
            if (saved == null) saved = Offline.file(app, id);
            Uri external = Storage.copyUri(id);
            if (id.startsWith("drive:") && saved == null && external == null) return;
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
              if (saved != null) r.setDataSource(saved.getAbsolutePath());
              else if (external != null) r.setDataSource(app, external);
              else if (id.startsWith("content:")
                  && "com.android.externalstorage.documents".equals(Uri.parse(id).getAuthority()))
                r.setDataSource(app, Uri.parse(id));
              else return;
              byte[] bytes = r.getEmbeddedPicture();
              if (bytes == null || bytes.length > 4194304) return;
              BitmapFactory.Options opt = new BitmapFactory.Options();
              opt.inJustDecodeBounds = true;
              BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opt);
              int edge = Math.max(opt.outWidth, opt.outHeight);
              if (edge <= 0 || edge > 16000) return;
              opt.inJustDecodeBounds = false;
              opt.inSampleSize = 1;
              while (edge / opt.inSampleSize > 640) opt.inSampleSize *= 2;
              Bitmap b = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opt);
              if (b != null)
                new Handler(Looper.getMainLooper())
                    .post(
                        () -> {
                          if (request == binding && key.equals(id) && isAttachedToWindow()) {
                            bitmap = b;
                            invalidate();
                          }
                        });
            } catch (Exception ignored) {
            } finally {
              try {
                r.release();
              } catch (Exception ignored) {
              }
            }
          });
    }

    protected void onDraw(Canvas c) {
      float s = Math.min(getWidth(), getHeight()) * .94f;
      if (s < 1) return;
      c.save();
      c.translate((getWidth() - s) / 2, (getHeight() - s) / 2);
      c.scale(s / 400, s / 400);
      Path clip = new Path();
      if (circular) clip.addCircle(200, 200, 200, Path.Direction.CW);
      else clip.addRoundRect(0, 0, 400, 400, 32, 32, Path.Direction.CW);
      c.clipPath(clip);
      if (bitmap != null) {
        int w = bitmap.getWidth(), h = bitmap.getHeight(), side = Math.min(w, h);
        c.drawBitmap(
            bitmap,
            new Rect((w - side) / 2, (h - side) / 2, (w + side) / 2, (h + side) / 2),
            new RectF(0, 0, 400, 400),
            p);
      } else {
        int base = Math.floorMod(key.hashCode(), 110) + 150;
        int a = Color.HSVToColor(new float[] {base, .64f, .95f}),
            b = Color.HSVToColor(new float[] {base + 56, .7f, .65f});
        if (getContext() instanceof Main && ((Main) getContext()).frost) {
          a = 0xff99999d;
          b = 0xff414145;
        } else if (theme != 0) {
          a = theme;
          b = Main.tint(0xff09091a, theme, .33f);
        }
        p.setShader(
            new LinearGradient(
                0, 0, 400, 380, new int[] {a, b, 0xff100d25}, null, Shader.TileMode.CLAMP));
        c.drawPaint(p);
        p.setShader(null);
        if (circular) {
          p.setStyle(Paint.Style.STROKE);
          p.setStrokeWidth(1.6f);
          for (int i = 66; i < 200; i += 4) {
            p.setColor(i % 12 == 2 ? 0x55ffffff : 0x55160d33);
            c.drawCircle(200, 200, i, p);
          }
          p.setStyle(Paint.Style.FILL);
          p.setColor(0xef171531);
          c.drawCircle(200, 200, 62, p);
          p.setColor(a);
          c.drawCircle(200, 200, 31, p);
          p.setColor(0xff121226);
          c.drawCircle(200, 200, 13, p);
          c.restore();
          return;
        }
        p.setColor(0x990c102b);
        c.drawCircle(271, 163, 193, p);
        p.setStyle(Paint.Style.STROKE);
        for (int i = 68; i < 192; i += 5) {
          p.setStrokeWidth(1.3f);
          p.setColor(i % 2 == 0 ? 0x35ffffff : 0x15ffffff);
          c.drawCircle(271, 163, i, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(a);
        c.drawCircle(271, 163, 63, p);
        p.setColor(0xff16162a);
        c.drawCircle(271, 163, 11, p);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(15);
        p.setLetterSpacing(.15f);
        if (theme == 0) c.drawText("DRIVE  /  PLAYER", 23, 41, p);
        for (int i = 0; i < 42; i++) {
          float h = 6 + Math.abs((float) Math.sin(i * .54 + base)) * 32;
          float x = 25 + i * 8.5f;
          c.drawRoundRect(x, 337 - h, x + 4, 337 + h, 2, 2, p);
        }
      }
      c.restore();
    }
  }

  TextView text(LinearLayout layout, String s, int size, int height, Runnable action) {
    TextView v = new TextView(m);
    v.setText(s);
    v.setTextSize(size);
    v.setGravity(Gravity.CENTER);
    v.setTextColor(Color.WHITE);
    v.setTypeface(null, 1);
    v.setMaxLines(1);
    v.setEllipsize(TextUtils.TruncateAt.END);
    if (action != null) v.setOnClickListener(x -> action.run());
    if (layout.getOrientation() == LinearLayout.HORIZONTAL)
      layout.addView(v, new LinearLayout.LayoutParams(0, m.dp(height), 1));
    else layout.addView(v, -1, m.dp(height));
    return v;
  }

  static boolean dismissGesture(float dx, float dy, long millis, int threshold) {
    return millis > 0
        && millis <= 550
        && dy > threshold
        && dy > Math.abs(dx) * 1.65f
        && dy * 1000f / millis >= threshold * 3;
  }

  boolean interactive(View v, int x, int y) {
    Rect rect = new Rect();
    if (!v.getGlobalVisibleRect(rect) || !rect.contains(x, y)) return false;
    if (v.isClickable() || v instanceof SeekBar || v instanceof ScrollView) return true;
    if (v instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) v;
      for (int i = 0; i < group.getChildCount(); i++)
        if (interactive(group.getChildAt(i), x, y)) return true;
    }
    return false;
  }

  void open() {
    if (o.current.isEmpty() || !o.titles.containsKey(o.current) || m.car.shown) return;
    if (dialog != null && dialog.isShowing()) return;
    shown = "";
    dialog =
        new Dialog(m, android.R.style.Theme_Material_NoActionBar) {
          float x, y;
          boolean eligible;

          @Override
          public void cancel() {
            if (m.car.shown && stage.indexOfChild(m.car.screen) >= 0) m.car.leave();
            else super.cancel();
          }

          @Override
          public boolean dispatchTouchEvent(MotionEvent event) {
            if (m.car.shown) return super.dispatchTouchEvent(event);
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
              x = event.getX();
              y = event.getY();
              eligible = !interactive(page, (int) x, (int) y);
            }
            if (event.getPointerCount() > 1
                || action == MotionEvent.ACTION_CANCEL
                || Math.abs(event.getX() - x) > m.dp(70)) eligible = false;
            float dy = event.getY() - y;
            if (eligible
                && action == MotionEvent.ACTION_MOVE
                && dy > m.dp(10)
                && dy > Math.abs(event.getX() - x) * 1.4
                && Motion.on()) {
              m.transition.release(page);
              page.animate().cancel();
              page.setAlpha(1);
              page.setTranslationY(dy);
              return true;
            }
            if (eligible
                && action == MotionEvent.ACTION_UP
                && (dy > page.getHeight() * .32f && dy > m.dp(100)
                    || dismissGesture(
                        event.getX() - x,
                        event.getY() - y,
                        event.getEventTime() - event.getDownTime(),
                        m.dp(74)))) {
              eligible = false;
              if (Motion.on()) {
                page.setPivotY(0);
                m.transition.exit(
                    page,
                    Math.max(page.getTranslationY(), page.getHeight() - m.mini.getHeight()),
                    true,
                    300,
                    this::dismiss);
              } else dismiss();
              return true;
            }
            if ((action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP)
                && page.getTranslationY() > 0)
              page.animate()
                  .translationY(0)
                  .alpha(1)
                  .setDuration(Motion.on() ? Motion.ms(140) : 0)
                  .start();
            boolean result = super.dispatchTouchEvent(event);
            return result || eligible;
          }
        };
    boolean landscape =
        m.getResources().getConfiguration().screenWidthDp
            > m.getResources().getConfiguration().screenHeightDp;
    page = new LinearLayout(m);
    page.setOrientation(landscape ? 0 : 1);
    Glass.backdrop(m, page);
    int widthDp = m.getResources().getConfiguration().screenWidthDp;
    int side =
        m.dp(
            Math.min(220, Math.round(widthDp * .56f))
                + (!landscape && m.getResources().getConfiguration().screenHeightDp >= 660
                    ? 10
                    : 0));
    art =
        new Cover(m) {
          protected void onMeasure(int width, int height) {
            int edge =
                Math.min(side, Math.min(MeasureSpec.getSize(width), MeasureSpec.getSize(height)));
            setMeasuredDimension(edge, edge);
          }
        };
    FrameLayout slot = new FrameLayout(m);
    slot.addView(art, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
    page.addView(slot, new LinearLayout.LayoutParams(landscape ? 0 : -1, landscape ? -1 : 0, 1));
    LinearLayout column = new LinearLayout(m);
    column.setOrientation(1);
    column.setGravity(Gravity.CENTER);
    if (landscape) {
      ScrollView scroll = new ScrollView(m);
      scroll.setFillViewport(true);
      scroll.addView(column);
      page.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1.3f));
    } else {
      LinearLayout.LayoutParams dock = new LinearLayout.LayoutParams(-1, -2);
      int width = m.getResources().getConfiguration().screenWidthDp;
      dock.leftMargin = dock.rightMargin = m.dp(width < 340 ? 8 : 12);
      int height = m.getResources().getConfiguration().screenHeightDp;
      dock.bottomMargin = m.dp(height <= 620 ? 16 : height <= 660 ? 30 : 32);
      page.addView(column, dock);
    }
    LinearLayout head = new LinearLayout(m);
    text(head, t("Küçült", "Minimize"), 15, 48, () -> dialog.dismiss()).setTextColor(m.accent);
    text(head, t("Listeye ekle", "Add to list"), 15, 48, () -> m.shelf.addTo(o.current));
    if (m.frost) {
      head.setBackground(new Glass(m, false));
      if (!landscape) {
        column.setBackground(new Glass(m, true));
        column.setPadding(m.dp(6), 0, m.dp(6), m.dp(6));
      }
    }
    if (!m.frost && (Backdrop.choice() == Backdrop.PHOTO || Backdrop.choice() >= 10)) {
      head.setBackground(m.round(m.panel));
      column.setBackground(m.round(m.bg));
      column.setPadding(m.dp(6), 0, m.dp(6), m.dp(6));
    }
    if (landscape) column.addView(head, -1, -2);
    else {
      page.addView(head, 0, new LinearLayout.LayoutParams(-1, -2));
      int pad = m.dp(m.getResources().getConfiguration().screenWidthDp < 340 ? 9 : 12);
      column.setPadding(
          pad,
          m.dp(m.getResources().getConfiguration().screenHeightDp < 580 ? 7 : 12),
          pad,
          m.dp(14));
    }
    title = text(column, "", 23, landscape ? 50 : 32, null);
    title.setSingleLine();
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setAutoSizeTextTypeUniformWithConfiguration(
        20, 24, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    folder =
        text(
            column,
            "",
            15,
            48,
            () -> {
              dialog.dismiss();
              m.shelf.go(o.current);
            });
    folder.setTextColor(m.accent);
    folder.setTypeface(null, 0);
    if (!landscape) {
      title.setIncludeFontPadding(false);
      title.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
      folder.setIncludeFontPadding(false);
      folder.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
      // Extend the hit box upward into the non-interactive title, never into the slider.
      int extra = Math.min(m.dp(18), Math.max(0, m.dp(33) - Math.round(folder.getTextSize())));
      ((LinearLayout.LayoutParams) folder.getLayoutParams()).topMargin = -extra;
      folder.setPadding(0, m.dp(5) + extra, 0, 0);
    }
    position = new SeekBar(m);
    position.setProgressTintList(android.content.res.ColorStateList.valueOf(m.accent));
    position.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar s) {}

          public void onProgressChanged(SeekBar s, int n, boolean user) {}

          public void onStopTrackingTouch(SeekBar s) {
            if (Audio.live != null && Audio.live.ready) Audio.live.seek(s.getProgress());
          }
        });
    LinearLayout timeline = new LinearLayout(m);
    timeline.setGravity(Gravity.CENTER_VERTICAL);
    timeline.addView(position, new LinearLayout.LayoutParams(0, m.dp(48), 1));
    time = text(timeline, "", 12, 48, null);
    time.setLayoutParams(new LinearLayout.LayoutParams(m.dp(100), m.dp(48)));
    column.addView(timeline, -1, m.dp(48));
    time.setTextColor(m.muted);
    if (!landscape) {
      position.setPadding(position.getPaddingLeft(), 0, position.getPaddingRight(), m.dp(12));
      time.setPadding(0, 0, 0, m.dp(12));
    }
    LinearLayout buttons = new LinearLayout(m);
    buttons.setGravity(Gravity.CENTER_VERTICAL);
    column.addView(buttons, -1, -2);
    buttons.setGravity(Gravity.CENTER);
    ImageButton prev = m.transport(buttons, R.drawable.previous, t("Önceki", "Previous"), "prev");
    buttons.addView(new View(m), new LinearLayout.LayoutParams(0, 1, 1));
    toggle = m.icon(buttons, 0);
    toggle.setImageResource(R.drawable.start);
    toggle.setColorFilter(m.bg);
    toggle.setBackground(m.round(m.accent));
    toggle.setOnClickListener(v -> m.command("toggle", null));

    buttons.addView(new View(m), new LinearLayout.LayoutParams(0, 1, 1));
    ImageButton next = m.transport(buttons, R.drawable.skip, t("Sonraki", "Next"), "next");
    for (ImageButton control : new ImageButton[] {prev, toggle, next})
      control.getLayoutParams().width = control.getLayoutParams().height = m.dp(56);
    buttons.setPadding(
        m.dp(12),
        0,
        m.dp(12),
        m.dp(!landscape && m.getResources().getConfiguration().screenHeightDp < 580 ? 2 : 6));
    if (!landscape) {
      int reclaimed = -((LinearLayout.LayoutParams) folder.getLayoutParams()).topMargin;
      buttons.setPadding(
          buttons.getPaddingLeft(),
          0,
          buttons.getPaddingRight(),
          buttons.getPaddingBottom() + reclaimed);
    }
    LinearLayout actions = new LinearLayout(m);
    actions.setGravity(Gravity.CENTER_VERTICAL);
    column.addView(actions, -1, -2);
    shuffle = m.icon(actions, 1);
    shuffle.setOnClickListener(v -> m.shuffle.performClick());
    queue = m.icon(actions, 1);
    queue.setOnClickListener(v -> showQueue());
    ImageButton car = m.icon(actions, 1);
    m.mode(car, R.drawable.car, false, t("Araba modu", "Car mode"));
    car.setOnClickListener(v -> m.car.enter());
    repeat = m.icon(actions, 1);
    repeat.setOnClickListener(v -> m.repeat.performClick());
    download = m.icon(actions, 1);
    download.setOnClickListener(v -> m.shelf.download(o.current));
    m.search.clearFocus();
    m.getSystemService(android.view.inputmethod.InputMethodManager.class)
        .hideSoftInputFromWindow(m.root.getWindowToken(), 0);
    dialog
        .getWindow()
        .setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    stage = new FrameLayout(m);
    stage.addView(page, -1, -1);
    dialog.setContentView(stage);
    dialog.getWindow().setWindowAnimations(0);
    dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    dialog.getWindow().setDimAmount(0);
    dialog.show();
    insets(page, m.dp(10));
    refresh();
    View opened = page;
    dialog.setOnDismissListener(
        d -> {
          // A rapid return from car mode may already be displaying this page again.
          if (!d.equals(dialog) || !dialog.isShowing()) m.transition.release(opened);
        });
    m.transition.enter(page, 0, m.dp(32), 1, 380);
  }

  AlertDialog panel;
  BaseAdapter rows;

  void showQueue() {
    if (panel != null && panel.isShowing() || dialog == null || !dialog.isShowing()) return;
    m.transition.release(page);
    page.animate().cancel();
    page.setTranslationY(0);
    page.setAlpha(1);
    page.setScaleX(1);
    page.setScaleY(1);
    Sheet sheet = new Sheet(m).setTitle(t("Çalma sırası", "Play queue"));
    rows =
        new BaseAdapter() {
          public int getCount() {
            return 1 + o.queue.size();
          }

          public String getItem(int i) {
            return i == 0 ? o.current : o.queue.get(i - 1);
          }

          public long getItemId(int i) {
            return i;
          }

          public View getView(int i, View unused, ViewGroup parent) {
            String id = getItem(i);
            LinearLayout row = new LinearLayout(m);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(m.dp(12), m.dp(6), m.dp(6), m.dp(6));
            row.setBackground(m.round(i == 0 ? Main.tint(m.panel, m.accent, .15f) : m.panel));
            LinearLayout names = new LinearLayout(m);
            names.setOrientation(1);
            row.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            TextView label =
                text(
                    names,
                    i == 0
                        ? t("Şimdi çalıyor", "Now playing")
                        : i + "  ·  " + Catalog.folderName(id),
                    13,
                    22,
                    null);
            label.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            label.setTextColor(m.accent);
            TextView song = text(names, Catalog.title(id), 16, 28, null);
            song.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            if (i > 0) {
              names.setOnClickListener(
                  v -> {
                    if (m.unavailable(id)) {
                      m.shelf.toast(t("İnternet gerekli", "Internet required"));
                      return;
                    }
                    if (o.queue.remove(id)) {
                      panel.dismiss();
                      m.command("open", id);
                    }
                  });
              ImageButton move = m.icon(row, 0);
              move.setImageResource(R.drawable.drag);
              move.setColorFilter(m.muted);
              move.setContentDescription(t("Konuma taşı", "Move to position"));
              move.setOnClickListener(
                  v -> {
                    ArrayList<String> slots = new ArrayList<>();
                    for (int j = 0; j < o.queue.size(); j++)
                      slots.add((j + 1) + " · " + Catalog.title(o.queue.get(j)));
                    m.shelf.menu(
                        t("Konuma taşı", "Move to position"),
                        slots,
                        n -> {
                          if (o.queue.remove(id)) {
                            o.queue.add(Math.min(n, o.queue.size()), id);
                            save(false);
                            notifyDataSetChanged();
                          }
                        });
                  });
              ImageButton remove = m.icon(row, 0);
              remove.setImageResource(R.drawable.minus);
              remove.setColorFilter(m.accent);
              remove.setContentDescription(
                  t("Sıradan çıkar", "Dequeue") + " · " + Catalog.title(id));
              remove.setOnClickListener(
                  v -> {
                    o.queue.remove(id);
                    save(false);
                    notifyDataSetChanged();
                  });
            }
            return row;
          }
        };
    sheet.setAdapter(rows, null);
    sheet.setNegativeButton(t("Kapat", "Close"), null);
    AlertDialog active = sheet.create();
    panel = active;
    active.getWindow().setWindowAnimations(0);
    active.show();
    sheet.style(active);
    View surface = active.getWindow().getDecorView();
    active.setOnDismissListener(
        d -> {
          m.transition.release(surface);
          if (panel == active) {
            panel = null;
            rows = null;
          }
        });
    m.transition.enter(surface, 0, m.dp(90), 1, 460);
  }

  void close() {
    if (panel != null) panel.dismiss();
    if (dialog != null && dialog.isShowing()) {
      m.transition.release(page);
      page.animate().cancel();
      dialog.dismiss();
    }
  }

  void refresh() {
    if (m.car.shown || dialog == null || !dialog.isShowing()) return;
    if (!o.titles.containsKey(o.current)) {
      close();
      return;
    }
    if (panel != null && panel.isShowing() && rows != null) rows.notifyDataSetChanged();
    art.bind(o.current);
    if (!shown.equals(o.current)) {
      shown = o.current;
      art.bind(shown);
      if (!shown.isEmpty() && m.transition.owner == null && page.isShown() && title.length() > 0)
        reveal(art);
      title.setText(Catalog.title(shown));
      folder.setText(Catalog.folderName(shown) + (Catalog.parents.containsKey(shown) ? "  ›" : ""));
      folder.setEnabled(Catalog.parents.containsKey(shown));
    }
    m.mode(shuffle, R.drawable.shuffle, o.shuffle, m.shuffle.getContentDescription().toString());
    m.mode(
        repeat,
        o.repeat == 2 ? R.drawable.one : R.drawable.repeat,
        o.repeat != 0,
        m.repeat.getContentDescription().toString());
    m.mode(queue, R.drawable.queue, m.tab == 2, m.queue.getContentDescription().toString());
    toggle.setImageResource(
        Audio.live != null && Audio.live.playing ? R.drawable.pause : R.drawable.start);
    toggle.setContentDescription(m.play.getContentDescription());
    boolean saved = Offline.has(shown);
    m.mode(
        download,
        saved ? R.drawable.saved : R.drawable.download,
        false,
        saved
            ? t("İndirildi · Kopyayı sil", "Downloaded · Remove copy")
            : t("Çevrimdışı indir", "Save offline"));
    download.setActivated(saved);
    if (saved) download.setColorFilter(m.accent);
    tick();
  }

  static String clock(int ms) {
    return String.format(Locale.ROOT, "%d:%02d", ms / 60000, ms / 1000 % 60);
  }

  void tick() {
    if (dialog == null || !dialog.isShowing() || position.isPressed()) return;
    position.setEnabled(m.seek.isEnabled());
    position.setMax(m.seek.getMax());
    position.setProgress(m.seek.getProgress());
    time.setText(
        position.isEnabled()
            ? clock(position.getProgress()) + " / " + clock(position.getMax())
            : "–:––");
  }
}
