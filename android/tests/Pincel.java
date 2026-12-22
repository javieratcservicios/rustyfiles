package io.github.rustyfiles.android;
// Minimal Canvas and Paint stubs so Carpeta.draw can be tested on the host JVM.
class Pincel {
  public static void main(String[] args) {
    for (boolean win11 : new boolean[] {false, true}) {
      for (boolean wide : new boolean[] {false, true}) {
        for (String name : new String[] {"Prueba", "Download"}) {
          Carpeta folder = new Carpeta(name, wide, win11);
          Canvas c = new Canvas();
          folder.draw(c);
          assert c.frente == 255 : "win11=" + win11 + " frente=" + c.frente;
          folder.setAlpha(83);
          folder.draw(c);
          assert c.frente == 255 && c.capa == 83 : "win11=" + win11 + " capa=" + c.capa;
        }
      }
    }
    System.out.println("Frente opaco y alfa externo correctos en Mac y Windows 11");
  }
}
class Canvas {
  int frente, capa;
  void saveLayerAlpha(RectF r, int a) {
    capa = a;
  }
  void save() {}
  void restore() {}
  void translate(float x, float y) {}
  void scale(float x, float y) {}
  void drawPath(Path path, Paint p) {
    assert p.alpha == 255;
  }
  void drawRoundRect(int x, int y, int r, int b, int rx, int ry, Paint p) {
    if (y == 17)
      frente = p.alpha;
  }
}
class Paint {
  int alpha = 255;
  Paint(int flags) {}
  void setAlpha(int a) {
    alpha = a;
  }
  void setColor(int c) {
    alpha = c >>> 24;
  }
  void setShader(Shader s) {}
  void setColorFilter(ColorFilter f) {}
}
class Drawable {
  int left, top;
  Drawable getBounds() {
    return this;
  }
  int width() {
    return 23;
  }
  int height() {
    return 23;
  }
  void invalidateSelf() {}
}
class ColorFilter {}
class RectF {
  RectF(Drawable d) {}
}
class PixelFormat {
  static int TRANSLUCENT;
}
class Shader {
  enum TileMode { CLAMP }
}
class LinearGradient extends Shader {
  LinearGradient(Object... args) {}
}
class Simbolo {
  Simbolo(String s, int c, int n) {}
  void draw(Canvas c) {}
}
class Path {
  void moveTo(int... a) {}
  void lineTo(int... a) {}
  void quadTo(int... a) {}
  void cubicTo(int... a) {}
  void close() {}
}
