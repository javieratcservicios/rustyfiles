package io.github.rustyfiles.android;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
class Deshacer {
  Main m;
  Deque<Cambios> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
  private final Handler reloj = new Handler(Looper.getMainLooper());
  private final Aviso temporizador = new Aviso(new Aviso.Reloj() {
    public void programar(Runnable tarea, long ms) {
      reloj.postDelayed(tarea, ms);
    }
    public void cancelar(Runnable tarea) {
      reloj.removeCallbacks(tarea);
    }
  });
  private TextView aviso;

  Deshacer(Main m) {
    this.m = m;
  }
  static final Cambios.Traslado mover = new Cambios.Traslado() {
    public void recuperar(File a, File b) throws Exception {
      Motor.control(0);
      mover(a, b);
    }
    public void mover(File a, File b) throws Exception {
      if ("conflict".equals(Motor.call("move", a, b.getPath(), "")))
        throw new ErrorCodigo("destination_busy", b.getPath());
    }
  };
  void registrar(Cambios c) {
    ocultar();
    redo.clear();
    if (c.stamp == null) {
      m.msg(m.t(R.string.msg_completed_no_undo));
      return;
    }
    undo.push(c);
    if (undo.size() > 40)
      undo.removeLast();
    mostrar(m.t(R.string.action_undo), () -> run(false));
  }

  void mostrar(String texto, Runnable accion) {
    ocultar();
    if (m.footer == null || m.isDestroyed())
      return;
    aviso = m.button(texto, accion);
    aviso.setTextColor(m.tema.blueOnTint);
    aviso.setTypeface(Typeface.create("sans-serif-medium", 0));
    aviso.setBackground(m.bordered(m.tema.panel, m.tema.line, m.estilo.cornerRowDp()));
    aviso.setElevation(m.dp(2));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Marco.F, Marco.W);
    lp.setMargins(0, m.dp(4), 0, m.dp(4));
    m.footer.addView(aviso, lp);
    m.appear(aviso);
    temporizador.mostrar(this::quitarVista);
  }

  private void quitarVista() {
    if (aviso == null)
      return;
    ViewParent parent = aviso.getParent();
    if (parent instanceof ViewGroup)
      ((ViewGroup) parent).removeView(aviso);
    aviso = null;
  }

  void ocultar() {
    temporizador.ocultar();
    quitarVista();
  }

  void run(boolean again) {
    ocultar();
    Deque<Cambios> from = again ? redo : undo;
    if (from.isEmpty()) {
      m.msg(m.t(R.string.msg_no_pending_changes));
      return;
    }
    Cambios c = from.peek();
    m.ops.job(m.t(again ? R.string.redoing : R.string.undoing), () -> {
      Map<File, File> map = c.aplicar(m.volumes(), mover);
      m.tags.move(map);
      return () -> {
        from.pop();
        if (c.stamp != null)
          (again ? undo : redo).push(c);
        else
          m.msg(m.t(R.string.msg_completed_no_history));
        m.enter(m.dir);
        if (c.stamp != null)
          mostrar(m.t(again ? R.string.action_undo : R.string.action_redo), () -> run(!again));
      };
    });
  }
  static final int MODE_REPLACE = 0, MODE_ADD = 1, MODE_NUMBER = 2, MODE_INDIVIDUAL = 3;
  void rename() {
    List<File> files = new ArrayList<>(m.selected);
    Marco.Sheet options = m.new Sheet(m.t(R.string.bulk_rename_title));
    int[] modeIds = {MODE_REPLACE, MODE_ADD, MODE_NUMBER, MODE_INDIVIDUAL};
    int[] modeLabels = {R.string.bulk_rename_replace, R.string.bulk_rename_add,
        R.string.bulk_rename_number, R.string.bulk_rename_individual};
    for (int idx = 0; idx < modeIds.length; idx++) {
      int mode = modeIds[idx];
      String modeTitle = m.t(modeLabels[idx]);
      options.item(modeTitle, () -> {
        Marco.Sheet s = m.new Sheet(modeTitle);
        EditText a = new EditText(m.ui), b = new EditText(m.ui);
        m.estiloCampo(a, m.t(mode == MODE_REPLACE ? R.string.hint_find : R.string.hint_text));
        if (mode == MODE_INDIVIDUAL) {
          StringBuilder lines = new StringBuilder();
          for (File f : files) lines.append(f.getName()).append("\n");
          a.setText(lines);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Marco.F, Marco.W);
        lp.setMargins(0, m.dp(6), 0, m.dp(6));
        s.body.addView(a, lp);
        if (mode == MODE_REPLACE) {
          m.estiloCampo(b, m.t(R.string.hint_replace_with));
          LinearLayout.LayoutParams lpb = new LinearLayout.LayoutParams(Marco.F, Marco.W);
          lpb.setMargins(0, 0, 0, m.dp(6));
          s.body.addView(b, lpb);
        }
        s.action(m.t(R.string.action_preview), () -> {
          String x = a.getText().toString(), y = b.getText().toString();
          String[] lines = x.split("\n");
          Marco.Sheet check = m.new Sheet(m.t(R.string.action_preview));
          Map<File, File> plan = new LinkedHashMap<>();
          int i = 0;
          StringBuilder text = new StringBuilder();
          for (File f : files) {
            String old = f.getName();
            int dot = old.lastIndexOf('.');
            if (dot < 1)
              dot = old.length();
            String name = mode == MODE_INDIVIDUAL ? (i < lines.length ? lines[i] : "")
                : mode == MODE_REPLACE            ? old.replace(x, y)
                : mode == MODE_ADD                ? x + old
                                                  : x + (i + 1) + old.substring(dot);
            if (!Reglas.nombre(name) || !Reglas.visible(name, true)
                || name.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 255) {
              m.msg(m.t(R.string.msg_invalid_name));
              return;
            }
            text.append(m.t(R.string.rename_preview_arrow, old, name)).append("\n");
            plan.put(f, new File(f.getParentFile(), name));
            i++;
          }
          check.body.addView(m.label(text.toString()));
          check.primaryAction(m.t(R.string.action_ok), () -> m.ops.job(m.t(R.string.renaming), () -> {
            Cambios.lote(plan, mover);
            m.tags.move(plan);
            Cambios c = new Cambios("lote", plan);
            return () -> {
              m.enter(m.dir);
              registrar(c);
            };
          }));
          check.open();
        });
        s.open();
      });
    }
    options.open();
  }
}
