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
    v.setBackground(
        new GradientDrawable(Orientation.TL_BR, new int[] {0xff15151e, 0xff090a10, 0xff101218}));
  }
}
