package io.github.rustyfiles.android;
import static io.github.rustyfiles.android.Marco.*;

import android.app.Dialog;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

// Encapsulates visual style differences (Mac vs Windows 11): palettes, radii, folder icon,
// navigation chrome, command bars, status bar, sidebar, and menu decorations.
abstract class Estilo {
  final String id;
  final Tema tema;

  Estilo(String id, Tema tema) {
    this.id = id;
    this.tema = tema;
  }

  static Estilo crear(String id, boolean dark) {
    String norm = Tema.normalizarEstilo(id);
    Tema paleta = Tema.paleta(norm, dark);
    return Tema.WIN11.equals(norm) ? new Win11(paleta) : new Mac(paleta);
  }

  abstract int cornerRowDp();
  abstract int cornerSurfaceDp();
  abstract int cornerFieldDp();
  abstract boolean hasFieldBorder();
  abstract boolean hasZebra();
  abstract int listHeaderBg();
  abstract boolean listHeaderRule();
  abstract Carpeta carpeta(String name, boolean wide);
  abstract Drawable rowSelectedBg(Marco m, int view);

  static final class Chrome {
    View root;
    LinearLayout content;
    TextView status;
    TextView progress;
    LinearLayout footer;
    EditText searchField;
    Runnable onLoaded = () -> {};
    Runnable onSelectionChange = () -> {};
  }

  abstract Chrome buildWindow(Main m, int id, int requested, boolean collection);
  abstract void buildSidebar(Main m, LinearLayout l, Dialog dialog);
  abstract void styleMenuItem(Marco m, TextView v, String iconKey);
  abstract void buildMenuHeader(Main m, Marco.Sheet s, Entrada a);
  void buildMenuExtra(Main m, Marco.Sheet s) {}

  static boolean canGoUp(Main m) {
    return !m.virtual(m.dir) && !m.bin() && !m.dir.equals(m.home)
        && !"/storage".equals(m.dir.getParent()) && m.dir.getParentFile() != null;
  }

  static void goUp(Main m) {
    if (canGoUp(m))
      m.go(m.dir.getParentFile());
  }

  static void wireSearch(Main m, EditText field, int id) {
    field.setOnClickListener(x -> {
      field.requestFocus();
      m.getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(field, 0);
    });
    field.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s, int i, int j, int k) {}
      public void onTextChanged(CharSequence s, int i, int j, int k) {}
      public void afterTextChanged(android.text.Editable s) {
        m.filter(field, s.toString(), id);
      }
    });
  }

  static final class Mac extends Estilo {
    Mac(Tema tema) {
      super(Tema.MAC, tema);
    }
    int cornerRowDp() {
      return 11;
    }
    int cornerSurfaceDp() {
      return 14;
    }
    int cornerFieldDp() {
      return 11;
    }
    boolean hasFieldBorder() {
      return false;
    }
    boolean hasZebra() {
      return true;
    }
    int listHeaderBg() {
      return tema.bg;
    }
    boolean listHeaderRule() {
      return false;
    }
    Carpeta carpeta(String name, boolean wide) {
      return new Carpeta(name, wide, false);
    }
    Drawable rowSelectedBg(Marco m, int view) {
      return view == 2 ? m.round(tema.select) : new ColorDrawable(tema.select);
    }
    void styleMenuItem(Marco m, TextView v, String iconKey) {}
    void buildMenuHeader(Main m, Marco.Sheet s, Entrada a) {}

    Chrome buildWindow(Main m, int id, int requested, boolean collection) {
      Chrome ch = new Chrome();
      LinearLayout root = m.box(true), main = m.box(false), top = m.box(true), bar = m.box(true);
      if (m.wide && !m.collapsed) {
        LinearLayout l = m.box(false);
        buildSidebar(m, l, null);
        ScrollView side = m.scroll(l);
        side.setBackgroundColor(m.panel);
        root.addView(
            side, m.dp(Diseno.lateral(m.getResources().getConfiguration().screenWidthDp)), F);
        View sep = new View(m.ui);
        sep.setBackgroundColor(tema.line);
        root.addView(sep, Math.max(1, m.dp(1) / 2), F);
      }
      root.addView(main, new LinearLayout.LayoutParams(0, F, 1));
      int pad = m.dp(m.wide ? 12 : 8);
      main.setPadding(pad, 0, pad, 0);
      main.setFocusableInTouchMode(true);
      main.requestFocus();
      if (!m.wide)
        top.addView(m.tool(Simbolo.MENU, m.t(R.string.cd_menu), false, true, () -> {
          Marco.Sheet s = m.new Sheet(m.t(R.string.app_name));
          buildSidebar(m, s.body, s.dialog);
          s.open();
          s.dialog.getWindow().setGravity(Gravity.START);
        }));
      else {
        if (m.collapsed)
          top.addView(
              m.tool(Simbolo.SIDEBAR, m.t(R.string.cd_show_sidebar), true, true, m::toggle));
        top.addView(m.tool(
            Simbolo.BACK, m.t(R.string.cd_back), false, !m.back.isEmpty(), () -> m.history(true)));
        top.addView(m.tool(Simbolo.FORWARD, m.t(R.string.cd_forward), false, !m.forward.isEmpty(),
            () -> m.history(false)));
        View divider = new View(m.ui);
        divider.setBackgroundColor(tema.line);
        top.addView(divider, m.dp(1), m.dp(20));
      }
      TextView t = m.title(m.wide ? m.name(m.dir) : m.t(R.string.app_name));
      t.setTextSize(m.wide ? 20 : 21);
      t.setMaxLines(2);
      t.setEllipsize(TextUtils.TruncateAt.END);
      m.flex(top, t);
      TextView create =
          m.tool(Simbolo.NEW_FOLDER, m.t(R.string.cd_new_folder), true, true, m.ops::folder);
      create.setVisibility(View.GONE);
      top.addView(create);
      top.addView(
          m.tool(Simbolo.MORE, m.t(R.string.cd_more), false, true, () -> m.ops.menu(m.focus)));
      top.setMinimumHeight(m.dp(m.wide ? 50 : 48));
      main.addView(top);
      m.tabs.bar(main);
      EditText field = new EditText(m.ui);
      m.estiloCampo(field, m.t(R.string.search_hint));
      field.setTextSize(15);
      field.setSingleLine();
      field.setPaddingRelative(m.dp(14), m.dp(6), m.dp(10), m.dp(6));
      field.setMinHeight(m.dp(36));
      m.badge(field, Simbolo.SEARCH, tema.sub);
      wireSearch(m, field, id);
      main.addView(field, F, W);
      if (!m.wide || !m.dir.equals(m.home)) {
        LinearLayout trail = m.box(true);
        if (!m.wide && !collection && !m.bin()) {
          TextView device = m.button(
              m.t(R.string.breadcrumb_item, m.t(R.string.location_my_device)), () -> m.go(m.home));
          device.setTextColor(m.ink);
          m.badge(device, Simbolo.PHONE, m.blue);
          trail.addView(device);
        }
        for (File f : m.path()) {
          String crumbName = m.name(f);
          TextView crumb = m.button(
              f.equals(m.dir) ? crumbName : m.t(R.string.breadcrumb_item, crumbName),
              () -> m.go(f));
          crumb.setTextColor(f.equals(m.dir) ? m.blue : m.ink);
          m.drag.target(crumb, f, () -> m.go(f));
          trail.addView(crumb);
        }
        HorizontalScrollView h = m.strip(trail);
        main.addView(h);
        h.post(() -> h.fullScroll(m.isRtl() ? View.FOCUS_LEFT : View.FOCUS_RIGHT));
        m.rule(main);
      }
      LinearLayout segment = m.box(true);
      segment.setBackground(m.bordered(m.panel, tema.line, 9));
      for (int i : new int[] {2, 1}) {
        String iconKey = i == 2 ? Simbolo.ICONS : Simbolo.LIST;
        String desc = m.t(i == 2 ? R.string.cd_view_icons : R.string.cd_view_list);
        TextView v = m.tool(iconKey, desc, false, true, () -> {
          m.mode = i;
          m.refresh();
        });
        v.setCompoundDrawablesRelative(
            null, new Simbolo(iconKey, requested == i ? tema.onSelect : m.ink, m.dp(17)), null,
            null);
        v.setPadding(0, m.dp(5), 0, 0);
        if (requested == i)
          v.setBackground(m.round(tema.select));
        segment.addView(v, m.dp(44), m.dp(28));
      }
      int[] sortLabels = {
          R.string.sort_name, R.string.sort_date, R.string.sort_size, R.string.sort_type};
      TextView orderButton = m.button(
          m.t(m.desc ? R.string.sort_desc : R.string.sort_asc, m.t(sortLabels[m.sort])), () -> {
            Marco.Sheet s = m.new Sheet(m.t(R.string.sort_by));
            for (int j = 0; j < sortLabels.length; j++) {
              int k = j;
              String base = m.t(sortLabels[k]);
              String label =
                  m.sort == k ? m.t(m.desc ? R.string.sort_desc : R.string.sort_asc, base) : base;
              s.item(label, () -> {
                m.desc = m.sort == k && !m.desc;
                m.sort = k;
                m.refresh();
              });
            }
            s.open();
          });
      orderButton.setGravity(Gravity.CENTER_VERTICAL);
      orderButton.setTextColor(m.ink);
      orderButton.setTypeface(Typeface.create("sans-serif-medium", 0));
      m.flex(bar, orderButton);
      bar.addView(segment);
      main.addView(bar);
      m.rule(main);
      LinearLayout content = m.box(true);
      m.flex(main, content);
      TextView status = m.label(m.t(R.string.reading));
      status.setGravity(Gravity.CENTER);
      status.setTextColor(m.gray());
      status.setTextSize(12);
      status.setPadding(0, m.dp(4), 0, m.dp(6));
      main.addView(status);
      TextView progress = m.button("", () -> {
        m.ops.canceled = true;
        Motor.control(1);
      });
      progress.setContentDescription(m.t(R.string.cd_cancel_operation));
      progress.setVisibility(View.GONE);
      main.addView(progress);
      LinearLayout footer = m.box(false);
      main.addView(footer, F, W);
      if (!m.wide)
        buildBottom(m, main);
      ch.root = root;
      ch.content = content;
      ch.status = status;
      ch.progress = progress;
      ch.footer = footer;
      ch.searchField = field;
      ch.onLoaded = () -> {
        if (!collection && !m.bin() && m.archive == null)
          create.setVisibility(View.VISIBLE);
        if (m.archive != null) {
          segment.setVisibility(View.GONE);
          t.setText(m.t(R.string.title_read_only, m.name(m.dir)));
        }
      };
      ch.onSelectionChange = () -> {
        status.setText(m.selected.isEmpty()
                ? m.summary
                : m.t(R.string.status_with_selection,
                    Textos.seleccionados(m.ui, m.selected.size()), m.summary));
      };
      return ch;
    }

    void buildSidebar(Main m, LinearLayout l, Dialog dialog) {
      l.setBackgroundColor(m.panel);
      l.setPadding(m.dp(8), m.dp(4), m.dp(8), m.dp(8));
      if (dialog == null) {
        LinearLayout head = m.box(true);
        TextView title = m.title(m.t(R.string.app_name));
        title.setTextSize(23);
        m.flex(head, title);
        head.addView(
            m.tool(Simbolo.SIDEBAR, m.t(R.string.cd_hide_sidebar), true, true, m::toggle));
        l.addView(head);
      }
      l.addView(m.section(m.t(R.string.section_favorites)));
      m.link(l, dialog, Simbolo.RECENT, m.t(R.string.nav_recent), m.recent);
      m.favorites(l, dialog);
      m.rule(l);
      l.addView(m.section(m.t(R.string.section_locations)));
      m.link(l, dialog, Simbolo.PHONE, m.name(m.home), m.home);
      if (Build.VERSION.SDK_INT >= 30) {
        for (StorageVolume v : m.getSystemService(StorageManager.class).getStorageVolumes())
          if (!v.isPrimary() && v.getDirectory() != null)
            m.link(l, dialog, Simbolo.DRIVE, v.getDescription(m), v.getDirectory());
      } else
        for (File root : m.volumes())
          if (!root.equals(m.home))
            m.link(l, dialog, Simbolo.DRIVE, root.getName(), root);
      if (m.drive != null) {
        TextView v = m.button(m.t(R.string.location_google_drive), () -> {
          if (dialog != null)
            dialog.dismiss();
          try {
            m.startActivity(m.drive);
          } catch (Exception e) {
            m.msg(m.t(R.string.drive_unavailable));
          }
        });
        v.setTextColor(m.ink);
        v.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        v.setTextSize(14);
        v.setPaddingRelative(m.dp(12), m.dp(5), m.dp(9), m.dp(5));
        v.setMinHeight(m.dp(m.wide ? 34 : 44));
        v.setCompoundDrawablesRelative(
            m.driveIcon, null, new Simbolo(Simbolo.FORWARD, tema.sub, m.dp(11)), null);
        v.setCompoundDrawablePadding(m.dp(9));
        l.addView(v, F, W);
      }
      m.link(l, dialog, Simbolo.TRASH, m.t(R.string.location_trash), m.trash);
      m.rule(l);
      l.addView(m.section(m.t(R.string.section_tags)));
      m.colors(l, dialog);
      TextView info = m.button(m.t(R.string.action_about), m::about);
      info.setTextColor(tema.blueOnTint);
      info.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
      l.addView(info);
    }

    private void buildBottom(Main m, LinearLayout main) {
      LinearLayout row = m.box(true);
      row.setBackgroundColor(m.panel);
      int[] labels = {
          R.string.nav_recent, R.string.nav_browse, R.string.nav_favorites, R.string.nav_tags};
      String[] icons = {Simbolo.RECENT, Simbolo.BROWSE, Simbolo.FAVORITES, Simbolo.TAGS};
      int active = m.dir.equals(m.recent) ? 0 : m.tags.index(m.dir) >= 0 ? 3 : m.favorite() ? 2 : 1;
      for (int i = 0; i < 4; i++) {
        int n = i;
        String sectionLabel = m.t(labels[i]);
        TextView v = m.button(sectionLabel, () -> {
          if (n < 2) {
            m.go(n == 0 ? m.recent : m.home);
            return;
          }
          Marco.Sheet sheet = m.new Sheet(sectionLabel);
          if (n == 2)
            m.favorites(sheet.body, sheet.dialog);
          else
            m.colors(sheet.body, sheet.dialog);
          sheet.open();
        });
        int color = i == active ? tema.blueOnTint : tema.sub;
        int iconColor = i == active ? m.blue : tema.sub;
        v.setTextColor(color);
        v.setTextSize(11);
        v.setPadding(0, m.dp(3), 0, m.dp(3));
        v.setCompoundDrawablesRelative(
            null, new Simbolo(icons[i], iconColor, m.dp(21)), null, null);
        if (i == active)
          v.setBackground(m.round(m.tint));
        m.flex(row, v);
      }
      m.rule(main);
      main.addView(row);
    }
  }

  static final class Win11 extends Estilo {
    Win11(Tema tema) {
      super(Tema.WIN11, tema);
    }
    int cornerRowDp() {
      return 4;
    }
    int cornerSurfaceDp() {
      return 8;
    }
    int cornerFieldDp() {
      return 4;
    }
    boolean hasFieldBorder() {
      return true;
    }
    boolean hasZebra() {
      return false;
    }
    int listHeaderBg() {
      return tema.header;
    }
    boolean listHeaderRule() {
      return true;
    }
    Carpeta carpeta(String name, boolean wide) {
      return new Carpeta(name, wide, true);
    }
    Drawable rowSelectedBg(Marco m, int view) {
      int border = tema.oscuro ? 0xff3b78a4 : 0xff99c8ee;
      return m.bordered(tema.select, border, 4);
    }

    void styleMenuItem(Marco m, TextView v, String iconKey) {
      if (iconKey != null && !iconKey.isEmpty()) {
        v.setCompoundDrawablesRelative(
            new Simbolo(iconKey, tema.ink, m.dp(17)), null, null, null);
        v.setCompoundDrawablePadding(m.dp(10));
      }
      v.setTextColor(tema.ink);
    }

    void buildMenuHeader(Main m, Marco.Sheet s, Entrada a) {
      boolean hasSel = !m.selected.isEmpty();
      boolean writable = !m.bin() && !m.inside();
      LinearLayout row = m.box(true);
      row.setGravity(Gravity.CENTER);
      row.setPadding(0, m.dp(4), 0, m.dp(4));
      addHeaderAction(m, s.dialog, row, Simbolo.CUT, m.t(R.string.action_cut),
          hasSel && writable, () -> m.ops.clipboard(true));
      addHeaderAction(m, s.dialog, row, Simbolo.COPY, m.t(R.string.action_copy),
          hasSel && writable, () -> m.ops.clipboard(false));
      addHeaderAction(m, s.dialog, row, Simbolo.RENAME, m.t(R.string.action_rename),
          hasSel && writable, () -> m.ops.rename());
      addHeaderAction(m, s.dialog, row, Simbolo.SHARE, m.t(R.string.action_share),
          hasSel && writable, () -> m.ops.share());
      addHeaderAction(m, s.dialog, row, Simbolo.TRASH, m.t(R.string.action_delete),
          hasSel && !m.inside(), () -> {
            if (m.bin())
              m.ops.confirm(new ArrayList<>(m.selected));
            else
              m.ops.batch("trash", m.selected, null);
          });
      s.body.addView(row, F, W);
      s.separator();
    }

    void buildMenuExtra(Main m, Marco.Sheet s) {
      if (!m.wide) {
        s.item(Simbolo.SIDEBAR, m.t(R.string.section_this_device), () -> {
          Marco.Sheet nav = m.new Sheet(m.t(R.string.app_name));
          buildSidebar(m, nav.body, nav.dialog);
          nav.open();
          nav.dialog.getWindow().setGravity(Gravity.START);
        });
      }
    }

    private void addHeaderAction(Main m, Dialog dialog, LinearLayout row, String iconKey,
        String desc, boolean enabled, Runnable action) {
      TextView v = m.button("", () -> {
        dialog.dismiss();
        action.run();
      });
      v.setPadding(0, m.dp(12), 0, 0);
      v.setMinWidth(m.dp(44));
      v.setMinHeight(m.dp(44));
      v.setContentDescription(desc);
      v.setCompoundDrawablesRelative(null, new Simbolo(iconKey, tema.ink, m.dp(20)), null, null);
      v.setEnabled(enabled);
      v.setAlpha(enabled ? 1f : .34f);
      m.flex(row, v);
    }

    private int pinnedColor(String iconKey) {
      switch (iconKey) {
        case Simbolo.DOWNLOADS:
          return tema.oscuro ? 0xff4cc2ff : 0xff0078d4;
        case Simbolo.DOCUMENTS:
          return tema.oscuro ? 0xff7cb4ff : 0xff2b6cb0;
        case Simbolo.PICTURES:
        case Simbolo.GALLERY:
          return tema.oscuro ? 0xff4dd0e1 : 0xff00838f;
        case Simbolo.MUSIC:
          return tema.oscuro ? 0xffc084fc : 0xff7c3aed;
        case Simbolo.VIDEOS:
        case Simbolo.MOVIES:
          return tema.oscuro ? 0xffa78bfa : 0xff6d28d9;
        case Simbolo.CAMERA:
          return tema.oscuro ? 0xff4ade80 : 0xff15803d;
        default:
          return tema.oscuro ? 0xfff5c03e : 0xffc68a00;
      }
    }

    private void addSidebarRow(Main m, LinearLayout l, Dialog dialog, String iconKey, int iconColor,
        String label, File target, boolean pinned, Runnable customAction) {
      boolean active = target != null && target.equals(m.dir);
      LinearLayout row = m.box(true);
      row.setMinimumHeight(m.dp(m.wide ? 38 : 44));
      row.setPaddingRelative(m.dp(4), m.dp(2), m.dp(8), m.dp(2));
      if (active)
        row.setBackground(m.rounded(tema.tint, 4));
      else
        row.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(tema.tint), null, m.rounded(tema.ink, 4)));

      // Left vertical accent pill on the active navigation row.
      View indicator = new View(m.ui);
      if (active)
        indicator.setBackground(m.rounded(tema.blue, 2));
      LinearLayout.LayoutParams indLp = new LinearLayout.LayoutParams(m.dp(3), m.dp(18));
      indLp.setMarginEnd(m.dp(7));
      row.addView(indicator, indLp);

      TextView tv = new TextView(m.ui);
      tv.setText(label);
      tv.setTextColor(tema.ink);
      tv.setTextSize(14);
      tv.setSingleLine();
      tv.setEllipsize(TextUtils.TruncateAt.END);
      tv.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
      if (active)
        tv.setTypeface(Typeface.create("sans-serif-medium", 0));
      Drawable startIcon = iconKey == null && m.driveIcon != null
          ? m.driveIcon
          : new Simbolo(iconKey, iconColor, m.dp(19));
      Drawable endIcon = pinned ? new Simbolo(Simbolo.PIN, tema.sub, m.dp(12)) : null;
      tv.setCompoundDrawablesRelative(startIcon, null, endIcon, null);
      tv.setCompoundDrawablePadding(m.dp(10));
      m.flex(row, tv);

      row.setContentDescription(label);
      row.setOnClickListener(x -> {
        if (dialog != null)
          dialog.dismiss();
        if (customAction != null)
          customAction.run();
        else if (target != null)
          m.go(target);
      });
      if (target != null)
        m.drag.target(row, target, () -> m.go(target));
      LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(F, W);
      rowLp.setMargins(0, m.dp(1), 0, m.dp(1));
      l.addView(row, rowLp);
    }

    void buildSidebar(Main m, LinearLayout l, Dialog dialog) {
      l.setBackgroundColor(tema.panel);
      l.setPadding(m.dp(6), m.dp(6), m.dp(6), m.dp(8));
      if (dialog == null) {
        LinearLayout head = m.box(true);
        TextView title = m.title(m.t(R.string.app_name));
        title.setTextSize(16);
        m.flex(head, title);
        head.addView(
            m.tool(Simbolo.SIDEBAR, m.t(R.string.cd_hide_sidebar), false, true, m::toggle));
        l.addView(head);
      }
      addSidebarRow(
          m, l, dialog, Simbolo.HOME, tema.blue, m.t(R.string.nav_home), m.recent, false, null);
      File pictures = new File(m.home, "Pictures");
      addSidebarRow(m, l, dialog, Simbolo.GALLERY, pinnedColor(Simbolo.GALLERY),
          m.t(R.string.nav_gallery), pictures, false, null);
      m.rule(l);
      for (String n : m.shortcuts) {
        File f = new File(m.home, n);
        String icon = m.folderIcon(f);
        addSidebarRow(m, l, dialog, icon, pinnedColor(icon), m.name(f), f, true, null);
      }
      for (String p : m.prefs.getAll().keySet()) {
        File f = new File(p);
        String icon = m.folderIcon(f);
        addSidebarRow(m, l, dialog, icon, pinnedColor(icon), m.name(f), f, true, null);
      }
      m.rule(l);
      l.addView(m.section(m.t(R.string.section_this_device)));
      addSidebarRow(m, l, dialog, Simbolo.PHONE, tema.blue, m.name(m.home), m.home, false, null);
      if (Build.VERSION.SDK_INT >= 30) {
        for (StorageVolume v : m.getSystemService(StorageManager.class).getStorageVolumes())
          if (!v.isPrimary() && v.getDirectory() != null)
            addSidebarRow(m, l, dialog, Simbolo.DRIVE, tema.blue, v.getDescription(m),
                v.getDirectory(), false, null);
      } else
        for (File root : m.volumes())
          if (!root.equals(m.home))
            addSidebarRow(
                m, l, dialog, Simbolo.DRIVE, tema.blue, root.getName(), root, false, null);
      if (m.drive != null) {
        addSidebarRow(m, l, dialog, null, tema.blue, m.t(R.string.location_google_drive), null,
            false, () -> {
              try {
                m.startActivity(m.drive);
              } catch (Exception e) {
                m.msg(m.t(R.string.drive_unavailable));
              }
            });
      }
      addSidebarRow(m, l, dialog, Simbolo.TRASH, tema.sub, m.t(R.string.location_trash), m.trash,
          false, null);
      m.rule(l);
      l.addView(m.section(m.t(R.string.section_tags)));
      for (int n = 0; n < 7; n++)
        addSidebarRow(
            m, l, dialog, Simbolo.DOT, m.tags.colors[n], m.tags.name(n), m.tags.path(n), false, null);
      TextView info = m.button(m.t(R.string.action_about), m::about);
      info.setTextColor(tema.blueOnTint);
      info.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
      l.addView(info);
    }

    private Drawable activeTabBg(Marco m) {
      GradientDrawable g = new GradientDrawable();
      g.setColor(tema.bg);
      float r = m.dp(8);
      g.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
      g.setStroke(Math.max(1, m.dp(1)), tema.line);
      android.graphics.drawable.LayerDrawable layer =
          new android.graphics.drawable.LayerDrawable(new Drawable[] {g});
      layer.setLayerInset(0, 0, 0, 0, -m.dp(2));
      return layer;
    }

    private LinearLayout buildTabStrip(Main m) {
      LinearLayout stripHost = m.box(true);
      stripHost.setBackgroundColor(tema.chrome);
      stripHost.setPaddingRelative(m.dp(6), m.dp(6), m.dp(6), 0);

      LinearLayout row = m.box(true);
      for (int j = 0; j < m.tabs.list.size(); j++) {
        int idx = j;
        boolean active = idx == m.tabs.i;
        File f = m.tabs.list.get(j).dir;
        LinearLayout tab = m.box(true);
        tab.setMinimumHeight(m.dp(36));
        tab.setPaddingRelative(m.dp(10), m.dp(2), m.dp(4), m.dp(2));
        if (active)
          tab.setBackground(activeTabBg(m));
        else
          tab.setBackground(m.rounded(tema.chrome, 6));

        TextView label = new TextView(m.ui);
        label.setText(m.name(f));
        label.setTextColor(active ? tema.ink : tema.sub);
        label.setTextSize(13);
        label.setSingleLine();
        label.setMaxWidth(m.dp(160));
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        if (active)
          label.setTypeface(Typeface.create("sans-serif-medium", 0));
        label.setCompoundDrawablesRelative(
            new Simbolo(m.folderIcon(f), active ? tema.blue : tema.sub, m.dp(15)), null, null,
            null);
        label.setCompoundDrawablePadding(m.dp(6));
        tab.addView(label, W, W);

        TextView close = m.button("×", () -> m.tabs.closeAt(idx));
        close.setContentDescription(m.t(R.string.cd_close_tab));
        close.setTextColor(active ? tema.ink : tema.sub);
        close.setTextSize(14);
        close.setMinWidth(m.dp(28));
        close.setMinHeight(m.dp(28));
        close.setPadding(m.dp(6), 0, m.dp(6), 0);
        tab.addView(close, W, m.dp(30));

        tab.setOnClickListener(x -> {
          if (!active)
            m.tabs.change(idx);
        });
        m.drag.target(tab, f, () -> m.tabs.change(idx));

        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(W, W);
        tlp.setMarginEnd(m.dp(4));
        row.addView(tab, tlp);
      }

      TextView add = m.button("+", () -> m.tabs.add(m.dir));
      add.setContentDescription(m.t(R.string.cd_new_tab));
      add.setTextColor(tema.ink);
      add.setTextSize(17);
      add.setMinWidth(m.dp(34));
      add.setMinHeight(m.dp(34));
      add.setPadding(0, 0, 0, 0);
      row.addView(add, m.dp(34), m.dp(34));

      HorizontalScrollView scroll = m.strip(row);
      scroll.setHorizontalScrollBarEnabled(false);
      m.flex(stripHost, scroll);
      return stripHost;
    }

    private LinearLayout buildPathField(Main m, boolean wide) {
      LinearLayout field = m.box(true);
      field.setBackground(m.bordered(tema.search, tema.line, 4));
      field.setMinimumHeight(m.dp(wide ? 36 : 44));
      field.setPaddingRelative(m.dp(8), 0, m.dp(8), 0);

      LinearLayout trail = m.box(true);
      List<File> crumbs = m.path();
      for (int i = 0; i < crumbs.size(); i++) {
        File f = crumbs.get(i);
        boolean last = f.equals(m.dir);
        String name = m.name(f);
        TextView crumb = m.button(last ? name : m.t(R.string.breadcrumb_item, name), () -> m.go(f));
        crumb.setTextColor(last ? tema.ink : tema.sub);
        crumb.setTextSize(13);
        crumb.setSingleLine();
        crumb.setMinHeight(m.dp(wide ? 34 : 44));
        crumb.setMinWidth(0);
        crumb.setPadding(m.dp(5), m.dp(4), m.dp(5), m.dp(4));
        if (last)
          crumb.setTypeface(Typeface.create("sans-serif-medium", 0));
        if (i == 0)
          m.badge(crumb, m.folderIcon(f), tema.blue);
        m.drag.target(crumb, f, () -> m.go(f));
        trail.addView(crumb);
      }
      HorizontalScrollView h = m.strip(trail);
      h.setHorizontalScrollBarEnabled(false);
      m.flex(field, h);
      h.post(() -> h.fullScroll(m.isRtl() ? View.FOCUS_LEFT : View.FOCUS_RIGHT));
      return field;
    }

    private TextView cmdButton(Main m, String iconKey, String text, String desc, boolean accent,
        boolean wide, Runnable action) {
      int minH = m.dp(wide ? 36 : 44);
      TextView v = m.button(text == null ? "" : text, action);
      v.setTextColor(tema.ink);
      v.setTextSize(13);
      v.setSingleLine();
      v.setContentDescription(desc);
      v.setMinHeight(minH);
      v.setMinWidth(m.dp(wide ? 36 : 44));
      int iconSize = m.dp(17);
      if (text == null || text.isEmpty()) {
        v.setPadding(0, m.dp(wide ? 9 : 13), 0, 0);
        v.setCompoundDrawablesRelative(
            null, new Simbolo(iconKey, accent ? tema.blue : tema.ink, iconSize), null, null);
      } else {
        v.setPaddingRelative(m.dp(10), m.dp(4), m.dp(10), m.dp(4));
        v.setCompoundDrawablesRelative(
            new Simbolo(iconKey, accent ? tema.blue : tema.ink, iconSize), null, null, null);
        v.setCompoundDrawablePadding(m.dp(6));
      }
      return v;
    }

    private void setCmdEnabled(View v, boolean enabled) {
      v.setEnabled(enabled);
      v.setAlpha(enabled ? 1f : .34f);
    }

    private void openSortSheet(Main m) {
      Marco.Sheet s = m.new Sheet(m.t(R.string.sort_by));
      int[] sortLabels = {
          R.string.sort_name, R.string.sort_date, R.string.sort_size, R.string.sort_type};
      for (int j = 0; j < sortLabels.length; j++) {
        int k = j;
        String base = m.t(sortLabels[k]);
        String label =
            m.sort == k ? m.t(m.desc ? R.string.sort_desc : R.string.sort_asc, base) : base;
        s.item(Simbolo.SORT, label, () -> {
          m.desc = m.sort == k && !m.desc;
          m.sort = k;
          m.refresh();
        });
      }
      if (!m.inside()) {
        s.separator();
        s.body.addView(m.section(m.t(R.string.group_title)));
        int[] groupLabels = {
            R.string.group_none, R.string.sort_type, R.string.sort_date, R.string.sort_size};
        for (int i = 0; i < groupLabels.length; i++) {
          int g = i;
          String base = m.t(groupLabels[g]);
          s.item(Simbolo.GROUP, g == m.group ? m.t(R.string.menu_checked, base) : base, () -> {
            m.group = g;
            m.expanded.clear();
            if (m.mode == 0 || m.mode == 3)
              m.mode = 2;
            m.refresh();
          });
        }
      }
      s.open();
    }

    private void openViewSheet(Main m) {
      Marco.Sheet s = m.new Sheet(m.t(R.string.view_title));
      int cur = Reglas.vista(m.wide, m.mode);
      s.item(Simbolo.LIST,
          cur == 1 ? m.t(R.string.menu_checked, m.t(R.string.view_details))
                   : m.t(R.string.view_details),
          () -> {
            m.mode = 1;
            m.refresh();
          });
      s.item(Simbolo.ICONS,
          cur == 2 ? m.t(R.string.menu_checked, m.t(R.string.view_icons))
                   : m.t(R.string.view_icons),
          () -> {
            m.mode = 2;
            m.refresh();
          });
      if (!m.inside()) {
        if (m.wide && !m.virtual(m.dir))
          s.item(Simbolo.COLUMNS,
              cur == 0 ? m.t(R.string.menu_checked, m.t(R.string.view_columns))
                       : m.t(R.string.view_columns),
              () -> {
                m.mode = 0;
                m.refresh();
              });
        s.item(Simbolo.GALLERY,
            cur == 3 ? m.t(R.string.menu_checked, m.t(R.string.view_gallery))
                     : m.t(R.string.view_gallery),
            () -> {
              m.mode = 3;
              m.refresh();
            });
      }
      if (!m.bin()) {
        s.separator();
        s.item(Simbolo.EYE,
            m.t(m.hidden ? R.string.action_hide_hidden : R.string.action_show_hidden), () -> {
              m.hidden = !m.hidden;
              m.refresh();
            });
      }
      s.open();
    }

    private Runnable buildCommandBar(
        Main m, LinearLayout parent, boolean wide, boolean collection) {
      LinearLayout bar = m.box(true);
      bar.setPaddingRelative(m.dp(6), m.dp(4), m.dp(6), m.dp(4));

      TextView bNew = cmdButton(
          m, Simbolo.NEW_FOLDER, m.t(R.string.cmd_new), m.t(R.string.cd_new_folder), true, wide,
          m.ops::folder);
      TextView bCut = cmdButton(
          m, Simbolo.CUT, null, m.t(R.string.action_cut), false, wide, () -> m.ops.clipboard(true));
      TextView bCopy = cmdButton(m, Simbolo.COPY, null, m.t(R.string.action_copy), false, wide,
          () -> m.ops.clipboard(false));
      TextView bPaste =
          cmdButton(m, Simbolo.PASTE, null, m.t(R.string.cmd_paste), false, wide, m.ops::paste);
      TextView bRename = cmdButton(
          m, Simbolo.RENAME, null, m.t(R.string.action_rename), false, wide, m.ops::rename);
      TextView bShare =
          cmdButton(m, Simbolo.SHARE, null, m.t(R.string.action_share), false, wide, m.ops::share);
      TextView bDelete = cmdButton(m, Simbolo.TRASH, null, m.t(R.string.action_delete), false, wide,
          () -> {
            if (m.bin())
              m.ops.confirm(new ArrayList<>(m.selected));
            else
              m.ops.batch("trash", m.selected, null);
          });

      View sep1 = new View(m.ui);
      sep1.setBackgroundColor(tema.line);
      LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(m.dp(1), m.dp(20));
      sepLp.setMarginStart(m.dp(4));
      sepLp.setMarginEnd(m.dp(4));

      View sep2 = new View(m.ui);
      sep2.setBackgroundColor(tema.line);
      LinearLayout.LayoutParams sepLp2 = new LinearLayout.LayoutParams(m.dp(1), m.dp(20));
      sepLp2.setMarginStart(m.dp(4));
      sepLp2.setMarginEnd(m.dp(4));

      TextView bSort = cmdButton(
          m, Simbolo.SORT, m.t(R.string.cmd_sort), m.t(R.string.cmd_sort), false, wide,
          () -> openSortSheet(m));
      TextView bView = cmdButton(
          m, Simbolo.VIEW, m.t(R.string.cmd_view), m.t(R.string.cmd_view), false, wide,
          () -> openViewSheet(m));

      bar.addView(bNew);
      bar.addView(sep1, sepLp);
      bar.addView(bCut);
      bar.addView(bCopy);
      bar.addView(bPaste);
      bar.addView(bRename);
      bar.addView(bShare);
      bar.addView(bDelete);
      bar.addView(sep2, sepLp2);
      bar.addView(bSort);
      bar.addView(bView);
      if (wide) {
        TextView bMore = cmdButton(m, Simbolo.MORE_HORIZ, null, m.t(R.string.cd_more), false, wide,
            () -> m.ops.menu(m.focus));
        bar.addView(bMore);
      }

      HorizontalScrollView scroller = m.strip(bar);
      scroller.setHorizontalScrollBarEnabled(false);
      scroller.setBackgroundColor(tema.chrome);
      parent.addView(scroller, F, W);
      m.rule(parent);

      Runnable updateStates = () -> {
        boolean writable = !m.bin() && !m.inside();
        boolean hasSel = !m.selected.isEmpty();
        setCmdEnabled(bNew, !collection && writable && !m.virtual(m.dir));
        setCmdEnabled(bCut, hasSel && writable);
        setCmdEnabled(bCopy, hasSel && writable);
        setCmdEnabled(bPaste, !m.clip.isEmpty() && writable && !m.virtual(m.dir));
        setCmdEnabled(bRename, hasSel && writable);
        setCmdEnabled(bShare, hasSel && writable);
        setCmdEnabled(bDelete, hasSel && !m.inside());
      };
      updateStates.run();
      return updateStates;
    }

    private String formatWin11Status(Main m) {
      int total = m.visibleRows.size();
      String base = Textos.elementos(m.ui, total);
      if (m.selected.isEmpty())
        return base;
      String selCount = m.ui.getResources().getQuantityString(
          R.plurals.win11_selected_items, m.selected.size(), m.selected.size());
      long selBytes = 0;
      boolean hasFile = false;
      for (Entrada e : m.visibleRows) {
        if (m.selected.contains(e.file) && !e.folder) {
          selBytes += e.size;
          hasFile = true;
        }
      }
      if (hasFile && !m.inside())
        return m.t(R.string.status_win11_selected_size, base, selCount, m.bytes(selBytes));
      return m.t(R.string.status_win11_selected, base, selCount);
    }

    private void buildWin11BottomNav(Main m, LinearLayout parent) {
      m.rule(parent);
      LinearLayout row = m.box(true);
      row.setBackgroundColor(tema.chrome);
      int[] labels = {
          R.string.nav_recent, R.string.nav_browse, R.string.nav_favorites, R.string.nav_tags};
      String[] icons = {Simbolo.RECENT, Simbolo.BROWSE, Simbolo.FAVORITES, Simbolo.TAGS};
      int active = m.dir.equals(m.recent) ? 0 : m.tags.index(m.dir) >= 0 ? 3 : m.favorite() ? 2 : 1;
      for (int i = 0; i < 4; i++) {
        int n = i;
        String sectionLabel = m.t(labels[i]);
        TextView v = m.button(sectionLabel, () -> {
          if (n < 2) {
            m.go(n == 0 ? m.recent : m.home);
            return;
          }
          Marco.Sheet sheet = m.new Sheet(sectionLabel);
          if (n == 2)
            m.favorites(sheet.body, sheet.dialog);
          else
            m.colors(sheet.body, sheet.dialog);
          sheet.open();
        });
        boolean isAct = i == active;
        v.setTextColor(isAct ? tema.blueOnTint : tema.sub);
        v.setTextSize(11);
        v.setMinHeight(m.dp(48));
        v.setPadding(0, m.dp(4), 0, m.dp(4));
        v.setCompoundDrawablesRelative(
            null, new Simbolo(icons[i], isAct ? tema.blue : tema.sub, m.dp(20)), null, null);
        if (isAct)
          v.setBackground(m.rounded(tema.tint, 4));
        m.flex(row, v);
      }
      parent.addView(row, F, W);
    }

    Chrome buildWindow(Main m, int id, int requested, boolean collection) {
      Chrome ch = new Chrome();
      LinearLayout window = m.box(false);
      window.setBackgroundColor(m.wide ? tema.chrome : tema.bg);
      window.setFocusableInTouchMode(true);
      window.requestFocus();

      EditText searchField = new EditText(m.ui);
      m.estiloCampo(searchField, m.t(R.string.search_in_folder, m.name(m.dir)));
      searchField.setTextSize(14);
      searchField.setSingleLine();
      searchField.setPaddingRelative(m.dp(10), m.dp(4), m.dp(8), m.dp(4));
      searchField.setMinHeight(m.dp(m.wide ? 36 : 44));
      m.badge(searchField, Simbolo.SEARCH, tema.sub);
      wireSearch(m, searchField, id);

      LinearLayout content = m.box(true);
      content.setBackgroundColor(tema.bg);
      TextView status = m.label(m.t(R.string.reading));
      status.setTextColor(tema.sub);
      status.setTextSize(12);
      TextView progress = m.button("", () -> {
        m.ops.canceled = true;
        Motor.control(1);
      });
      progress.setContentDescription(m.t(R.string.cd_cancel_operation));
      progress.setVisibility(View.GONE);
      LinearLayout footer = m.box(false);

      Runnable updateCommands;
      LinearLayout viewButtons = null;

      if (m.wide) {
        // 1. Tab row (active tab joined seamlessly to toolbar below).
        window.addView(buildTabStrip(m), F, W);

        // 2. Navigation + Address + Search row.
        LinearLayout navRow = m.box(true);
        navRow.setBackgroundColor(tema.bg);
        navRow.setPaddingRelative(m.dp(6), m.dp(6), m.dp(8), m.dp(6));
        if (m.collapsed)
          navRow.addView(
              m.tool(Simbolo.SIDEBAR, m.t(R.string.cd_show_sidebar), false, true, m::toggle));
        navRow.addView(m.tool(
            Simbolo.BACK, m.t(R.string.cd_back), false, !m.back.isEmpty(), () -> m.history(true)));
        navRow.addView(m.tool(Simbolo.FORWARD, m.t(R.string.cd_forward), false,
            !m.forward.isEmpty(), () -> m.history(false)));
        navRow.addView(m.tool(
            Simbolo.UP, m.t(R.string.cd_up), false, canGoUp(m), () -> goUp(m)));
        navRow.addView(
            m.tool(Simbolo.REFRESH, m.t(R.string.cd_refresh), false, true, m::refresh));

        LinearLayout pathField = buildPathField(m, true);
        LinearLayout.LayoutParams pathLp = new LinearLayout.LayoutParams(0, W, 1.4f);
        pathLp.setMarginStart(m.dp(6));
        pathLp.setMarginEnd(m.dp(8));
        navRow.addView(pathField, pathLp);

        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(0, W, 0.8f);
        navRow.addView(searchField, searchLp);
        window.addView(navRow, F, W);
        m.rule(window);

        // 3. Command bar.
        updateCommands = buildCommandBar(m, window, true, collection);

        // 4. Split body: Left Navigation Pane + Content.
        LinearLayout split = m.box(true);
        if (!m.collapsed) {
          LinearLayout l = m.box(false);
          buildSidebar(m, l, null);
          ScrollView side = m.scroll(l);
          side.setBackgroundColor(tema.panel);
          split.addView(
              side, m.dp(Diseno.lateral(m.getResources().getConfiguration().screenWidthDp)), F);
          View sep = new View(m.ui);
          sep.setBackgroundColor(tema.line);
          split.addView(sep, Math.max(1, m.dp(1)), F);
        }
        LinearLayout right = m.box(false);
        right.setBackgroundColor(tema.bg);
        m.flex(right, content);
        right.addView(progress, F, W);
        right.addView(footer, F, W);
        split.addView(right, new LinearLayout.LayoutParams(0, F, 1));
        m.flex(window, split);

        // 5. Status bar: "N items | 1 item selected, size" on start + Details/Icons toggles on end.
        m.rule(window);
        LinearLayout statusBar = m.box(true);
        statusBar.setBackgroundColor(tema.chrome);
        statusBar.setPaddingRelative(m.dp(12), m.dp(2), m.dp(8), m.dp(2));
        statusBar.setMinimumHeight(m.dp(36));
        status.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        status.setPadding(0, m.dp(4), m.dp(8), m.dp(4));
        m.flex(statusBar, status);

        viewButtons = m.box(true);
        for (int vMode : new int[] {1, 2}) {
          String iconKey = vMode == 1 ? Simbolo.LIST : Simbolo.ICONS;
          String desc = m.t(vMode == 1 ? R.string.cd_view_details : R.string.cd_view_icons);
          boolean active = requested == vMode;
          TextView btn = m.tool(iconKey, desc, active, true, () -> {
            m.mode = vMode;
            m.refresh();
          });
          btn.setCompoundDrawablesRelative(
              null, new Simbolo(iconKey, active ? tema.blue : tema.ink, m.dp(17)), null, null);
          btn.setPadding(0, m.dp(7), 0, 0);
          if (active)
            btn.setBackground(m.rounded(tema.tint, 4));
          viewButtons.addView(btn, new LinearLayout.LayoutParams(m.dp(34), m.dp(30)));
        }
        statusBar.addView(viewButtons, W, W);
        window.addView(statusBar, F, W);
      } else {
        // Fold closed: top Back + Path + More; scrollable command bar; search; content; bottom nav.
        LinearLayout top = m.box(true);
        top.setBackgroundColor(tema.chrome);
        top.setPaddingRelative(m.dp(4), m.dp(4), m.dp(4), m.dp(4));
        top.setMinimumHeight(m.dp(48));

        boolean canBack = !m.back.isEmpty() || canGoUp(m);
        TextView backBtn = m.tool(Simbolo.BACK, m.t(R.string.cd_back), false, canBack, () -> {
          if (!m.back.isEmpty())
            m.history(true);
          else
            goUp(m);
        });
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(m.dp(44), m.dp(44)));
        top.addView(backBtn);

        LinearLayout pathField = buildPathField(m, false);
        LinearLayout.LayoutParams pathLp = new LinearLayout.LayoutParams(0, W, 1f);
        pathLp.setMarginStart(m.dp(4));
        pathLp.setMarginEnd(m.dp(4));
        top.addView(pathField, pathLp);

        TextView moreBtn =
            m.tool(Simbolo.MORE, m.t(R.string.cd_more), false, true, () -> m.ops.menu(m.focus));
        moreBtn.setLayoutParams(new LinearLayout.LayoutParams(m.dp(44), m.dp(44)));
        top.addView(moreBtn);
        window.addView(top, F, W);
        m.rule(window);

        updateCommands = buildCommandBar(m, window, false, collection);

        LinearLayout searchWrap = m.box(true);
        searchWrap.setBackgroundColor(tema.chrome);
        searchWrap.setPadding(m.dp(8), m.dp(6), m.dp(8), m.dp(6));
        searchWrap.addView(searchField, F, W);
        window.addView(searchWrap, F, W);
        m.rule(window);

        m.flex(window, content);
        status.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        status.setPaddingRelative(m.dp(10), m.dp(4), m.dp(10), m.dp(4));
        window.addView(status, F, W);
        window.addView(progress, F, W);
        window.addView(footer, F, W);
        buildWin11BottomNav(m, window);
      }

      LinearLayout finalViewButtons = viewButtons;
      ch.root = window;
      ch.content = content;
      ch.status = status;
      ch.progress = progress;
      ch.footer = footer;
      ch.searchField = searchField;
      ch.onLoaded = () -> {
        updateCommands.run();
        if (m.archive != null && finalViewButtons != null)
          finalViewButtons.setVisibility(View.GONE);
      };
      ch.onSelectionChange = () -> {
        updateCommands.run();
        status.setText(formatWin11Status(m));
      };
      return ch;
    }
  }
}
