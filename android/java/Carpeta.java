package io.github.rustyfiles.android;
import android.graphics.*;
import android.graphics.drawable.Drawable;
class Carpeta extends Drawable {
  final Paint paint = new Paint(3);
  private int alpha = 255;
  final Simbolo mark;
  final boolean wide;
  final boolean win11;
  Carpeta(String name, boolean wide) {
    this(name, wide, false);
  }
  Carpeta(String name, boolean wide, boolean win11) {
    this.wide = wide;
    this.win11 = win11;
    String symbol = Diseno.simbolo(name);
    mark = symbol.isEmpty() ? null
        : new Simbolo(symbol, win11 ? 0xff9a6700 : 0xff0963ac, win11 ? 34 : 48);
  }
  public int getIntrinsicWidth() {
    return wide ? 118 : 110;
  }
  public int getIntrinsicHeight() {
    return 90;
  }
  public void draw(Canvas c) {
    if (alpha == 255)
      c.save();
    else
      c.saveLayerAlpha(new RectF(getBounds()), alpha);
    c.translate(getBounds().left, getBounds().top);
    c.scale(getBounds().width() / 110f, getBounds().height() / 90f);
    paint.setAlpha(255);
    if (win11) {
      paint.setShader(
          new LinearGradient(0, 4, 0, 32, 0xffe8ac28, 0xffd28f14, Shader.TileMode.CLAMP));
    } else {
      paint.setShader(
          new LinearGradient(0, 3, 0, 29, 0xff49bdff, 0xff0075cc, Shader.TileMode.CLAMP));
    }
    Path back = new Path();
    back.moveTo(5, 39);
    back.lineTo(5, 14);
    back.quadTo(5, 3, 16, 3);
    back.lineTo(36, 3);
    back.cubicTo(43, 3, 44, 11, 51, 11);
    back.lineTo(94, 11);
    back.quadTo(105, 11, 105, 22);
    back.lineTo(105, 39);
    back.close();
    c.drawPath(back, paint);
    paint.setShader(null);
    for (int i = 4; i > 0; i--) {
      paint.setColor(win11 ? 0x0e2a1a00 : 0x0d112840);
      c.drawRoundRect(5 - i, 21, 105 + i, 85 + i, win11 ? 8 : 12, win11 ? 8 : 12, paint);
    }
    paint.setAlpha(255);
    if (win11) {
      paint.setShader(new LinearGradient(0, 17, 0, 84,
          new int[] {0xffffe484, 0xffffd75e, 0xfff5c03e, 0xfff2b632},
          new float[] {0, .06f, .92f, 1}, Shader.TileMode.CLAMP));
      c.drawRoundRect(5, 17, 105, 84, 8, 8, paint);
    } else {
      paint.setShader(new LinearGradient(0, 17, 0, 84,
          new int[] {0xffaff0ff, 0xff72ccff, 0xff32a7f4, 0xff168bd9},
          new float[] {0, .04f, .96f, 1}, Shader.TileMode.CLAMP));
      c.drawRoundRect(5, 17, 105, 84, 10, 10, paint);
    }
    if (mark != null) {
      c.translate(win11 ? 38 : 31, win11 ? 34 : 26);
      mark.draw(c);
    }
    c.restore();
  }
  public int getAlpha() {
    return alpha;
  }
  public void setAlpha(int a) {
    alpha = a;
    invalidateSelf();
  }
  public void setColorFilter(ColorFilter f) {
    paint.setColorFilter(f);
  }
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
