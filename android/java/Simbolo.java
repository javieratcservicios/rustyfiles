package io.github.rustyfiles.android;
import android.graphics.*;
import android.graphics.drawable.Drawable;

final class Simbolo extends Drawable {
  static final String DOT = "dot";
  static final String MENU = "menu";
  static final String SIDEBAR = "sidebar";
  static final String PHONE = "phone";
  static final String RECENT = "recent";
  static final String FAVORITES = "favorites";
  static final String TAGS = "tags";
  static final String PROJECTS = "projects";
  static final String WORK = "work";
  static final String WHATSAPP = "whatsapp";
  static final String VIDEOS = "videos";
  static final String NEW_FOLDER = "new_folder";
  static final String BROWSE = "browse";
  static final String BACK = "back";
  static final String FORWARD = "forward";
  static final String COLUMNS = "columns";
  static final String LIST = "list";
  static final String ICONS = "icons";
  static final String SORT = "sort";
  static final String SHARE = "share";
  static final String MORE = "more";
  static final String SEARCH = "search";
  static final String CLOSE = "close";
  static final String DOWNLOADS = "downloads";
  static final String CAMERA = "camera";
  static final String GALLERY = "gallery";
  static final String PICTURES = "pictures";
  static final String MOVIES = "movies";
  static final String MUSIC = "music";
  static final String DOCUMENTS = "documents";
  static final String TRASH = "trash";
  static final String DRIVE = "drive";
  static final String FOLDER = "folder";
  static final String HOME = "home";
  static final String UP = "up";
  static final String REFRESH = "refresh";
  static final String CUT = "cut";
  static final String COPY = "copy";
  static final String PASTE = "paste";
  static final String RENAME = "rename";
  static final String VIEW = "view";
  static final String PIN = "pin";
  static final String PLUS = "plus";
  static final String MORE_HORIZ = "more_horiz";
  static final String UNDO = "undo";
  static final String REDO = "redo";
  static final String SELECT = "select";
  static final String INFO = "info";
  static final String EYE = "eye";
  static final String OPEN = "open";
  static final String EXTRACT = "extract";
  static final String COMPRESS = "compress";
  static final String APPEARANCE = "appearance";
  static final String DUPLICATE = "duplicate";
  static final String RESTORE = "restore";
  static final String NEW_TAB = "new_tab";
  static final String GROUP = "group";

  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  final String kind;
  Simbolo(String kind, int color, int size) {
    this.kind = kind == null ? FOLDER : kind;
    p.setColor(color);
    p.setStrokeWidth(1.8f);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
    setBounds(0, 0, size, size);
  }
  void line(Canvas c, float... a) {
    Path path = new Path();
    path.moveTo(a[0], a[1]);
    for (int i = 2; i < a.length; i += 2) path.lineTo(a[i], a[i + 1]);
    c.drawPath(path, p);
  }
  public void draw(Canvas c) {
    c.save();
    c.translate(getBounds().left, getBounds().top);
    c.scale(getBounds().width() / 24f, getBounds().height() / 24f);
    switch (kind) {
      case DOT:
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(12, 12, 7, p);
        break;
      case MENU:
        for (int y = 6; y <= 18; y += 6) line(c, 3, y, 21, y);
        break;
      case SIDEBAR:
        c.drawRoundRect(2, 4, 22, 20, 3, 3, p);
        line(c, 9, 7, 9, 17);
        break;
      case PHONE:
        c.drawRoundRect(6, 2, 18, 22, 2, 2, p);
        line(c, 11, 19, 13, 19);
        break;
      case RECENT:
        c.drawCircle(12, 12, 10, p);
        line(c, 12, 6, 12, 12, 17, 15);
        break;
      case FAVORITES:
        line(c, 12, 2, 15, 9, 22, 9, 17, 14, 19, 22, 12, 18, 5, 22, 7, 14, 2, 9, 9, 9, 12, 2);
        break;
      case TAGS:
        line(c, 2, 14, 14, 2, 22, 2, 22, 10, 10, 22, 2, 14);
        c.drawCircle(17, 7, 1, p);
        break;
      case PROJECTS:
        line(c, 12, 2, 12, 4);
        c.drawCircle(12, 7, 3, p);
        line(c, 10, 10, 4, 22);
        line(c, 14, 10, 20, 22);
        line(c, 8, 15, 16, 15);
        break;
      case WORK:
        c.drawRoundRect(2, 7, 22, 20, 3, 3, p);
        line(c, 8, 7, 8, 4, 16, 4, 16, 7);
        line(c, 2, 13, 22, 13);
        line(c, 12, 12, 12, 15);
        break;
      case WHATSAPP:
        c.drawOval(2, 3, 22, 19, p);
        line(c, 5, 16, 3, 22, 10, 19);
        for (int x = 7; x <= 17; x += 5) c.drawPoint(x, 11, p);
        break;
      case VIDEOS:
        c.drawRoundRect(2, 5, 22, 19, 4, 4, p);
        line(c, 10, 9, 15, 12, 10, 15, 10, 9);
        break;
      case NEW_FOLDER:
      case BROWSE:
        if (kind.equals(BROWSE))
          p.setStyle(Paint.Style.FILL);
        line(c, 2, 6, 2, 19, 3, 21, 21, 21, 23, 19, 23, 8, 21, 6, 12, 6, 9, 4, 4, 4, 2, 6);
        if (kind.equals(NEW_FOLDER)) {
          line(c, 10, 14, 16, 14);
          line(c, 13, 11, 13, 17);
        }
        break;
      case BACK:
        line(c, 15, 4, 7, 12, 15, 20);
        break;
      case FORWARD:
        line(c, 9, 4, 17, 12, 9, 20);
        break;
      case COLUMNS:
        c.drawRoundRect(2, 4, 22, 20, 2, 2, p);
        line(c, 9, 4, 9, 20);
        line(c, 15, 4, 15, 20);
        break;
      case LIST:
        for (int y = 6; y <= 18; y += 6) {
          line(c, 3, y, 5, y);
          line(c, 9, y, 21, y);
        }
        break;
      case ICONS:
        for (int x : new int[] {3, 14})
          for (int y : new int[] {3, 14}) c.drawRoundRect(x, y, x + 7, y + 7, 1, 1, p);
        break;
      case SORT:
        line(c, 3, 6, 15, 6);
        line(c, 3, 12, 12, 12);
        line(c, 3, 18, 8, 18);
        line(c, 18, 9, 18, 20);
        line(c, 14, 16, 18, 20, 22, 16);
        break;
      case SHARE:
        line(c, 5, 10, 5, 21, 19, 21, 19, 10);
        line(c, 12, 14, 12, 2);
        line(c, 7, 7, 12, 2, 17, 7);
        break;
      case MORE:
        for (int y = 5; y <= 19; y += 7) c.drawCircle(12, y, 1, p);
        break;
      case SEARCH:
        c.drawCircle(10, 10, 7, p);
        line(c, 15, 15, 21, 21);
        break;
      case CLOSE:
        line(c, 5, 5, 19, 19);
        line(c, 19, 5, 5, 19);
        break;
      case DOWNLOADS:
        line(c, 12, 3, 12, 16);
        line(c, 6, 10, 12, 16, 18, 10);
        line(c, 4, 20, 20, 20);
        break;
      case CAMERA:
        line(c, 2, 7, 7, 7, 9, 4, 15, 4, 17, 7, 22, 7, 22, 20, 2, 20, 2, 7);
        c.drawCircle(12, 13, 4, p);
        break;
      case GALLERY:
      case PICTURES:
        c.drawRoundRect(2, 4, 22, 20, 2, 2, p);
        line(c, 3, 17, 9, 11, 13, 15, 16, 12, 21, 17);
        c.drawCircle(16, 8, 1, p);
        break;
      case MOVIES:
        c.drawRoundRect(2, 6, 16, 18, 2, 2, p);
        line(c, 16, 10, 22, 6, 22, 18, 16, 14);
        break;
      case MUSIC:
        line(c, 8, 17, 8, 6, 20, 3, 20, 14);
        c.drawCircle(5, 17, 3, p);
        c.drawCircle(17, 14, 3, p);
        break;
      case DOCUMENTS:
        line(c, 5, 2, 14, 2, 19, 7, 19, 22, 5, 22, 5, 2);
        line(c, 9, 11, 15, 11);
        line(c, 9, 15, 15, 15);
        break;
      case TRASH:
        line(c, 5, 6, 7, 21, 17, 21, 19, 6);
        line(c, 3, 6, 21, 6);
        line(c, 9, 3, 15, 3);
        break;
      case DRIVE:
        c.drawRoundRect(2, 5, 22, 19, 3, 3, p);
        line(c, 3, 13, 21, 13);
        line(c, 16, 16, 18, 16);
        break;
      case HOME:
        line(c, 3, 11, 12, 3, 21, 11);
        line(c, 5, 10, 5, 20, 19, 20, 19, 10);
        line(c, 10, 20, 10, 14, 14, 14, 14, 20);
        break;
      case UP:
        line(c, 12, 19, 12, 5);
        line(c, 6, 11, 12, 5, 18, 11);
        break;
      case REFRESH:
        c.drawArc(4, 4, 20, 20, 35, 290, false, p);
        line(c, 15, 4, 20, 4, 20, 9);
        break;
      case CUT:
        c.drawCircle(6, 7, 3, p);
        c.drawCircle(6, 17, 3, p);
        line(c, 8.5f, 8.5f, 20, 18);
        line(c, 8.5f, 15.5f, 20, 6);
        break;
      case COPY:
        c.drawRoundRect(8, 7, 20, 21, 2, 2, p);
        line(c, 15, 7, 15, 4, 5, 4, 5, 17, 8, 17);
        break;
      case PASTE:
        c.drawRoundRect(5, 5, 19, 21, 2, 2, p);
        c.drawRoundRect(9, 2, 15, 6, 1, 1, p);
        line(c, 9, 11, 15, 11);
        line(c, 9, 15, 15, 15);
        break;
      case RENAME:
        line(c, 4, 20, 8, 19, 19, 8, 16, 5, 5, 16, 4, 20);
        line(c, 14, 7, 17, 10);
        break;
      case VIEW:
        c.drawRoundRect(3, 4, 21, 20, 2, 2, p);
        line(c, 3, 10, 21, 10);
        line(c, 10, 10, 10, 20);
        break;
      case PIN:
        line(c, 14, 3, 21, 10, 17, 12, 12, 17, 10, 13, 4, 20);
        line(c, 10, 13, 7, 10, 12, 7, 14, 3);
        break;
      case PLUS:
        line(c, 12, 5, 12, 19);
        line(c, 5, 12, 19, 12);
        break;
      case MORE_HORIZ:
        for (int x = 5; x <= 19; x += 7) c.drawCircle(x, 12, 1, p);
        break;
      case UNDO:
        line(c, 9, 6, 4, 11, 9, 16);
        c.drawArc(5, 11, 20, 22, -90, 165, false, p);
        break;
      case REDO:
        line(c, 15, 6, 20, 11, 15, 16);
        c.drawArc(4, 11, 19, 22, -90, -165, false, p);
        break;
      case SELECT:
        c.drawRoundRect(3, 3, 21, 21, 3, 3, p);
        line(c, 7, 12, 11, 16, 17, 8);
        break;
      case INFO:
        c.drawCircle(12, 12, 9, p);
        line(c, 12, 11, 12, 17);
        c.drawCircle(12, 8, .7f, p);
        break;
      case EYE:
        c.drawArc(2, 6, 22, 18, 0, 180, false, p);
        c.drawArc(2, 6, 22, 18, 180, 180, false, p);
        c.drawCircle(12, 12, 3, p);
        break;
      case OPEN:
        line(c, 14, 4, 20, 4, 20, 10);
        line(c, 11, 13, 20, 4);
        line(c, 18, 14, 18, 20, 4, 20, 4, 6, 10, 6);
        break;
      case EXTRACT:
        c.drawRoundRect(3, 10, 21, 21, 2, 2, p);
        line(c, 12, 15, 12, 3);
        line(c, 8, 7, 12, 3, 16, 7);
        break;
      case COMPRESS:
        c.drawRoundRect(3, 4, 21, 20, 2, 2, p);
        line(c, 12, 4, 12, 20);
        line(c, 10, 8, 14, 8);
        line(c, 10, 12, 14, 12);
        line(c, 10, 16, 14, 16);
        break;
      case APPEARANCE:
        c.drawCircle(12, 12, 9, p);
        c.drawArc(12 - 9, 12 - 9, 12 + 9, 12 + 9, -90, 180, true, p);
        line(c, 12, 3, 12, 21);
        break;
      case DUPLICATE:
        c.drawRoundRect(8, 7, 20, 21, 2, 2, p);
        line(c, 15, 7, 15, 4, 5, 4, 5, 17, 8, 17);
        line(c, 11, 14, 17, 14);
        line(c, 14, 11, 14, 17);
        break;
      case RESTORE:
        c.drawArc(4, 4, 20, 20, -145, -290, false, p);
        line(c, 9, 4, 4, 4, 4, 9);
        break;
      case NEW_TAB:
        c.drawRoundRect(3, 5, 21, 19, 2, 2, p);
        line(c, 9, 12, 15, 12);
        line(c, 12, 9, 12, 15);
        break;
      case GROUP:
        line(c, 3, 6, 21, 6);
        line(c, 6, 11, 18, 11);
        line(c, 3, 16, 21, 16);
        line(c, 6, 20, 18, 20);
        break;
      default:
        line(c, 2, 5, 9, 5, 12, 8, 22, 8, 22, 20, 2, 20, 2, 5);
        line(c, 2, 11, 22, 11);
    }
    c.restore();
  }
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
  public void setAlpha(int a) {
    p.setAlpha(a);
  }
  public void setColorFilter(ColorFilter f) {
    p.setColorFilter(f);
  }
}
