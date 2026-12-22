package io.github.rustyfiles.android;
import java.io.*;
import java.nio.file.*;
import java.util.*;
class Tanda {
  static File root;
  static File file(String name) {
    return new File(root, name);
  }
  static void move(File a, File b) throws Exception {
    Files.move(a.toPath(), b.toPath());
  }
  interface Case {
    void run() throws Exception;
  }
  static void reject(Case action) throws Exception {
    try {
      action.run();
      throw new AssertionError("Operación aceptada");
    } catch (IOException expected) {
    }
  }
  static void test(String title, Case action) throws Exception {
    root = Files
               .createTempDirectory(
                   Paths.get(System.getenv().getOrDefault("CARPETAS_PRUEBAS", "."), "tmp")
                       .toAbsolutePath(),
                   "caso")
               .toFile();
    try {
      action.run();
      System.out.println("OK " + title);
    } finally {
      try (var paths = Files.walk(root.toPath())) {
        for (Path p : paths.sorted(Comparator.reverseOrder()).toArray(Path[] ::new))
          Files.delete(p);
      }
    }
  }
  static void history(String op) throws Exception {
    File a = file("a"), b = file("b");
    if (op.equals("trash"))
      b = Papelera.preparar(Papelera.raiz(List.of(root), a), a);
    if (op.equals("mkdir"))
      Files.createDirectory(b.toPath());
    else
      Files.writeString(b.toPath(), "datos");
    Cambios c = new Cambios(op, Map.of(a, b));
    var plan = c.aplicar(List.of(root), Tanda::move);
    assert !b.exists() && plan.get(b).exists();
    if (op.equals("trash") || op.equals("move") || op.equals("rename"))
      assert a.exists();
    else
      assert plan.get(b).getPath().contains(Papelera.NOMBRE);
    c.aplicar(List.of(root), Tanda::move);
    assert !a.exists() && c.reverse.keySet().iterator().next().exists();
  }
  static Map<File, File> swap() throws Exception {
    Files.writeString(file("a").toPath(), "a");
    Files.writeString(file("b").toPath(), "b");
    return Map.of(file("a"), file("b"), file("b"), file("a"));
  }
  static void guard(boolean changed) throws Exception {
    File a = file("a"), b = file("b");
    Files.writeString(b.toPath(), "antes");
    Cambios c = new Cambios("move", Map.of(a, b));
    Files.writeString((changed ? b : a).toPath(), "después");
    reject(() -> c.aplicar(List.of(root), Tanda::move));
    assert b.exists();
  }
  public static void main(String[] args) throws Exception {
    for (String op : List.of("move", "rename", "copy", "duplicate", "mkdir", "trash"))
      test("deshacer y rehacer " + op, () -> history(op));
    test("medidas y plegado", () -> {
      assert !Diseno.abierto(380) && Diseno.abierto(768) && !Diseno.abierto(380);
      assert Diseno.lateral(768) == 240;
      assert Diseno.columnas(380) == 3 && Diseno.columnas(528) == 3 && Diseno.columnas(680) == 4;
      assert Diseno.anchoColumna(true, 1) == 100 && Diseno.anchoColumna(true, 2) == 100
          && Diseno.anchoColumna(true, 3) == 100;
      assert Diseno.anchoColumna(false, 2) >= 64
          && Diseno.anchoColumna(false, 1) + Diseno.anchoColumna(false, 2)
                  + Diseno.anchoColumna(false, 3)
              == 180;
    });
    test("claves internas, conteos y símbolos", () -> {
      assert Diseno.carpetaConocida("Download").equals("downloads");
      assert Diseno.carpetaConocida("Documents").equals("documents");
      assert Diseno.carpetaConocida("Otra").isEmpty();
      assert Diseno.simbolo("Camera").equals("camera");
      assert Diseno.simbolo("Trabajo").equals("work");
      assert Diseno.simbolo("Otra").isEmpty();
      String[] children = {"a", "b", ".oculto", Papelera.NOMBRE};
      assert Diseno.contar(children, false) == 2;
      assert Diseno.contar(children, true) == 3;
    });
    test("registro inaccesible",
        () -> { assert new Cambios("move", Map.of(file("a"), file("ausente"))).stamp == null; });
    test("reemplazo con mismo tamaño y fecha", () -> {
      File a = file("a"), b = file("b");
      Files.writeString(b.toPath(), "uno");
      var time = Files.getLastModifiedTime(b.toPath());
      Cambios c = new Cambios("move", Map.of(a, b));
      Files.move(b.toPath(), file("anterior").toPath());
      Files.writeString(b.toPath(), "dos");
      Files.setLastModifiedTime(b.toPath(), time);
      reject(() -> c.aplicar(List.of(root), Tanda::move));
      assert !a.exists();
    });
    test("archivo cambiado", () -> guard(true));
    test("destino ocupado", () -> guard(false));
    test("carpeta ya no vacía", () -> {
      File d = file("d");
      d.mkdir();
      Cambios c = new Cambios("mkdir", Map.of(root, d));
      file("d/a").createNewFile();
      reject(() -> c.aplicar(List.of(root), Tanda::move));
      assert file("d/a").exists();
    });
    test("intercambio y deshacer lote", () -> {
      var plan = swap();
      Cambios.lote(plan, Tanda::move);
      assert Files.readString(file("a").toPath()).equals("b");
      Cambios c = new Cambios("lote", plan);
      c.aplicar(List.of(root), Tanda::move);
      assert Files.readString(file("a").toPath()).equals("a");
      c.aplicar(List.of(root), Tanda::move);
      assert Files.readString(file("a").toPath()).equals("b");
    });
    test("choque y duplicados", () -> {
      swap();
      reject(() -> Cambios.lote(Map.of(file("a"), file("b")), Tanda::move));
      reject(() -> Cambios.lote(Map.of(file("a"), file("d"), file("b"), file("d")), Tanda::move));
      assert file("a").exists();
    });
    test("reversión a mitad", () -> {
      var map = swap();
      int[] count = {0};
      reject(() -> Cambios.lote(map, (a, b) -> {
        if (++count[0] == 4)
          throw new IOException();
        move(a, b);
      }));
      for (String n : List.of("a", "b")) assert Files.readString(file(n).toPath()).equals(n);
    });
    test("etiquetas anidadas", () -> {
      var tags = Cambios.remap(
          Map.of(file("a/sub/x"), 5, file("a"), 2, file("ab"), 7), Map.of(file("a"), file("b")));
      assert tags.get(file("b/sub/x")) == 5 && tags.get(file("b")) == 2
          && tags.get(file("ab")) == 7;
    });
    test("volúmenes de arrastre", () -> {
      File home = new File("/storage/emulated/0");
      assert Estado.mover(new File(home, "a"), new File(home, "d"), home);
      assert !Estado.mover(new File(home, "a"), new File("/storage/USB/d"), home);
      assert Estado.mover(new File("/storage/USB/a"), new File("/storage/USB/d"), home);
    });
    test("arrastre", () -> {
      var files = List.of(file("a"));
      assert Estado.destino(files, file("b"));
      assert !Estado.destino(files, root) && !Estado.destino(files, file("a/b"))
          && !Estado.destino(files, file("Android/data"));
    });
    test("pestañas", () -> {
      Estado t = new Estado(root, 3);
      t.selected.add(file("x"));
      t.scroll.put(root, 9);
      t.back.push(file("a"));
      t.sort = 2;
      ByteArrayOutputStream b = new ByteArrayOutputStream();
      new ObjectOutputStream(b).writeObject(t);
      Estado u =
          (Estado) new ObjectInputStream(new ByteArrayInputStream(b.toByteArray())).readObject();
      assert u.mode == 3 && u.sort == 2 && u.scroll.get(root) == 9 && u.selected.equals(t.selected)
          && u.back.pop().equals(file("a"));
    });
    test("grupos", () -> {
      assert Estado.grupo(1, "PDF", 0, 0).equals("PDF");
      assert Estado.grupo(2, "", 0, 0).length() == 7;
      assert !Estado.grupo(3, "", 0, 0).equals(Estado.grupo(3, "", 0, 1048576));
    });
    test("aviso Deshacer y reloj viejo", () -> {
      List<Runnable> programadas = new ArrayList<>();
      List<Long> tiempos = new ArrayList<>();
      Set<Runnable> canceladas = new HashSet<>();
      Aviso aviso = new Aviso(new Aviso.Reloj() {
        public void programar(Runnable tarea, long ms) {
          programadas.add(tarea);
          tiempos.add(ms);
        }
        public void cancelar(Runnable tarea) {
          canceladas.add(tarea);
        }
      });
      int[] cierres = {0, 0, 0};
      aviso.mostrar(() -> cierres[0]++);
      assert aviso.activo() && programadas.size() == 1 && tiempos.get(0) == 8000L;
      Runnable relojViejo = programadas.get(0);
      aviso.mostrar(() -> cierres[1]++);
      assert aviso.activo() && canceladas.contains(relojViejo) && programadas.size() == 2
          && tiempos.get(1) == 8000L;
      relojViejo.run();
      assert aviso.activo() && cierres[0] == 0 && cierres[1] == 0;
      Runnable relojNuevo = programadas.get(1);
      relojNuevo.run();
      assert !aviso.activo() && cierres[1] == 1;
      relojNuevo.run();
      assert cierres[1] == 1;
      aviso.mostrar(() -> cierres[2]++);
      Runnable tercero = programadas.get(2);
      aviso.ocultar();
      assert !aviso.activo() && canceladas.contains(tercero);
      tercero.run();
      assert cierres[2] == 0;
    });
    test("apariencia guardada y resolución de estilos y modos", () -> {
      Map<String, String> datos = new HashMap<>();
      Tema.Almacen almacen = new Tema.Almacen() {
        public String leer(String clave) {
          return datos.get(clave);
        }
        public void escribir(String clave, String valor) {
          datos.put(clave, valor);
        }
      };
      assert Tema.leer(almacen).equals(Tema.CLARO);
      assert Tema.leerEstilo(almacen).equals(Tema.MAC);
      // Old 1.4.2 settings (only mode saved, no style key) must default to Mac keeping previous mode.
      datos.put(Tema.CLAVE, Tema.OSCURO);
      assert Tema.leer(almacen).equals(Tema.OSCURO) && Tema.leerEstilo(almacen).equals(Tema.MAC);
      datos.put(Tema.CLAVE, Tema.AUTO);
      assert Tema.leer(almacen).equals(Tema.AUTO) && Tema.leerEstilo(almacen).equals(Tema.MAC);
      // Invalid style or mode falls back safely without losing the valid counterpart.
      datos.put(Tema.CLAVE_ESTILO, "invalido");
      assert Tema.leerEstilo(almacen).equals(Tema.MAC) && Tema.leer(almacen).equals(Tema.AUTO);
      datos.put(Tema.CLAVE, "desconocido");
      assert Tema.leer(almacen).equals(Tema.CLARO);
      // All 6 combinations of (style x mode) persist and restore cleanly.
      for (String est : List.of(Tema.MAC, Tema.WIN11)) {
        for (String modo : List.of(Tema.CLARO, Tema.OSCURO, Tema.AUTO)) {
          Tema.guardarEstilo(almacen, est);
          Tema.guardar(almacen, modo);
          assert Tema.leerEstilo(almacen).equals(est) && Tema.leer(almacen).equals(modo);
        }
      }
      assert !Tema.oscuro(Tema.CLARO, false) && !Tema.oscuro(Tema.CLARO, true);
      assert Tema.oscuro(Tema.OSCURO, false) && Tema.oscuro(Tema.OSCURO, true);
      assert !Tema.oscuro(Tema.AUTO, false) && Tema.oscuro(Tema.AUTO, true);
    });
    test("contraste y las cuatro paletas (Mac y Windows 11, claro y oscuro)", () -> {
      Tema claro = Tema.paleta(false);
      assert claro.bg == 0xffffffff && claro.surface == 0xffffffff && claro.panel == 0xffeef2fa
          && claro.search == 0xffe4e8f0 && claro.blue == 0xff0a66ff;
      Tema wLight = Tema.paleta(Tema.WIN11, false);
      assert wLight.chrome == 0xfff3f3f3 && wLight.bg == 0xffffffff && wLight.ink == 0xff1a1a1a
          && wLight.sub == 0xff5d5d5d && wLight.line == 0xffe5e5e5 && wLight.blue == 0xff005fb8
          && wLight.select == 0xffcce4f7 && wLight.onSelect == 0xff1a1a1a;
      Tema wDark = Tema.paleta(Tema.WIN11, true);
      assert wDark.chrome == 0xff202020 && wDark.bg == 0xff191919 && wDark.surface == 0xff272727
          && wDark.ink == 0xffffffff && wDark.sub == 0xffc5c5c5 && wDark.line == 0xff333333
          && wDark.blue == 0xff60cdff && wDark.select == 0xff264f6b && wDark.onSelect == 0xffffffff;
      for (String est : List.of(Tema.MAC, Tema.WIN11)) {
        for (boolean dark : new boolean[] {false, true}) {
          Tema t = Tema.paleta(est, dark);
          assert (t.bg >>> 24) == 0xff && (t.surface >>> 24) == 0xff && (t.panel >>> 24) == 0xff
              && (t.chrome >>> 24) == 0xff && (t.header >>> 24) == 0xff;
          int[][] pares = {
              {t.ink, t.bg}, {t.ink, t.surface}, {t.ink, t.panel}, {t.ink, t.chrome},
              {t.ink, t.header}, {t.ink, t.search}, {t.ink, t.zebra}, {t.ink, t.tint},
              {t.sub, t.bg}, {t.sub, t.surface}, {t.sub, t.panel}, {t.sub, t.chrome},
              {t.sub, t.header}, {t.sub, t.search}, {t.sub, t.zebra}, {t.section, t.panel},
              {t.blue, t.bg}, {t.blue, t.surface}, {t.blue, t.chrome}, {t.blueOnTint, t.tint},
              {t.blueOnTint, t.panel}, {t.blueOnTint, t.bg}, {t.onSelect, t.select},
          };
          for (int[] par : pares) {
            double ratio = Tema.contraste(par[0], par[1]);
            assert ratio >= 4.5
                : String.format("Contraste bajo (%.2f) en estilo=%s dark=%s: #%08x sobre #%08x",
                    ratio, est, dark, par[0], par[1]);
          }
        }
      }
    });
  }
}
