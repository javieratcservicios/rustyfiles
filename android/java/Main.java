package io.github.rustyfiles.android;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.os.storage.*;
import android.text.format.Formatter;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class Main extends Marco {
  Pestanas tabs;
  Etiquetas tags;
  Deshacer historyOps = new Deshacer(this);
  Arrastre drag = new Arrastre(this);
  Atajos keys = new Atajos(this);
  Rapida quick = new Rapida(this);
  int group;
  File archive;
  LinearLayout footer;
  TextView find;
  Estilo.Chrome chrome;
  List<Entrada> visibleRows = Collections.emptyList();
  boolean inside() {
    return archive != null;
  }
  boolean virtual(File f) {
    return f.equals(recent) || tags.index(f) >= 0
        || inside() && f.toPath().startsWith(archive.toPath());
  }
  public boolean dispatchKeyEvent(KeyEvent e) {
    return keys.key(e) || super.dispatchKeyEvent(e);
  }
  public boolean dispatchTouchEvent(MotionEvent e) {
    keys.ctrl = (e.getMetaState() & KeyEvent.META_CTRL_ON) != 0;
    keys.shift = (e.getMetaState() & KeyEvent.META_SHIFT_ON) != 0;
    drag.touch(e);
    return super.dispatchTouchEvent(e);
  }
  protected void onPause() {
    if (ready)
      tabs.save();
    quick.close();
    super.onPause();
  }
  File home = Environment.getExternalStorageDirectory(), dir = home, trash;
  ArrayDeque<File> back = new ArrayDeque<>(), forward = new ArrayDeque<>();
  Set<File> expanded = new HashSet<>(), selected = new LinkedHashSet<>();
  ArrayList<File> clip = new ArrayList<>();
  boolean cut, hidden, multi, desc;
  int mode = -1, sort, generation;
  ExecutorService disk = Executors.newSingleThreadExecutor();
  ExecutorService operations = Executors.newSingleThreadExecutor(),
                  previewPool = Executors.newSingleThreadExecutor(),
                  searchPool = Executors.newSingleThreadExecutor();
  TextView progress;
  List<File> volumes() {
    List<File> roots = new ArrayList<>();
    roots.add(home);
    if (Build.VERSION.SDK_INT >= 30) {
      for (StorageVolume v : getSystemService(StorageManager.class).getStorageVolumes())
        if (!v.isPrimary() && v.getDirectory() != null)
          roots.add(v.getDirectory());
    } else
      for (File f : getExternalFilesDirs(null)) {
        if (f != null && !Environment.isExternalStorageEmulated(f))
          roots.add(new File(f.getPath().split("/Android/")[0]));
      }
    return roots;
  }
  Acciones ops;
  Entrada focus;
  boolean searching;
  LinearLayout content;
  TextView status;
  String summary = "";
  long tap;
  File last;
  SharedPreferences prefs;
  boolean ready;
  HorizontalScrollView horizontal;
  Gallery gallery;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    thumbs = new Miniaturas(this);
    pantalla = new Pantalla(this);
    requestWindowFeature(Window.FEATURE_NO_TITLE);
    ops = new Acciones(this);
    cargarTema();
    palette();
    mode = 2;
    show(label(t(R.string.loading_app)));
    disk.execute(() -> {
      Motor.control(2);
      prefs = getSharedPreferences("favoritos", 0);
      prefs.getAll();
      trash = new File(getFilesDir(), "Papelera");
      try {
        trash = trash.getCanonicalFile();
      } catch (IOException ignored) {
      }

      recent = new File(getFilesDir(), "recientes");
      tags = new Etiquetas(this);
      tabs = new Pestanas(this);
      try {
        String pkg = "com.google.android.apps.docs";
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch != null) {
          driveIcon = getPackageManager().getApplicationIcon(pkg);
          driveIcon.setBounds(0, 0, dp(21), dp(21));
          drive = launch;
        }
      } catch (Exception ignored) {
      }
      runOnUiThread(() -> {
        if (!isDestroyed()) {
          ready = true;
          refresh();
        }
      });
    });
  }
  protected void onDestroy() {
    historyOps.ocultar();
    generation++;
    disk.shutdown();
    operations.shutdown();
    previewPool.shutdown();
    searchPool.shutdown();
    thumbs.shutdown();
    pantalla.cola.cerrar();
    super.onDestroy();
  }
  protected void onResume() {
    super.onResume();
    refresh();
  }
  public void onConfigurationChanged(Configuration c) {
    super.onConfigurationChanged(c);
    refresh();
  }
  public void onRequestPermissionsResult(int n, String[] p, int[] r) {
    refresh();
  }
  boolean bin() {
    return dir.equals(trash);
  }
  String name(File f) {
    if (f.equals(recent))
      return t(R.string.nav_recent);
    if (tags.index(f) >= 0)
      return tags.name(tags.index(f));
    return f.equals(trash) ? t(R.string.location_trash)
        : f.equals(home)   ? t(R.string.location_internal_storage)
                           : Textos.carpetaConocida(ui, f.getName());
  }
  String displayName(Entrada a) {
    return a.folder ? Textos.carpetaConocida(ui, a.name) : a.name;
  }
  String bytes(long n) {
    return Formatter.formatFileSize(ui, n);
  }
  void clear() {
    selected.clear();
    focus = null;
    multi = false;
  }
  void go(File f) {
    if (Reglas.bloqueado(f.getPath())) {
      msg(t(R.string.msg_restricted_folder));
      return;
    }
    if (!dir.equals(f)) {
      back.push(dir);
      forward.clear();
    }
    enter(f);
  }
  void enter(File f) {
    dir = f;
    searching = false;
    clear();
    expanded.clear();
    refresh();
  }
  void history(boolean prev) {
    ArrayDeque<File> from = prev ? back : forward;
    if (!from.isEmpty()) {
      (prev ? forward : back).push(dir);
      enter(from.pop());
    }
  }
  public void onBackPressed() {
    if (searching || multi)
      enter(dir);
    else if (!back.isEmpty())
      history(true);
    else
      super.onBackPressed();
  }
  List<File> path() {
    LinkedList<File> p = new LinkedList<>();
    for (File f = dir; f != null; f = f.getParentFile()) {
      p.addFirst(f);
      if (f.equals(recent) || tags.index(f) >= 0 || f.equals(home) || f.equals(trash)
          || "/storage".equals(f.getParent()))
        break;
    }
    return p;
  }
  File recent;
  boolean collapsed;
  int gray() {
    return tema.sub;
  }
  int pane() {
    int w = getResources().getConfiguration().screenWidthDp;
    return wide && !collapsed ? w - Diseno.lateral(w) - 24 : w - (wide ? 24 : 16);
  }
  void rule(LinearLayout l) {
    View v = new View(ui);
    v.setBackgroundColor(tema.line);
    l.addView(v, F, Math.max(1, dp(1) / 2));
  }
  final String[] shortcuts = {
      "Download", "Documents", "Pictures", "Music", "Movies", "DCIM/Camera"};
  boolean favorite() {
    for (String n : shortcuts)
      if (dir.equals(new File(home, n)))
        return true;
    return !dir.equals(home) && prefs.contains(dir.getPath());
  }
  void favorites(LinearLayout l, Dialog dialog) {
    for (String n : shortcuts) {
      File f = new File(home, n);
      link(l, dialog, folderIcon(f), name(f), f);
    }
    for (String p : prefs.getAll().keySet()) {
      File f = new File(p);
      link(l, dialog, folderIcon(f), name(f), f);
    }
  }
  String folderIcon(File f) {
    String sym = Diseno.simbolo(f.getName());
    return sym.isEmpty() ? Simbolo.FOLDER : sym;
  }
  void colors(LinearLayout l, Dialog dialog) {
    for (int n = 0; n < 7; n++) link(l, dialog, Simbolo.DOT, tags.name(n), tags.path(n));
  }
  void toggle() {
    collapsed = !collapsed;
    refresh();
  }
  Intent drive;
  android.graphics.drawable.Drawable driveIcon;
  void link(LinearLayout l, Dialog d, String iconKey, String s, File f) {
    TextView v = button(s, () -> {
      if (d != null)
        d.dismiss();
      go(f);
    });
    v.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
    int color = tags.index(f);
    v.setTextColor(ink);
    v.setTextSize(14);
    v.setCompoundDrawablesRelative(
        new Simbolo(iconKey, color < 0 ? blue : tags.colors[color], dp(21)), null,
        new Simbolo(Simbolo.FORWARD, tema.sub, dp(11)), null);
    v.setCompoundDrawablePadding(dp(9));
    v.setPaddingRelative(dp(12), dp(5), dp(9), dp(5));
    v.setMinHeight(dp(wide ? 34 : 44));
    if (f.equals(home) && wide) {
      v.setTextSize(13);
      v.setPaddingRelative(dp(12), dp(5), dp(5), dp(5));
    }
    if (f.equals(dir))
      v.setBackground(round(tint));
    drag.target(v, f, () -> go(f));
    l.addView(v, F, W);
  }
  void about() {
    disk.execute(() -> {
      try (InputStream in = getAssets().open("NOTICE")) {
        String data = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A").next();
        String version = "1.5";
        try {
          String vn = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
          if (vn != null && !vn.isEmpty())
            version = vn;
        } catch (Exception ignored) {
        }
        String appVersion = version;
        runOnUiThread(() -> {
          Sheet s = new Sheet(t(R.string.about_title, t(R.string.app_name), appVersion));
          s.body.addView(label(data));
          s.open();
        });
      } catch (Exception e) {
        runOnUiThread(() -> msg(Textos.error(ui, e)));
      }
    });
  }
  void refresh() {
    if (!ready)
      return;
    historyOps.ocultar();
    palette();
    tabs.capture();
    keys.column = -1;
    find = null;
    archive = null;
    gallery = null;
    focus = null;
    visibleRows = Collections.emptyList();
    int id = ++generation;
    revision++;
    Motor.control(3);
    if (!allowed()) {
      permission();
      return;
    }
    boolean collection = tags.index(dir) >= 0 || dir.equals(recent);
    int requested = collection && mode == 0 ? 2 : Reglas.vista(wide, mode);
    searching = false;
    local = null;
    chrome = estilo.buildWindow(this, id, requested, collection);
    content = chrome.content;
    status = chrome.status;
    progress = chrome.progress;
    footer = chrome.footer;
    find = chrome.searchField;
    show(chrome.root);
    List<File> paths = path();
    int grouping = group;
    int tag = tags.index(dir);
    File current = dir;
    Locale activeLocale = Textos.locale(ui);
    Context activeUi = ui;

    Set<File> open = new HashSet<>(expanded);
    boolean visible = hidden;
    int order = sort;
    boolean reverse = desc;
    disk.execute(() -> {
      try {
        if (id != generation)
          return;
        File compressed = !collection ? Comprimido.base(current) : null;
        int view = compressed != null ? 1 : requested;
        List<File> columns = view == 0 ? paths : Collections.singletonList(current);
        ArrayList<List<Entrada>> all = new ArrayList<>();
        for (File p : columns) {
          List<Entrada> rows = new ArrayList<>();
          if (compressed != null) {
            rows.addAll(Comprimido.list(compressed, current));
            ordenar(rows, order, reverse);
          } else if (current.equals(recent)) {
            Recientes.load(this, rows, visible, activeLocale);
            ordenar(rows, order, reverse);
          } else if (tag >= 0) {
            for (Map.Entry<File, Integer> entry : tags.data.entrySet()) {
              File f = entry.getKey();
              if ((entry.getValue() & 1 << tag) != 0 && f.exists()
                  && !f.getPath().contains("/" + Papelera.NOMBRE + "/"))
                rows.add(new Entrada(f, 0, activeLocale));
            }
            ordenar(rows, order, reverse);
          } else
            load(p, rows, view == 1 && grouping == 0 ? open : Collections.emptySet(), 0, visible,
                order, reverse, activeLocale);
          if (grouping != 0 && (view == 1 || view == 2)) {
            for (Entrada a : rows) {
              a.group = Estado.grupo(grouping, a.typeKey, a.time, a.size);
              a.groupLabel = Textos.grupoEtiqueta(activeUi, grouping, a);
            }
            if (grouping == 3)
              rows.sort(Comparator.comparingInt(a
                  -> a.size < 1048576      ? 0
                      : a.size < 104857600 ? 1
                                           : 2));
            else
              rows.sort(Comparator.comparing(a -> a.group));
          }

          all.add(rows);
        }
        long free = (collection || current.equals(trash) ? home : current).getUsableSpace();
        runOnUiThread(() -> {
          if (id == generation) {
            archive = compressed;
            chrome.onLoaded.run();
            local = all.get(all.size() - 1);
            available = free;
            Vistas.render(this, columns, all, view, free);
            if (chrome.searchField != null && chrome.searchField.length() > 0)
              filter(chrome.searchField, chrome.searchField.getText().toString(), id);
          }
        });
      } catch (Exception e) {
        runOnUiThread(() -> {
          if (id == generation)
            status.setText(t(R.string.status_unavailable_detail, Textos.error(ui, e)));
        });
      }
    });
  }

  List<Entrada> local;
  long available;
  volatile int revision;
  void filter(EditText field, String query, int id) {
    if (id != generation || local == null)
      return;
    int seq = ++revision;
    Motor.control(3);
    clear();
    if (query.isEmpty()) {
      searching = false;
      if (mode == 0) {
        refresh();
        return;
      }
      content.removeAllViews();
      Vistas.render(this, Collections.singletonList(dir), Collections.singletonList(local),
          inside()        ? 1
              : mode == 0 ? 1
                          : mode,
          available);
      return;
    }
    Locale activeLocale = Textos.locale(ui);
    String lowerQuery = query.toLowerCase(activeLocale);
    List<Entrada> matches = new ArrayList<>();
    for (Entrada e : local)
      if (displayName(e).toLowerCase(activeLocale).contains(lowerQuery))
        matches.add(e);
    searching = true;
    showResults(matches);
    if (bin() || virtual(dir))
      return;
    File base = dir;
    boolean include = hidden;
    int order = sort;
    boolean reverse = desc;
    field.postDelayed(() -> {
      if (seq != revision || id != generation)
        return;
      searchPool.execute(() -> {
        try {
          if (seq != revision)
            return;
          JSONArray result =
              (JSONArray) Motor.call(include ? "searchLiveAll" : "searchLive", base, query, "");
          List<Entrada> found = new ArrayList<>();
          for (int i = 0; i < result.length() && seq == revision; i++)
            found.add(new Entrada(new File(result.getString(i)), 0, activeLocale));
          ordenar(found, order, reverse);
          runOnUiThread(() -> {
            if (seq == revision && id == generation)
              showResults(found);
          });
        } catch (Exception e) {
          runOnUiThread(() -> {
            if (seq == revision && id == generation)
              msg(Textos.error(ui, e));
          });
        }
      });
    }, 350);
  }
  void showResults(List<Entrada> rows) {
    content.removeAllViews();
    Vistas.render(
        this, Collections.singletonList(dir), Collections.singletonList(rows), 1, available);
  }
  void ordenar(List<Entrada> rows, int order, boolean reverse) {
    Comparator<Entrada> cmp = Comparator.comparing(
        this::displayName, String.CASE_INSENSITIVE_ORDER);
    if (order == 1)
      cmp = Comparator.comparingLong(a -> a.time);
    if (order == 2)
      cmp = Comparator.comparingLong(a -> a.size);
    if (order == 3)
      cmp = Comparator.comparing(a -> Textos.tipoEntrada(ui, a), String.CASE_INSENSITIVE_ORDER);
    rows.sort(Comparator.comparing((Entrada a) -> !a.folder)
            .thenComparing(reverse ? cmp.reversed() : cmp));
  }
  void load(File p, List<Entrada> out, Set<File> open, int depth, boolean visible, int order,
      boolean reverse, Locale locale) throws IOException {
    File[] files;
    if (p.equals(trash)) {
      List<File> bins = new ArrayList<>();
      for (File v : volumes()) bins.add(new File(v, Papelera.NOMBRE));
      bins.add(trash);
      List<File> ids = new ArrayList<>();
      for (File b : bins) {
        if (Files.isSymbolicLink(b.toPath()))
          continue;
        File[] entries = b.listFiles();
        if (entries != null)
          Collections.addAll(ids, entries);
      }
      files = ids.toArray(new File[0]);
    } else
      files = p.listFiles();
    if (files == null)
      throw new ErrorCodigo("cannot_read_folder", p.getName());
    List<Entrada> rows = new ArrayList<>();
    for (File f : files) {
      if (p.equals(trash)) {
        if (Files.isSymbolicLink(f.toPath()))
          continue;
        f = new File(f, "datos");
        if (Files.isSymbolicLink(f.toPath()))
          continue;
        File[] children = f.listFiles();
        if (children == null || children.length != 1)
          continue;
        f = children[0];
      } else if (!Reglas.visible(f.getName(), visible))
        continue;
      if (!Files.isSymbolicLink(f.toPath()))
        rows.add(new Entrada(f, depth, locale));
    }
    ordenar(rows, order, reverse);
    for (Entrada a : rows) {
      out.add(a);
      if (open.contains(a.file))
        load(a.file, out, open, depth + 1, visible, order, reverse, locale);
    }
  }
  void update() {
    for (GridView grid : grids)
      for (int i = 0; i < grid.getChildCount(); i++) ((Cells) grid.getChildAt(i).getTag()).paint();
    if (chrome != null)
      chrome.onSelectionChange.run();
  }
  final Map<File, Integer> widths = new HashMap<>();
  final List<GridView> grids = new ArrayList<>();
  Miniaturas thumbs;
  Pantalla pantalla;
  public void onTrimMemory(int level) {
    super.onTrimMemory(level);
    if (thumbs != null) thumbs.trim(level);
  }
  View preview;
  class Cells {
    File file;
    boolean pathChild;
    int normal;
    int view;
    void paint() {
      boolean active = selected.contains(file) || pathChild;
      if (active)
        l.setBackground(estilo.rowSelectedBg(Main.this, view));
      else
        l.setBackgroundColor(normal);
      for (int i = 0; i < l.getChildCount(); i++)
        if (l.getChildAt(i) instanceof TextView)
          ((TextView) l.getChildAt(i))
              .setTextColor(active             ? tema.onSelect
                      : l.getChildAt(i) == end ? gray()
                                               : ink);
    }
    LinearLayout l;
    ImageView icon = new ImageView(ui);
    TextView arrow = label(""), name = label(""), end = label("");
    TextView[] info = {label(""), label(""), label("")};
    Cells(int view) {
      this.view = view;
      l = box(view != 2);
      l.setTag(this);
      l.setGravity(view == 2 ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
      l.setMinimumHeight(dp(Reglas.alto(wide, view)));
      arrow.setPadding(0, 0, 0, 0);
      arrow.setGravity(Gravity.CENTER);
      if (view == 1)
        l.addView(arrow, dp(23), dp(Reglas.alto(wide, view)));
      int size = dp(view == 2 ? Math.round(pane() / Diseno.columnas(pane()) * (wide ? .49f : .60f))
              : wide          ? 23
                              : 29);
      l.addView(icon, view == 2 ? F : size, size);
      name.setMaxLines(view == 2 ? 2 : 1);
      name.setPaddingRelative(dp(5), 0, dp(3), 0);
      name.setEllipsize(android.text.TextUtils.TruncateAt.END);
      if (view == 2) {
        name.setGravity(Gravity.CENTER);
        name.setTypeface(Typeface.create("sans-serif-medium", 0));
        name.setPadding(0, 0, 0, 0);
        name.setIncludeFontPadding(false);
        end.setIncludeFontPadding(false);
        name.setTextSize(wide ? 15 : 14);
        l.addView(name, F, W);
        end.setTextSize(wide ? 12 : 11);
        end.setGravity(Gravity.CENTER);
        end.setPadding(0, 0, 0, 0);
        l.addView(end, F, W);
      } else
        flex(l, name);
      if (view == 1)
        for (int j = 0; j < info.length; j++) {
          TextView t = info[j];
          t.setPadding(1, 0, 1, 0);
          t.setTextSize(11);
          t.setSingleLine();
          t.setEllipsize(android.text.TextUtils.TruncateAt.END);
          t.setGravity(Gravity.CENTER);
          l.addView(t, dp(Diseno.anchoColumna(wide, j + 1)), W);
        }
      if (view == 0) {
        end.setPadding(0, 0, 0, 0);
        l.addView(end);
      }
    }
  }
  View row(
      Entrada a, int view, File child, GridView grid, View old, int position, LinearLayout line) {
    Cells c = old == null ? new Cells(view) : (Cells) old.getTag();
    LinearLayout l = c.l;
    l.setPaddingRelative(dp(5 + a.level * 14), 0, dp(4), 0);
    if (view == 2)
      l.setPadding(dp(4), dp(5), dp(4), dp(2));
    c.file = a.file;
    c.pathChild = a.file.equals(child);
    c.normal = view == 1 && estilo.hasZebra() && position % 2 == 1 ? tema.zebra : bg;
    c.paint();
    boolean blocked = Reglas.bloqueado(a.file.getPath());
    String shownName = displayName(a);
    String titleText;
    if (!a.groupLabel.isEmpty() && blocked)
      titleText = t(R.string.item_with_group_unavailable, a.groupLabel, shownName);
    else if (!a.groupLabel.isEmpty())
      titleText = t(R.string.item_with_group, a.groupLabel, shownName);
    else if (blocked)
      titleText = t(R.string.item_unavailable, shownName);
    else
      titleText = shownName;
    c.name.setText(tags.dots(a.file, titleText));
    int lines = getResources().getConfiguration().fontScale > 1.1f ? 3 : 1;
    if (view == 2) {
      c.name.setLines(a.group.isEmpty() ? lines : lines + 1);
      c.end.setLines(lines == 1 ? 1 : 2);
      c.end.setEllipsize(android.text.TextUtils.TruncateAt.END);
    } else
      c.name.setMaxLines(a.group.isEmpty() ? 1 : 2);
    l.setContentDescription(shownName);
    l.setOnDragListener(null);
    if (!bin() && !inside()) {
      if (a.folder)
        drag.target(l, a.file, () -> go(a.file));
      else
        l.setOnDragListener((v, e) -> e.getLocalState() == drag);
    }
    c.end.setText(a.folder ? "›" : "");
    if (view == 2) {
      c.end.setTag(a);
      c.end.setText(a.folder ? "…" : bytes(a.size));
      if (blocked)
        c.end.setText(t(R.string.unavailable));
      if (a.folder && !blocked)
        thumbs.count(this, c.end, a, hidden);
    }
    boolean expand =
        group == 0 && !inside() && view == 1 && a.folder && !bin() && !searching && !blocked;
    c.arrow.setVisibility(expand ? View.VISIBLE : View.GONE);
    c.arrow.setText(expanded.contains(a.file) ? "▾" : "▸");
    c.arrow.setContentDescription(t(
        expanded.contains(a.file) ? R.string.cd_collapse_folder : R.string.cd_expand_folder,
        shownName));
    c.arrow.setOnClickListener(x -> {
      if (!expanded.remove(a.file))
        expanded.add(a.file);
      refresh();
    });
    if (view == 1) {
      c.info[0].setText(a.date);
      c.info[1].setText(a.folder || inside() ? "—" : bytes(a.size));
      c.info[2].setText(Textos.tipoEntrada(ui, a));
    }
    thumbs.bind(this, c.icon, a, grid);
    l.setOnLongClickListener(null);
    l.setOnContextClickListener(null);
    if (blocked) {
      l.setOnClickListener(x -> go(a.file));
      return l;
    }
    l.setOnContextClickListener(x -> x.performLongClick());
    l.setOnLongClickListener(x -> {
      if (!selected.contains(a.file)) {
        selected.clear();
        selected.add(a.file);
      }
      focus = a;
      update();

      if (!inside() && !bin()) {
        drag.source = x;
        x.getParent().requestDisallowInterceptTouchEvent(true);
      }
      ops.menu(a);
      return true;
    });
    l.setOnClickListener(x -> {
      keys.column = grids.indexOf(grid);
      keys.anchor = Math.min(keys.anchor, grid.getCount() - 1);
      if (keys.shift) {
        selected.clear();
        for (int n = Math.min(keys.anchor, position);
            n <= Math.min(grid.getCount() - 1, Math.max(keys.anchor, position)); n++) {
          Entrada e = (Entrada) grid.getItemAtPosition(n);
          if (!Reglas.bloqueado(e.file.getPath()))
            selected.add(e.file);
        }
        focus = a;
        update();
        return;
      }
      keys.anchor = position;
      if (multi || keys.ctrl) {
        if (!selected.remove(a.file))
          selected.add(a.file);
        focus = selected.contains(a.file) ? a : null;

        update();
        return;
      }
      if (bin()) {
        clear();
        selected.add(a.file);
        focus = a;
        update();
        ops.menu(a);
        return;
      }
      if (a.folder) {
        go(a.file);
        return;
      }
      long now = SystemClock.elapsedRealtime();
      if (!inside() && a.file.equals(last) && now - tap < 500) {
        tap = 0;
        ops.open(a, false);
        return;
      }
      last = a.file;
      tap = now;
      clear();
      focus = a;
      selected.add(a.file);
      if (inside()) {
        update();
        return;
      }
      if (view == 0) {
        if (preview != null)
          line.removeView(preview);
        preview = ops.preview(a);
        line.addView(preview, dp(270), F);
        appear(preview);
        HorizontalScrollView scroll = (HorizontalScrollView) line.getParent();
        line.post(() -> scroll.smoothScrollTo(line.getWidth(), 0));
      }

      update();
    });
    return l;
  }
}
