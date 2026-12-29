package io.github.bnt001.driveplayermobile;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

// Static light field. Shaders are sized only when a surface changes bounds.
final class Glass extends GradientDrawable {
  final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
  final RectF box = new RectF();

  Glass(Main m, boolean strong) {
    super(
        Orientation.TL_BR,
        strong
            ? new int[] {0xed334f6d, 0xe01a2846, 0xdf253960}
            : new int[] {0x26d7faff, 0x195f89c3, 0x288f97cc});
    setCornerRadius(m.dp(strong ? 28 : 22));
    rim.setStyle(Paint.Style.STROKE);
    rim.setStrokeWidth(m.getResources().getDisplayMetrics().density * .85f);
  }

  protected void onBoundsChange(Rect r) {
    super.onBoundsChange(r);
    if (r.isEmpty()) return;
    box.set(r);
    float d = rim.getStrokeWidth() / 2;
    box.inset(d, d);
    rim.setShader(
        new LinearGradient(
            0,
            0,
            r.width(),
            r.height(),
            new int[] {0xc0ffffff, 0x3562eaff, 0x12bbcfff, 0x78d6bbff, 0x30ffffff},
            null,
            Shader.TileMode.CLAMP));
  }

  public void draw(Canvas c) {
    super.draw(c);
    c.drawRoundRect(box, getCornerRadius(), getCornerRadius(), rim);
  }

  static void backdrop(Main m, View v) {
    if (!m.frost) {
      v.setBackgroundColor(m.bg);
      return;
    }
    v.setBackground(new Sky());
  }

  static final class Sky extends GradientDrawable {
    final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path wave = new Path();
    Shader blue, violet, crest;

    Sky() {
      super(Orientation.TOP_BOTTOM, new int[] {0xff101e3a, 0xff081022, 0xff111329});
    }

    protected void onBoundsChange(Rect b) {
      super.onBoundsChange(b);
      if (b.isEmpty()) return;
      float w = b.width(), h = b.height();
      blue =
          new RadialGradient(
              w * .92f, h * .13f, h * .5f, 0x916743bf, 0x00402595, Shader.TileMode.CLAMP);
      violet =
          new RadialGradient(
              w * .04f, h * .58f, h * .43f, 0x88422494, 0x00231272, Shader.TileMode.CLAMP);
      wave.reset();
      wave.moveTo(0, .29f * h);
      wave.cubicTo(.45f * w, .32f * h, .56f * w, .16f * h, w, .19f * h);
      wave.lineTo(w, h);
      wave.lineTo(0, h);
      wave.close();
      crest =
          new RadialGradient(
              .38f * w,
              .16f * h,
              h * .47f,
              new int[] {0x653fc9dd, 0x403488bb, 0x00114263},
              null,
              Shader.TileMode.CLAMP);
    }

    public void draw(Canvas c) {
      super.draw(c);
      light.setShader(blue);
      c.drawRect(getBounds(), light);
      light.setShader(violet);
      c.drawRect(getBounds(), light);
      light.setShader(crest);
      c.drawPath(wave, light);
    }
  }
}
