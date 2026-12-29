package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.Dialog;
import android.graphics.*;
import android.view.*;
import android.widget.*;

final class Framing extends View {
  final Main m;
  final Bitmap image;
  final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
  final RectF bounds = new RectF();
  final Matrix matrix = new Matrix();
  final ScaleGestureDetector pinch;
  final Dialog dialog;
  float dx, dy, zoom = 1, lastX, lastY;
  int turns;
  boolean drag;

  Framing(Main m, Bitmap image) {
    super(m);
    this.m = m;
    this.image = image;
    dialog = new Dialog(m, android.R.style.Theme_Material_NoActionBar);
    pinch =
        new ScaleGestureDetector(
            m,
            new ScaleGestureDetector.SimpleOnScaleGestureListener() {
              public boolean onScale(ScaleGestureDetector d) {
                scale(d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
              }
            });
    setContentDescription(
        t("İki parmakla büyüt, sürükleyerek hizala", "Pinch to zoom, drag to position"));
  }

  void scale(float factor, float x, float y) {
    float z = Math.min(6, Math.max(1, zoom * factor)), k = z / zoom;
    dx = dx * k + (1 - k) * (x - bounds.centerX());
    dy = dy * k + (1 - k) * (y - bounds.centerY());
    zoom = z;
    fit();
  }

  void fit() {
    if (bounds.isEmpty()) return;
    int w = turns % 2 == 0 ? image.getWidth() : image.getHeight(),
        h = turns % 2 == 0 ? image.getHeight() : image.getWidth();
    float s = zoom * Math.max(bounds.width() / w, bounds.height() / h);
    float mx = Math.max(0, (w * s - bounds.width()) / 2),
        my = Math.max(0, (h * s - bounds.height()) / 2);
    dx = Math.max(-mx, Math.min(mx, dx));
    dy = Math.max(-my, Math.min(my, dy));
    matrix.setTranslate(-image.getWidth() / 2f, -image.getHeight() / 2f);
    matrix.postRotate(turns * 90);
    matrix.postScale(s, s);
    matrix.postTranslate(bounds.centerX() + dx, bounds.centerY() + dy);
    invalidate();
  }

  protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    android.util.DisplayMetrics d = m.getResources().getDisplayMetrics();
    float ratio = d.widthPixels / (float) d.heightPixels;
    float width = Math.min(w, h * ratio), height = width / ratio;
    bounds.set((w - width) / 2, (h - height) / 2, (w + width) / 2, (h + height) / 2);
    fit();
  }

  protected void onDraw(Canvas c) {
    c.save();
    c.clipRect(bounds);
    c.drawBitmap(image, matrix, paint);
    c.restore();
    paint.setColor(0xafffffff);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(2);
    c.drawRoundRect(bounds, 2, 2, paint);
    paint.setStyle(Paint.Style.FILL);
    paint.setAlpha(255);
  }

  public boolean onTouchEvent(MotionEvent e) {
    pinch.onTouchEvent(e);
    int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      drag = bounds.contains(e.getX(), e.getY());
    }
    if (action == MotionEvent.ACTION_MOVE && drag && e.getPointerCount() == 1) {
      dx += e.getX() - lastX;
      dy += e.getY() - lastY;
      fit();
    }
    int i = action == MotionEvent.ACTION_POINTER_UP && e.getActionIndex() == 0 ? 1 : 0;
    lastX = e.getX(i);
    lastY = e.getY(i);
    return true;
  }

  void button(LinearLayout row, String name, Runnable action) {
    TextView v = new TextView(m);
    v.setText(name);
    v.setGravity(Gravity.CENTER);
    v.setTextColor(Color.WHITE);
    v.setBackground(m.round(m.panel));
    v.setTextSize(15);
    v.setOnClickListener(x -> action.run());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, m.dp(50), 1);
    lp.setMargins(3, 4, 3, 4);
    row.addView(v, lp);
  }

  void show() {
    LinearLayout page = new LinearLayout(m);
    page.setOrientation(1);
    page.setBackgroundColor(0xff08090b);
    page.setFitsSystemWindows(true);
    LinearLayout top = new LinearLayout(m);
    page.addView(top, -1, -2);
    button(top, t("Vazgeç", "Cancel"), dialog::dismiss);
    button(
        top,
        t("Sıfırla", "Reset"),
        () -> {
          turns = 0;
          dx = dy = 0;
          zoom = 1;
          fit();
        });
    button(
        top,
        t("Uygula", "Apply"),
        () -> {
          if (bounds.isEmpty()) return;
          float s = 1440 / Math.max(bounds.width(), bounds.height());
          Matrix out = new Matrix(matrix);
          out.postTranslate(-bounds.left, -bounds.top);
          out.postScale(s, s);
          Backdrop.save(m, image, out, (int) (bounds.width() * s), (int) (bounds.height() * s));
          dialog.dismiss();
        });
    page.addView(this, new LinearLayout.LayoutParams(-1, 0, 1));
    TextView hint = new TextView(m);
    hint.setText(getContentDescription());
    hint.setGravity(Gravity.CENTER);
    hint.setTextColor(Color.WHITE);
    page.addView(hint, -1, m.dp(36));
    LinearLayout controls = new LinearLayout(m);
    page.addView(controls, -1, -2);
    button(controls, "−", () -> scale(.8f, bounds.centerX(), bounds.centerY()));
    button(
        controls,
        t("Döndür", "Rotate"),
        () -> {
          turns = (turns + 1) % 4;
          float x = dx;
          dx = -dy;
          dy = x;
          fit();
        });
    button(controls, "+", () -> scale(1.25f, bounds.centerX(), bounds.centerY()));
    dialog.setContentView(page);
    dialog.show();
    Playing.insets(page, m.dp(10));
  }
}
