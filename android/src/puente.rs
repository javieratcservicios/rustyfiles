use super::*;
use std::ffi::{CString, c_void};
pub(crate) fn error_json(e: &anyhow::Error) -> Value {
    if let Some(app) = e.downcast_ref::<AppError>() {
        return json!({"error": app.code, "code": app.code, "args": app.args});
    }
    if let Some(io) = e.downcast_ref::<std::io::Error>() {
        let code = match io.raw_os_error() {
            Some(libc::ENOSPC) => "storage_full",
            Some(libc::EROFS) => "read_only_fs",
            Some(libc::ENOTEMPTY) => "directory_not_empty",
            _ => match io.kind() {
                std::io::ErrorKind::NotFound => "not_found",
                std::io::ErrorKind::PermissionDenied => "permission_denied",
                std::io::ErrorKind::AlreadyExists => "already_exists",
                _ => "io_error",
            },
        };
        let args = if matches!(code, "storage_full" | "read_only_fs" | "directory_not_empty") {
            vec![]
        } else {
            vec![io.to_string()]
        };
        return json!({"error": code, "code": code, "args": args});
    }
    let msg = e.to_string();
    json!({"error": msg, "code": "operation_failed", "args": [msg]})
}
// Pass UTF-8 byte[] over JNI instead of Modified UTF-8 jstring so supplementary code points survive intact.
#[unsafe(no_mangle)]
unsafe extern "C" fn operar(input: *const u8, len: usize) -> *mut std::ffi::c_char {
    std::panic::catch_unwind(|| {
        let bytes = unsafe { std::slice::from_raw_parts(input, len) };
        let response = match serde_json::from_slice(bytes)
            .map_err(anyhow::Error::from)
            .and_then(run)
        {
            Ok(v) => json!({"value":v}),
            Err(e) => error_json(&e),
        };
        CString::new(response.to_string()).unwrap().into_raw()
    })
    .unwrap_or(std::ptr::null_mut())
}
#[unsafe(no_mangle)]
unsafe extern "C" fn liberar(p: *mut std::ffi::c_char) {
    drop(unsafe { CString::from_raw(p) })
}
#[unsafe(no_mangle)]
extern "C" fn control_rust(_env: *mut c_void, _class: *mut c_void, cmd: i32) -> i64 {
    if cmd == 0 {
        DONE.store(0, Relaxed);
        STOP.store(false, Relaxed)
    }
    if cmd == 1 {
        STOP.store(true, Relaxed)
    }
    if cmd == 3 {
        QUERY.fetch_add(1, Relaxed);
    }
    DONE.load(Relaxed) as i64
}
