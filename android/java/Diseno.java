package io.github.rustyfiles.android;
import java.util.*;
class Diseno {
  static boolean abierto(int ancho) {
    return ancho >= 650;
  }
  static int lateral(int ancho) {
    return Math.round(ancho * .312f);
  }
  static int columnas(int ancho) {
    return Math.max(3, ancho / 164);
  }
  static int anchoColumna(boolean wide, int col) {
    if (wide)
      return 100;
    return col == 2 ? 66 : col == 3 ? 54 : 60;
  }
  static String carpetaConocida(String n) {
    switch (n) {
      case "Download":
      case "Downloads":
        return "downloads";
      case "Documents":
        return "documents";
      case "Pictures":
        return "pictures";
      case "Camera":
        return "camera";
      case "Movies":
      case "Videos":
        return "videos";
      case "Music":
        return "music";
      case "Screenshots":
        return "screenshots";
      case "Recordings":
        return "recordings";
      case "Ringtones":
        return "ringtones";
      case "Projects":
        return "projects";
      case "Work":
        return "work";
      default:
        return "";
    }
  }
  static String simbolo(String n) {
    String key = carpetaConocida(n);
    switch (key) {
      case "screenshots":
        return "pictures";
      case "ringtones":
      case "recordings":
        return "music";
      case "camera":
      case "downloads":
      case "documents":
      case "pictures":
      case "music":
      case "projects":
      case "work":
      case "videos":
        return key;
      default:
        break;
    }
    switch (n) {
      case "DCIM":
        return "camera";
      case "Podcasts":
        return "music";
      case "WhatsApp":
        return "whatsapp";
      case "Trabajo":
        return "work";
      case "Proyectos":
        return "projects";
      default:
        return "";
    }
  }
  static int contar(String[] children, boolean hidden) {
    int total = 0;
    for (String child : children)
      if (Reglas.visible(child, hidden))
        total++;
    return total;
  }
}
