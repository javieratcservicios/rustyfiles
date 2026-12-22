package io.github.rustyfiles.android;
import java.io.*;
import java.text.*;
import java.util.*;
class Entrada {
  static final String TYPE_FOLDER = "folder";
  static final String TYPE_FILE = "file";
  String group = "";
  String groupLabel = "";
  final File file;
  final boolean folder;
  final String name, date, ext, typeKey;
  final long size, time;
  final int level;
  Entrada(File f, boolean directory) {
    file = f;
    folder = directory;
    level = 0;
    size = time = 0;
    date = "";
    name = f.getName();
    ext = !folder && name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT) : "";
    typeKey = folder ? TYPE_FOLDER : ext.isEmpty() ? TYPE_FILE : ext;
  }
  Entrada(File f, int depth) {
    this(f, depth, Locale.getDefault());
  }
  Entrada(File f, int depth, Locale locale) {
    file = f;
    folder = f.isDirectory();
    name = f.getName();
    level = depth;
    size = f.length();
    time = f.lastModified();
    date = DateFormat.getDateInstance(DateFormat.SHORT, locale).format(new Date(time));
    ext = !folder && name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT) : "";
    typeKey = folder ? TYPE_FOLDER : ext.isEmpty() ? TYPE_FILE : ext;
  }
}
