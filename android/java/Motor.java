package io.github.rustyfiles.android;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
final class Motor {
  static {
    System.loadLibrary("carpetas");
  }
  static native long control(int cmd);
  private static native byte[] run(byte[] data);
  static Object call(String op, File src, String dest, String policy) throws Exception {
    JSONArray a = new JSONArray().put(op).put(src.getAbsolutePath()).put(dest).put(policy);
    byte[] result = run(a.toString().getBytes(StandardCharsets.UTF_8));
    if (result == null)
      throw new ErrorCodigo("engine_internal_error");
    JSONObject obj = new JSONObject(new String(result, StandardCharsets.UTF_8));
    if (obj.has("code")) {
      JSONArray arr = obj.optJSONArray("args");
      String[] params = new String[arr == null ? 0 : arr.length()];
      for (int i = 0; i < params.length; i++) params[i] = arr.optString(i, "");
      throw new ErrorCodigo(obj.getString("code"), params);
    }
    if (obj.has("error"))
      throw new ErrorCodigo("operation_failed", obj.getString("error"));
    return obj.get("value");
  }
}
