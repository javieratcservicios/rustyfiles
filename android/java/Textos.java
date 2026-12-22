package io.github.rustyfiles.android;
import android.content.Context;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Localized formatting and error code translation using Android resources.
final class Textos {
  static Locale locale(Context ctx) {
    android.os.LocaleList list = ctx.getResources().getConfiguration().getLocales();
    return list.isEmpty() ? Locale.getDefault() : list.get(0);
  }

  static String fecha(Context ctx, long time) {
    return DateFormat.getDateInstance(DateFormat.SHORT, locale(ctx)).format(new Date(time));
  }

  static String mes(Context ctx, long time) {
    Locale loc = locale(ctx);
    String pattern = android.text.format.DateFormat.getBestDateTimePattern(loc, "yMMM");
    return new SimpleDateFormat(pattern, loc).format(new Date(time));
  }

  static String carpetaConocida(Context ctx, String diskName) {
    switch (Diseno.carpetaConocida(diskName)) {
      case "downloads":
        return ctx.getString(R.string.folder_downloads);
      case "documents":
        return ctx.getString(R.string.folder_documents);
      case "pictures":
        return ctx.getString(R.string.folder_pictures);
      case "camera":
        return ctx.getString(R.string.folder_camera);
      case "videos":
        return ctx.getString(R.string.folder_videos);
      case "music":
        return ctx.getString(R.string.folder_music);
      case "screenshots":
        return ctx.getString(R.string.folder_screenshots);
      case "recordings":
        return ctx.getString(R.string.folder_recordings);
      case "ringtones":
        return ctx.getString(R.string.folder_ringtones);
      case "projects":
        return ctx.getString(R.string.folder_projects);
      case "work":
        return ctx.getString(R.string.folder_work);
      default:
        return diskName;
    }
  }

  static String tipoEntrada(Context ctx, Entrada a) {
    if (a.folder)
      return ctx.getString(R.string.type_folder);
    return a.ext.isEmpty() ? ctx.getString(R.string.type_file) : a.ext;
  }

  static String grupoEtiqueta(Context ctx, int g, Entrada a) {
    if (g == 1)
      return tipoEntrada(ctx, a);
    if (g == 2)
      return mes(ctx, a.time);
    if (g == 3) {
      String key = Estado.grupo(3, a.typeKey, a.time, a.size);
      if (Estado.SIZE_SMALL.equals(key))
        return ctx.getString(R.string.group_size_small);
      if (Estado.SIZE_MEDIUM.equals(key))
        return ctx.getString(R.string.group_size_medium);
      return ctx.getString(R.string.group_size_large);
    }
    return "";
  }

  static String modoTema(Context ctx, String modo) {
    String m = Tema.normalizar(modo);
    if (Tema.OSCURO.equals(m))
      return ctx.getString(R.string.theme_dark);
    if (Tema.AUTO.equals(m))
      return ctx.getString(R.string.theme_auto);
    return ctx.getString(R.string.theme_light);
  }

  static String estiloTema(Context ctx, String estilo) {
    return Tema.WIN11.equals(Tema.normalizarEstilo(estilo))
        ? ctx.getString(R.string.style_win11)
        : ctx.getString(R.string.style_mac);
  }

  static String elementos(Context ctx, int n) {
    return ctx.getResources().getQuantityString(R.plurals.item_count, n, n);
  }

  static String seleccionados(Context ctx, int n) {
    return ctx.getResources().getQuantityString(R.plurals.selected_count, n, n);
  }

  static String procesados(Context ctx, int n) {
    return ctx.getResources().getQuantityString(R.plurals.processed_count, n, n);
  }

  static String procesando(Context ctx, int n) {
    return ctx.getResources().getQuantityString(R.plurals.processing_items, n, n);
  }

  private static String arg(String[] args, int i) {
    return i < args.length && args[i] != null ? args[i] : "";
  }

  static String error(Context ctx, Throwable e) {
    if (e instanceof ErrorCodigo) {
      ErrorCodigo ec = (ErrorCodigo) e;
      String[] a = ec.args;
      switch (ec.code) {
        case "canceled":
          return ctx.getString(R.string.err_canceled);
        case "invalid_path":
          return ctx.getString(R.string.err_invalid_path);
        case "restricted_folder":
          return ctx.getString(R.string.err_restricted_folder);
        case "symlink_not_allowed":
          return ctx.getString(R.string.err_symlink_not_allowed);
        case "unsupported_type":
          return ctx.getString(R.string.err_unsupported_type);
        case "size_mismatch":
          return ctx.getString(R.string.err_size_mismatch);
        case "verification_failed":
          return ctx.getString(R.string.err_verification_failed);
        case "replace_recovery_failed":
          return ctx.getString(R.string.err_replace_recovery_failed, arg(a, 0), arg(a, 1), arg(a, 2));
        case "invalid_request":
          return ctx.getString(R.string.err_invalid_request);
        case "search_canceled":
          return ctx.getString(R.string.err_search_canceled);
        case "paths_overlap":
          return ctx.getString(R.string.err_paths_overlap);
        case "same_file":
          return ctx.getString(R.string.err_same_file);
        case "folder_contains_destination":
          return ctx.getString(R.string.err_folder_contains_destination);
        case "unsafe_archive_path":
          return ctx.getString(R.string.err_unsafe_archive_path);
        case "unknown_format":
          return ctx.getString(R.string.err_unknown_format);
        case "no_items_selected":
          return ctx.getString(R.string.err_no_items_selected);
        case "source_changed":
          return ctx.getString(R.string.err_source_changed);
        case "folder_modified":
          return ctx.getString(R.string.err_folder_modified);
        case "file_modified_copy_kept":
          return ctx.getString(R.string.err_file_modified_copy_kept);
        case "not_found":
          return ctx.getString(R.string.err_not_found, arg(a, 0));
        case "permission_denied":
          return ctx.getString(R.string.err_permission_denied, arg(a, 0));
        case "already_exists":
          return ctx.getString(R.string.err_already_exists, arg(a, 0));
        case "storage_full":
          return ctx.getString(R.string.err_storage_full);
        case "read_only_fs":
          return ctx.getString(R.string.err_read_only_fs);
        case "directory_not_empty":
          return ctx.getString(R.string.err_directory_not_empty);
        case "io_error":
          return ctx.getString(R.string.err_io_error, arg(a, 0));
        case "operation_failed":
          return ctx.getString(R.string.err_operation_failed, arg(a, 0));
        case "engine_internal_error":
          return ctx.getString(R.string.err_engine_internal_error);
        case "volume_unavailable":
          return ctx.getString(R.string.err_volume_unavailable);
        case "invalid_trash":
          return ctx.getString(R.string.err_invalid_trash);
        case "trash_prepare_failed":
          return ctx.getString(R.string.err_trash_prepare_failed);
        case "corrupt_restore_path":
          return ctx.getString(R.string.err_corrupt_restore_path);
        case "wrong_volume":
          return ctx.getString(R.string.err_wrong_volume);
        case "invalid_duplicate_or_busy_name":
          return ctx.getString(R.string.err_invalid_duplicate_or_busy_name, arg(a, 0));
        case "select_parent_folder_only":
          return ctx.getString(R.string.err_select_parent_folder_only);
        case "pending_recovery":
          return ctx.getString(R.string.err_pending_recovery, arg(a, 0));
        case "item_no_longer_available":
          return ctx.getString(R.string.err_item_no_longer_available, arg(a, 0));
        case "inaccessible_folder":
          return ctx.getString(R.string.err_inaccessible_folder);
        case "content_changed_unmodified":
          return ctx.getString(R.string.err_content_changed_unmodified);
        case "folder_not_empty":
          return ctx.getString(R.string.err_folder_not_empty);
        case "destination_busy_or_invalid":
          return ctx.getString(R.string.err_destination_busy_or_invalid, arg(a, 0));
        case "destination_busy":
          return ctx.getString(R.string.err_destination_busy, arg(a, 0));
        case "media_index_unavailable":
          return ctx.getString(R.string.err_media_index_unavailable);
        case "window_closed":
          return ctx.getString(R.string.err_window_closed);
        case "destination_unavailable":
          return ctx.getString(R.string.err_destination_unavailable);
        case "completed_operations_kept":
          return ctx.getString(R.string.err_completed_operations_kept);
        case "previous_changes_kept":
          return ctx.getString(R.string.err_previous_changes_kept);
        case "cannot_read_folder":
          return ctx.getString(R.string.err_cannot_read_folder, arg(a, 0));
        default:
          return ctx.getString(R.string.err_generic, ec.code);
      }
    }
    String msg = e.getMessage();
    return ctx.getString(R.string.err_generic, msg == null ? e.getClass().getSimpleName() : msg);
  }
}
