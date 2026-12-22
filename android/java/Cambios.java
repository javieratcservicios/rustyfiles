package io.github.rustyfiles.android;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;

class Cambios {
  interface Traslado {
    void mover(File a, File b) throws Exception;
    default void recuperar(File a, File b) throws Exception {
      mover(a, b);
    }
  }
  static void lote(Map<File, File> map, Traslado move) throws Exception {
    Set<String> names = new HashSet<>();
    Map<File, File> temp = new LinkedHashMap<>();
    for (File a : map.keySet()) {
      File b = map.get(a);
      if (Reglas.bloqueado(b.getPath()) || !Reglas.nombre(b.getName())
          || !names.add(b.getPath().toLowerCase(Locale.ROOT))
          || (!map.containsKey(b) && Files.exists(b.toPath(), LinkOption.NOFOLLOW_LINKS))
          || !a.exists() || !a.equals(a.getCanonicalFile()) || !b.equals(b.getCanonicalFile()))
        throw new ErrorCodigo("invalid_duplicate_or_busy_name", b.getPath());
      for (File p = a.getParentFile(); p != null; p = p.getParentFile())
        if (map.containsKey(p))
          throw new ErrorCodigo("select_parent_folder_only");
      temp.put(a, new File(a.getParentFile(), ".carpetas-" + UUID.randomUUID()));
    }
    Deque<File[]> log = new ArrayDeque<>();
    try {
      for (File a : map.keySet()) {
        move.mover(a, temp.get(a));
        log.push(new File[] {temp.get(a), a});
      }
      for (File a : map.keySet()) {
        move.mover(temp.get(a), map.get(a));
        log.push(new File[] {map.get(a), temp.get(a)});
      }
    } catch (Exception e) {
      String failed = "";
      for (File[] pair : log) try {
          move.recuperar(pair[0], pair[1]);
        } catch (Exception rollback) {
          failed += " " + pair[0];
        }
      if (!failed.isEmpty())
        throw new ErrorCodigo("pending_recovery", e, failed.trim());
      throw e;
    }
  }
  static Map<File, Integer> remap(Map<File, Integer> tags, Map<File, File> moves) {
    Map<File, Integer> out = new HashMap<>();
    for (File f : tags.keySet()) {
      File p = f;
      while (p != null && !moves.containsKey(p)) p = p.getParentFile();
      out.put(p == null ? f : new File(moves.get(p), p.toPath().relativize(f.toPath()).toString()),
          tags.get(f));
    }
    return out;
  }
  static Map<File, String> sello(Collection<File> files) throws IOException {
    Map<File, String> result = new HashMap<>();
    Deque<File> todo = new ArrayDeque<>(files);

    while (!todo.isEmpty()) {
      File f = todo.pop();
      if (!f.exists())
        throw new ErrorCodigo("item_no_longer_available", f.getPath());
      BasicFileAttributes a =
          Files.readAttributes(f.toPath(), BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      if (a.isSymbolicLink())
        throw new ErrorCodigo("symlink_not_allowed");
      result.put(f, a.fileKey() + "|" + a.size() + "|" + a.lastModifiedTime());
      if (a.isDirectory()) {
        File[] children = f.listFiles();
        if (children == null)
          throw new ErrorCodigo("inaccessible_folder");
        Collections.addAll(todo, children);
      }
    }
    return result;
  }
  Map<File, File> reverse = new LinkedHashMap<>();
  Map<File, String> stamp;
  String kind;
  boolean undone;
  private void registrar() {
    try {
      stamp = sello(reverse.keySet());
    } catch (IOException | RuntimeException unavailable) {
      stamp = null;
    }
  }
  Cambios(String k, Map<File, File> moves) throws IOException {
    kind = k;
    for (File a : moves.keySet()) reverse.put(moves.get(a), a);
    registrar();
  }
  Map<File, File> aplicar(List<File> roots, Traslado move) throws Exception {
    if (stamp == null || !stamp.equals(sello(reverse.keySet())))
      throw new ErrorCodigo("content_changed_unmodified");
    boolean copy = Arrays.asList("copy", "duplicate", "mkdir").contains(kind);
    boolean send = copy && !undone || kind.equals("trash") && undone;
    boolean restore = copy && undone || kind.equals("trash") && !undone;
    Map<File, File> plan = new LinkedHashMap<>();
    try {
      for (File a : reverse.keySet()) {
        if (kind.equals("mkdir") && Objects.requireNonNull(a.list()).length != 0)
          throw new ErrorCodigo("folder_not_empty");
        File b = send ? Papelera.preparar(Papelera.raiz(roots, a), a)
            : restore ? Papelera.original(a)
                      : reverse.get(a);
        plan.put(a, b);
      }
      if (plan.size() == 1) {
        File a = plan.keySet().iterator().next(), b = plan.get(a);
        if (b.exists() || !b.equals(b.getCanonicalFile()))
          throw new ErrorCodigo("destination_busy_or_invalid", b.getPath());
        move.mover(a, b);
      } else
        lote(plan, move);
    } finally {
      if (send)
        for (File f : plan.values())
          if (!f.exists())
            Papelera.limpiar(f);
    }
    reverse.clear();
    for (File a : plan.keySet()) {
      if (restore)
        Papelera.limpiar(a);
      reverse.put(plan.get(a), a);
    }
    undone = !undone;
    registrar();
    return plan;
  }
}
