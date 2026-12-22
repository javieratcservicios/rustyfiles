package io.github.rustyfiles.android;
import java.io.IOException;

// Structured error carrying a stable code and positional parameters for localization.
final class ErrorCodigo extends IOException {
  final String code;
  final String[] args;

  ErrorCodigo(String code, String... args) {
    super(code);
    this.code = code;
    this.args = args == null ? new String[0] : args;
  }

  ErrorCodigo(String code, Throwable cause, String... args) {
    super(code, cause);
    this.code = code;
    this.args = args == null ? new String[0] : args;
  }
}
