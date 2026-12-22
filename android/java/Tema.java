package io.github.rustyfiles.android;

final class Tema {
  static final String PREF = "ajustes";
  static final String CLAVE = "apariencia";
  static final String CLAVE_ESTILO = "estilo";
  static final String CLARO = "claro";
  static final String OSCURO = "oscuro";
  static final String AUTO = "auto";
  static final String MAC = "mac";
  static final String WIN11 = "win11";

  interface Almacen {
    String leer(String clave);
    void escribir(String clave, String valor);
  }

  final boolean oscuro;
  final int bg, surface, panel, chrome, header, search, zebra;
  final int ink, sub, section;
  final int blue, blueOnTint, tint, select, onSelect;
  final int line, placeholder;

  private Tema(boolean oscuro, int bg, int surface, int panel, int chrome, int header, int search,
      int zebra, int ink, int sub, int section, int blue, int blueOnTint, int tint, int select,
      int onSelect, int line, int placeholder) {
    this.oscuro = oscuro;
    this.bg = bg;
    this.surface = surface;
    this.panel = panel;
    this.chrome = chrome;
    this.header = header;
    this.search = search;
    this.zebra = zebra;
    this.ink = ink;
    this.sub = sub;
    this.section = section;
    this.blue = blue;
    this.blueOnTint = blueOnTint;
    this.tint = tint;
    this.select = select;
    this.onSelect = onSelect;
    this.line = line;
    this.placeholder = placeholder;
  }

  static final Tema PALETA_CLARA = new Tema(
      false,
      0xffffffff, // bg: light content background
      0xffffffff, // surface: menus and dialogs
      0xffeef2fa, // panel: light blue-gray sidebar
      0xffffffff, // chrome: window chrome matches bg in Mac style
      0xffffffff, // header: list header matches bg in Mac style
      0xffe4e8f0, // search: search bar and text fields
      0xfff6f8fc, // zebra: subtle alternating rows
      0xff111318, // ink: primary text
      0xff59606d, // sub: secondary text (>= 4.5:1 contrast on bg, panel, and search)
      0xff454c59, // section: sidebar section headings
      0xff0a66ff, // blue: icons and primary actions
      0xff0055dc, // blueOnTint: accessible blue text on tint and panel
      0xffe0edff, // tint: active row highlight
      0xff0a66ff, // select: selected item highlight
      0xffffffff, // onSelect: text over selection
      0xffdce1ea, // line: hairlines and borders
      0xffe4e8f0  // placeholder: thumbnail loading surface
  );

  static final Tema PALETA_OSCURA = new Tema(
      true,
      0xff181b21, // bg
      0xff212630, // surface
      0xff1f242d, // panel
      0xff181b21, // chrome
      0xff181b21, // header
      0xff282e3a, // search
      0xff1e222a, // zebra
      0xffeef2fa, // ink
      0xffb8c1cf, // sub
      0xffa9b4c4, // section
      0xff7bc0ff, // blue
      0xff7bc0ff, // blueOnTint
      0xff243e5e, // tint
      0xff0a66ff, // select
      0xffffffff, // onSelect
      0xff323946, // line
      0xff2e3440  // placeholder
  );

  static final Tema WIN11_CLARA = new Tema(
      false,
      0xffffffff, // bg: content surface
      0xffffffff, // surface: menus and dialogs
      0xfff3f3f3, // panel: navigation pane
      0xfff3f3f3, // chrome: window frame, tabs strip, status bar
      0xfff3f3f3, // header: details view column header
      0xffffffff, // search: address and search fields
      0xffffffff, // zebra: no alternating stripes in Windows 11 Details view
      0xff1a1a1a, // ink: primary text
      0xff5d5d5d, // sub: secondary text (>= 4.5:1 on bg, panel, chrome, select)
      0xff5d5d5d, // section: sidebar section headings
      0xff005fb8, // blue: accent color
      0xff005fb8, // blueOnTint: accessible accent on soft highlight and panel
      0xffe8e8e8, // tint: soft active sidebar row highlight
      0xffcce4f7, // select: item selection fill
      0xff1a1a1a, // onSelect: dark text over light blue selection
      0xffe5e5e5, // line: subtle dividers and borders
      0xffeaeaea  // placeholder: thumbnail loading surface
  );

  static final Tema WIN11_OSCURA = new Tema(
      true,
      0xff191919, // bg: content surface
      0xff272727, // surface: menus and dialogs
      0xff202020, // panel: navigation pane
      0xff202020, // chrome: window frame, tabs strip, status bar
      0xff202020, // header: details view column header
      0xff272727, // search: address and search fields
      0xff191919, // zebra: no alternating stripes in Windows 11 Details view
      0xffffffff, // ink: primary text
      0xffc5c5c5, // sub: secondary text
      0xffc5c5c5, // section: sidebar section headings
      0xff60cdff, // blue: accent color
      0xff60cdff, // blueOnTint: accessible accent on soft highlight and panel
      0xff2d2d2d, // tint: soft active sidebar row highlight
      0xff264f6b, // select: item selection fill
      0xffffffff, // onSelect: white text over dark blue selection
      0xff333333, // line: subtle dividers and borders
      0xff2c2c2c  // placeholder: thumbnail loading surface
  );

  static String normalizar(String valor) {
    if (OSCURO.equals(valor))
      return OSCURO;
    if (AUTO.equals(valor))
      return AUTO;
    return CLARO;
  }

  static String normalizarEstilo(String valor) {
    if (WIN11.equals(valor))
      return WIN11;
    return MAC;
  }

  static String leer(Almacen almacen) {
    return normalizar(almacen.leer(CLAVE));
  }

  static void guardar(Almacen almacen, String modo) {
    almacen.escribir(CLAVE, normalizar(modo));
  }

  static String leerEstilo(Almacen almacen) {
    return normalizarEstilo(almacen.leer(CLAVE_ESTILO));
  }

  static void guardarEstilo(Almacen almacen, String estilo) {
    almacen.escribir(CLAVE_ESTILO, normalizarEstilo(estilo));
  }

  static boolean oscuro(String modo, boolean sistemaOscuro) {
    String m = normalizar(modo);
    if (CLARO.equals(m))
      return false;
    if (OSCURO.equals(m))
      return true;
    return sistemaOscuro;
  }

  static Tema paleta(boolean oscuro) {
    return paleta(MAC, oscuro);
  }

  static Tema paleta(String estilo, boolean oscuro) {
    if (WIN11.equals(normalizarEstilo(estilo)))
      return oscuro ? WIN11_OSCURA : WIN11_CLARA;
    return oscuro ? PALETA_OSCURA : PALETA_CLARA;
  }

  private static double canal(int c) {
    double s = c / 255.0;
    return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
  }

  static double luminancia(int argb) {
    return 0.2126 * canal((argb >> 16) & 0xff)
        + 0.7152 * canal((argb >> 8) & 0xff)
        + 0.0722 * canal(argb & 0xff);
  }

  static double contraste(int a, int b) {
    double l1 = luminancia(a), l2 = luminancia(b);
    return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
  }
}
