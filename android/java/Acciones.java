package io.github.rustyfiles.android;
import static io.github.rustyfiles.android.Marco.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONArray;

class Acciones {
  final Main m;
  Acciones(Main main) {
    m = main;
  }
  void menu(Entrada a) {
    Marco.Sheet s = m.new Sheet(a == null ? m.name(m.dir) : m.displayName(a));
    m.drag.menu = s.dialog;
    m.estilo.buildMenuHeader(m, s, a);
    m.estilo.buildMenuExtra(m, s);
    if (!m.wide && !m.back.isEmpty())
      s.item(Simbolo.BACK, m.t(R.string.cd_back), () -> m.history(true));
    if (!m.wide && !m.forward.isEmpty())
      s.item(Simbolo.FORWARD, m.t(R.string.cd_forward), () -> m.history(false));
    if (!m.inside()) {
      if (m.wide && !m.virtual(m.dir))
        s.item(Simbolo.COLUMNS, m.t(R.string.view_columns), () -> {
          m.mode = 0;
          m.refresh();
        });
      s.item(Simbolo.GALLERY, m.t(R.string.view_gallery), () -> {
        m.mode = 3;
        m.refresh();
      });
      s.item(Simbolo.GROUP, m.t(R.string.action_group_ellipsis), () -> {
        Marco.Sheet groups = m.new Sheet(m.t(R.string.group_title));
        int[] labels = {
            R.string.group_none, R.string.sort_type, R.string.sort_date, R.string.sort_size};
        for (int i = 0; i < labels.length; i++) {
          int g = i;
          String label = m.t(labels[g]);
          groups.item(Simbolo.GROUP, g == m.group ? m.t(R.string.menu_checked, label) : label,
              () -> {
                m.group = g;
                m.expanded.clear();
                if (m.mode == 0 || m.mode == 3)
                  m.mode = 2;
                m.refresh();
              });
        }
        groups.open();
      });
    }
    s.item(Simbolo.NEW_TAB, m.t(R.string.action_new_tab), () -> m.tabs.add(m.dir));
    if (m.tabs.list.size() > 1)
      s.item(Simbolo.CLOSE, m.t(R.string.action_close_tab), m.tabs::close);
    if (!m.historyOps.undo.isEmpty())
      s.item(Simbolo.UNDO, m.t(R.string.action_undo), () -> m.historyOps.run(false));
    if (!m.historyOps.redo.isEmpty())
      s.item(Simbolo.REDO, m.t(R.string.action_redo), () -> m.historyOps.run(true));
    if (m.local == null) {
      s.popup();
      return;
    }
    s.item(Simbolo.SELECT,
        m.t(m.multi ? R.string.action_finish_selection : R.string.action_select_multiple), () -> {
          if (m.multi)
            m.clear();
          else
            m.multi = true;
          m.refresh();
        });
    s.separator();
    if (m.inside()) {
      if (!m.selected.isEmpty())
        s.item(Simbolo.EXTRACT, m.t(R.string.action_extract_selection), () -> Comprimido.extract(m));
      if (a != null && a.folder)
        s.item(Simbolo.NEW_TAB, m.t(R.string.action_open_in_new_tab), () -> m.tabs.add(a.file));
      s.item(Simbolo.APPEARANCE, m.t(R.string.action_appearance_ellipsis), this::appearance);
      s.popup();
      return;
    }
    if (m.bin()) {
      if (!m.selected.isEmpty()) {
        s.item(Simbolo.RESTORE, m.t(R.string.action_restore), () -> batch("restore", m.selected, null));
        s.item(Simbolo.TRASH, m.t(R.string.action_delete_permanently_ellipsis),
            () -> confirm(new ArrayList<>(m.selected)));
      }
      s.item(Simbolo.TRASH, m.t(R.string.action_empty_trash_ellipsis), () -> confirm(null));
    } else {
      if (!m.selected.isEmpty()) {
        s.item(Simbolo.TAGS, m.t(R.string.action_tags_ellipsis), m.tags::edit);
        if (m.selected.size() > 1) {
          s.item(Simbolo.RENAME, m.t(R.string.action_bulk_rename_ellipsis), this::rename);
          s.item(Simbolo.SHARE, m.t(R.string.action_share_ellipsis), this::share);
        }
        s.item(Simbolo.COPY, m.t(R.string.action_copy), () -> clipboard(false));
        s.item(Simbolo.CUT, m.t(R.string.action_cut), () -> clipboard(true));
        s.item(Simbolo.DUPLICATE, m.t(R.string.action_duplicate),
            () -> batch("duplicate", m.selected, null));
        s.item(Simbolo.TRASH, m.t(R.string.action_move_to_trash),
            () -> batch("trash", m.selected, null));
      }
      if (a != null && m.selected.size() == 1) {
        s.separator();
        s.item(Simbolo.RENAME, m.t(R.string.action_rename_ellipsis),
            ()
                -> m.input(m.t(R.string.action_rename), a.name,
                    n -> one("move", a.file, new File(a.file.getParentFile(), n))));
        if (a.folder)
          s.item(Simbolo.NEW_TAB, m.t(R.string.action_open_in_new_tab), () -> m.tabs.add(a.file));
        if (!a.folder) {
          s.item(Simbolo.EYE, m.t(R.string.action_quick_look), () -> m.quick.show(a));
          s.item(Simbolo.OPEN, m.t(R.string.action_open_with_ellipsis), () -> open(a, false));
          s.item(Simbolo.SHARE, m.t(R.string.action_share_ellipsis), () -> open(a, true));
          if (Reglas.comprimido(a.name)) {
            s.item(Simbolo.FOLDER, m.t(R.string.action_browse_archive), () -> m.go(a.file));
            s.item(Simbolo.EXTRACT, m.t(R.string.action_extract_to_folder),
                ()
                    -> one("extract", a.file,
                        new File(a.file.getParentFile(),
                            m.t(R.string.extracted_folder_name, a.name))));
          }
        }
        s.item(Simbolo.COMPRESS, m.t(R.string.action_compress_zip),
            () -> one("zip", a.file, new File(a.file.getParentFile(), a.name + ".zip")));
        s.item(Simbolo.COMPRESS, m.t(R.string.action_compress_7z),
            () -> one("7z", a.file, new File(a.file.getParentFile(), a.name + ".7z")));
        s.item(Simbolo.INFO, m.t(R.string.action_properties), () -> info(a));
      }
      s.separator();
      if (!m.virtual(m.dir)) {
        if (!m.clip.isEmpty())
          s.item(Simbolo.PASTE, m.t(R.string.action_paste_here), this::paste);
        s.item(Simbolo.NEW_FOLDER, m.t(R.string.action_new_folder_ellipsis),
            ()
                -> m.input(m.t(R.string.action_new_folder),
                    m.t(R.string.default_new_folder_name),
                    n -> one("mkdir", m.dir, new File(m.dir, n))));
        String key = m.dir.getPath();
        boolean exists = m.prefs.contains(key);
        s.item(Simbolo.FAVORITES,
            m.t(exists ? R.string.action_remove_favorite : R.string.action_add_favorite), () -> {
              SharedPreferences.Editor ed = m.prefs.edit();
              if (exists)
                ed.remove(key);
              else
                ed.putBoolean(key, true);
              ed.apply();
              m.refresh();
            });
      }
    }
    if (!m.bin())
      s.item(Simbolo.EYE,
          m.t(m.hidden ? R.string.action_hide_hidden : R.string.action_show_hidden), () -> {
            m.hidden = !m.hidden;
            m.refresh();
          });
    s.item(Simbolo.APPEARANCE, m.t(R.string.action_appearance_ellipsis), this::appearance);
    s.item(Simbolo.INFO, m.t(R.string.action_about), m::about);
    s.popup();
  }
  void appearance() {
    Marco.Sheet s = m.new Sheet(m.t(R.string.appearance_title));
    s.body.addView(m.section(m.t(R.string.appearance_style_section)));
    for (String est : new String[] {Tema.MAC, Tema.WIN11}) {
      String label = Textos.estiloTema(m.ui, est);
      s.item(Simbolo.APPEARANCE,
          est.equals(m.estiloTema) ? m.t(R.string.menu_checked, label) : label, () -> {
            m.guardarEstilo(est);
            m.refresh();
          });
    }
    s.separator();
    s.body.addView(m.section(m.t(R.string.appearance_mode_section)));
    for (String modo : new String[] {Tema.CLARO, Tema.OSCURO, Tema.AUTO}) {
      String label = Textos.modoTema(m.ui, modo);
      s.item(Simbolo.APPEARANCE,
          modo.equals(m.modoTema) ? m.t(R.string.menu_checked, label) : label, () -> {
            m.guardarTema(modo);
            m.refresh();
          });
    }
    s.open();
  }
  void clipboard(boolean move) {
    m.clip = new ArrayList<>(m.selected);
    m.cut = move;
    m.clear();
    m.refresh();
    m.msg(m.t(R.string.msg_choose_destination_paste));
  }
  void paste() {
    batch(m.cut ? "move" : "copy", m.clip, m.dir);
  }
  void one(String op, File src, File dst) {
    batch(op, Collections.singleton(src), dst);
  }
  void open(Entrada a, boolean share) {
    Uri uri = Lectura.uri(a.file);
    String type = Lectura.tipo(a.file);
    Intent i = new Intent(share ? Intent.ACTION_SEND : Intent.ACTION_VIEW);
    if (share) {
      i.setType(type);
      i.putExtra(Intent.EXTRA_STREAM, uri);
      i.setClipData(ClipData.newRawUri(a.name, uri));
    } else
      i.setDataAndType(uri, type);
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    try {
      m.startActivity(
          Intent.createChooser(i, m.t(share ? R.string.action_share : R.string.action_open_with)));
    } catch (Exception e) {
      m.msg(m.t(R.string.msg_no_compatible_app));
    }
  }
  View preview(Entrada a) {
    LinearLayout l = m.box(false);
    ImageView image = new ImageView(m.ui);
    image.setAdjustViewBounds(true);
    image.setMaxHeight(m.dp(230));
    l.addView(image, F, W);
    l.addView(m.title(a.name));
    l.addView(m.label(m.t(R.string.meta_type_size_date, Textos.tipoEntrada(m.ui, a),
        m.bytes(a.size), a.date)));
    TextView text = m.label("");
    l.addView(text);
    m.previewPool.execute(() -> {
      try {
        if (Lectura.tipo(a.file).startsWith("image/")) {
          BitmapFactory.Options o = new BitmapFactory.Options();
          o.inJustDecodeBounds = true;
          BitmapFactory.decodeFile(a.file.getPath(), o);
          o.inJustDecodeBounds = false;
          o.inSampleSize = 1;
          while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 1200) o.inSampleSize *= 2;
          Bitmap bitmap = BitmapFactory.decodeFile(a.file.getPath(), o);
          m.runOnUiThread(() -> image.setImageBitmap(bitmap));
        } else if (!a.folder)
          try (InputStream in = new FileInputStream(a.file)) {
            byte[] b = new byte[32768];
            int n = in.read(b);
            String t = n < 0 ? "" : new String(b, 0, n, "UTF-8");
            m.runOnUiThread(
                ()
                    -> text.setText(
                        t.contains("\0") || t.contains("�") ? m.t(R.string.preview_no_text) : t));
          }
      } catch (Exception e) {
        m.runOnUiThread(() -> text.setText(m.t(R.string.preview_unavailable)));
      }
    });
    return m.scroll(l);
  }
  interface Task {
    Runnable execute() throws Exception;
  }
  volatile boolean canceled;
  String all = "";
  void job(String name, Task task) {
    if (!Trabajo.estado.iniciar()) {
      m.msg(m.t(R.string.msg_operation_in_progress));
      return;
    }

    canceled = false;
    all = "";
    Motor.control(0);
    android.os.Handler handler = new android.os.Handler(m.getMainLooper());
    Runnable tick = new Runnable() {
      public void run() {
        if (Trabajo.estado.solicitar()) {
          try {
            m.startForegroundService(new Intent(m, Trabajo.class));
          } catch (IllegalStateException | SecurityException e) {
            m.msg(m.t(R.string.msg_service_start_failed));
          }
        }
        long n = Motor.control(2);
        m.progress.setText(canceled
                ? m.t(R.string.canceling)
                : m.t(R.string.progress_cancel, name, m.bytes(n)));
        m.progress.setVisibility(View.VISIBLE);
        handler.postDelayed(this, 300);
      }
    };
    handler.postDelayed(tick, Reglas.DEMORA);
    Runnable end = () -> {
      handler.removeCallbacks(tick);
      Trabajo.terminar();
      Motor.control(0);
      m.progress.setVisibility(View.GONE);
    };
    m.operations.execute(() -> {
      try {
        Runnable finish = task.execute();
        m.runOnUiThread(() -> {
          end.run();
          if (!m.isDestroyed())
            finish.run();
        });
      } catch (Exception e) {
        m.runOnUiThread(() -> {
          end.run();
          if (m.isDestroyed())
            return;
          m.enter(m.dir);
          Marco.Sheet error = m.new Sheet(m.t(canceled
                  ? R.string.operation_canceled_title
                  : R.string.operation_failed_title));
          error.body.addView(m.label(Textos.error(m.ui, e)));
          error.primaryAction(m.t(R.string.action_close), () -> {});
          error.open();
        });
      }
    });
  }
  String resolve(File f) throws Exception {
    if (!all.isEmpty())
      return all;
    BlockingQueue<String> answer = new ArrayBlockingQueue<>(1);
    m.runOnUiThread(() -> {
      Marco.Sheet s = m.new Sheet(m.t(R.string.conflict_title, f.getName()));
      s.body.addView(m.label(m.t(R.string.conflict_body, f.getPath())));
      CheckBox apply = new CheckBox(m.ui);
      String applyLabel = m.t(R.string.apply_to_all);
      apply.setText(applyLabel);
      apply.setContentDescription(applyLabel);
      apply.setTextColor(m.ink);
      m.estiloCheck(apply, m.blue);
      s.body.addView(apply);
      int[] labelIds = {R.string.action_replace, R.string.action_keep_both, R.string.action_skip};
      String[] keys = {"replace", "both", "skip"};
      for (int i = 0; i < keys.length; i++) {
        String key = keys[i];
        s.action(m.t(labelIds[i]), i == 0, () -> {
          if (apply.isChecked())
            all = key;
          answer.offer(key);
        });
      }
      s.dialog.setOnCancelListener(d -> {
        canceled = true;
        answer.offer("skip");
      });
      s.open();
    });
    while (!m.isDestroyed()) {
      String a = answer.poll(1, TimeUnit.SECONDS);
      if (a != null)
        return a;
    }
    throw new ErrorCodigo("window_closed");
  }
  void batch(String action, Collection<File> files, File destination) {
    List<File> items = new ArrayList<>(files);
    boolean paste = files == m.clip || action.equals("drop");
    job(Textos.procesando(m.ui, items.size()), () -> {
      if (paste
          && (!destination.isDirectory() || !destination.equals(destination.getCanonicalFile())))
        throw new ErrorCodigo("destination_unavailable");
      List<File> completed = new ArrayList<>();
      Map<String, Map<File, File>> changes = new LinkedHashMap<>();
      for (File src : items) {
        if (canceled)
          throw new ErrorCodigo("completed_operations_kept");
        String kind = action.equals("drop")
            ? (Estado.mover(src, destination, m.home) ? "move" : "copy")
            : action;
        String op = kind, policy = "";
        File dst = destination;
        if (paste)
          dst = new File(destination, src.getName());
        if (action.equals("duplicate")) {
          dst = src;
          op = "copy";
          policy = "both";
        }
        if (action.equals("trash")) {
          dst = Papelera.preparar(Papelera.raiz(m.volumes(), src), src);
          op = "move";
        }
        if (action.equals("restore")) {
          dst = Papelera.original(src);
          op = "move";
        }
        try {
          if (Reglas.bloqueado(src.getPath()) || Reglas.bloqueado(dst.getPath()))
            throw new ErrorCodigo("restricted_folder");
          Object r = Motor.call(op, src, dst.getPath(), policy);
          if ("conflict".equals(r)) {
            policy = resolve(dst);
            if (canceled)
              throw new ErrorCodigo("previous_changes_kept");
            if (policy.equals("skip"))
              continue;
            r = Motor.call(op, src, dst.getPath(), policy);
          }
          File actual = new File(r.toString());
          if (policy.equals("replace")) {
            m.tags.remove(actual);
            for (Map<File, File> group : changes.values()) group.values().remove(actual);
          }
          if (op.equals("move"))
            m.tags.move(Collections.singletonMap(src, actual));
          if (!policy.equals("replace")
              && Arrays.asList("copy", "duplicate", "move", "trash", "mkdir").contains(kind))
            changes.computeIfAbsent(kind, k -> new LinkedHashMap<>()).put(src, actual);
          if (action.equals("restore"))
            Papelera.limpiar(src);
          completed.add(src);
        } finally {
          if (action.equals("trash") && !dst.exists())
            Papelera.limpiar(dst);
        }
      }
      List<Cambios> history = new ArrayList<>();
      for (String kind : changes.keySet())
        if (!changes.get(kind).isEmpty())
          history.add(new Cambios(kind, changes.get(kind)));
      return () -> {
        if (paste && action.equals("move") && files == m.clip)
          m.clip.removeAll(completed);
        m.enter(m.dir);
        m.historyOps.redo.clear();
        m.historyOps.ocultar();
        for (Cambios change : history) m.historyOps.registrar(change);
        m.msg(Textos.procesados(m.ui, completed.size()));
      };
    });
  }
  long size(File f) throws Exception {
    return ((Number) Motor.call("size", f, "", "")).longValue();
  }
  void confirm(List<File> initial) {
    Locale activeLocale = Textos.locale(m.ui);
    job(m.t(R.string.calculating_size), () -> {
      List<File> files = new ArrayList<>();
      if (initial == null) {
        List<Entrada> entries = new ArrayList<>();
        m.load(m.trash, entries, Collections.emptySet(), 0, true, 0, false, activeLocale);
        for (Entrada a : entries) files.add(a.file);
      } else
        files.addAll(initial);
      long total = 0;
      for (File f : files) total += size(f);
      long bytes = total;
      return () -> {
        if (files.isEmpty()) {
          m.msg(m.t(R.string.msg_trash_empty));
          return;
        }
        Marco.Sheet s = m.new Sheet(m.t(R.string.confirm_delete_title));
        s.body.addView(m.label(m.t(
            R.string.confirm_delete_detail, Textos.elementos(m.ui, files.size()), m.bytes(bytes))));
        s.primaryAction(m.t(R.string.action_delete), () -> job(m.t(R.string.deleting), () -> {
          for (File f : files) {
            Motor.call("delete", f, "", "");
            m.tags.remove(f);
            Papelera.limpiar(f);
          }
          return () -> m.enter(m.dir);
        }));
        s.action(m.t(R.string.action_cancel), () -> {});
        s.open();
      };
    });
  }
  void info(Entrada a) {
    job(m.t(R.string.action_properties), () -> {
      long size = size(a.file);
      return () -> {
        Marco.Sheet s = m.new Sheet(a.name);
        s.body.addView(m.label(m.t(R.string.info_detail, a.file.getPath(), a.date, m.bytes(size))));
        s.open();
      };
    });
  }
  void folder() {
    File parent = m.dir;
    m.input(m.t(R.string.action_new_folder), m.t(R.string.default_new_folder_name),
        n -> one("mkdir", parent, new File(parent, n)));
  }
  void rename() {
    Entrada a = m.focus;
    if (m.selected.size() > 1)
      m.historyOps.rename();
    else if (a != null)
      m.input(m.t(R.string.action_rename), a.name,
          n -> one("move", a.file, new File(a.file.getParentFile(), n)));
  }
  void share() {
    List<File> files = new ArrayList<>(m.selected);
    if (files.size() == 1 && m.focus != null) {
      open(m.focus, true);
      return;
    }
    m.disk.execute(() -> {
      ArrayList<Uri> uris = new ArrayList<>();
      for (File f : files)
        if (f.isFile())
          uris.add(Lectura.uri(f));
      m.runOnUiThread(() -> {
        if (uris.isEmpty() || uris.size() != files.size()) {
          m.msg(m.t(R.string.msg_select_files_only));
          return;
        }
        Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE)
                            .setType("*/*")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ClipData data = ClipData.newRawUri(m.t(R.string.app_name), uris.get(0));
        for (int i = 1; i < uris.size(); i++) data.addItem(new ClipData.Item(uris.get(i)));
        intent.setClipData(data);
        intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        try {
          m.startActivity(Intent.createChooser(intent, m.t(R.string.action_share)));
        } catch (Exception e) {
          m.msg(m.t(R.string.msg_share_failed));
        }
      });
    });
  }
}
