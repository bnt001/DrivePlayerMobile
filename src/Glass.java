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
            ? new int[] {0xde42256a, 0xd519143e, 0xca172d54}
            : new int[] {0x8c30174f, 0x8c191343, 0x88211b58});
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
    Shader blue, violet, crest, rose, cyan;

    Sky() {
      super(Orientation.TOP_BOTTOM, new int[] {0xff230846, 0xff0a0a29, 0xff130722});
    }

    protected void onBoundsChange(Rect b) {
      super.onBoundsChange(b);
      if (b.isEmpty()) return;
      float w = b.width(), h = b.height();
      blue =
          new RadialGradient(
              w * .92f, h * .13f, h * .5f, 0xe34e2af8, 0x00402595, Shader.TileMode.CLAMP);
      violet =
          new RadialGradient(
              w * .04f, h * .58f, h * .43f, 0xaa186bef, 0x00231272, Shader.TileMode.CLAMP);
      rose =
          new RadialGradient(
              w * .07f, h * .12f, h * .39f, 0xccda127f, 0x005b0645, Shader.TileMode.CLAMP);
      cyan =
          new RadialGradient(
              w * .93f, h * .78f, h * .37f, 0x9903b9cc, 0x00004675, Shader.TileMode.CLAMP);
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
              new int[] {0x957911ff, 0x80352bea, 0x00114263},
              null,
              Shader.TileMode.CLAMP);
    }

    public void draw(Canvas c) {
      super.draw(c);
      light.setShader(blue);
      c.drawRect(getBounds(), light);
      light.setShader(violet);
      c.drawRect(getBounds(), light);
      light.setShader(rose);
      c.drawRect(getBounds(), light);
      light.setShader(cyan);
      c.drawRect(getBounds(), light);
      light.setShader(crest);
      c.drawPath(wave, light);
    }
  }
}
