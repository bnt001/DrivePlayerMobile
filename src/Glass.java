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
            ? new int[] {0xdd3c3c3e, 0xe60a0a0b, 0xd51b1b1e}
            : new int[] {0xb32b2b2e, 0xb3101011, 0xb31b1b1d});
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
            new int[] {0xe0ffffff, 0x41ffffff, 0x12ffffff, 0x74ffffff, 0x30ffffff},
            null,
            Shader.TileMode.CLAMP));
  }

  public void draw(Canvas c) {
    super.draw(c);
    c.drawRoundRect(box, getCornerRadius(), getCornerRadius(), rim);
  }

  static void backdrop(Main m, View v) {
    Backdrop.paint(m, v);
  }
}
