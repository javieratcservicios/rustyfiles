package io.github.rustyfiles.android;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;

// Verify localization completeness, parameter parity, absence of hardcoded visible UI text,
// and absence of logic depending on translated strings.
class Idiomas {
  // Short, explicit whitelist of symbol/punctuation-only literals allowed in UI calls.
  private static final Set<String> ALLOWED_UI_LITERALS = Set.of(
      "", "×", "+", "▾", "▸", "›", "…", "—", "● ", "PDF", "\n", " | ", "·");

  private static String stripComments(String src) {
    StringBuilder out = new StringBuilder(src.length());
    int n = src.length();
    boolean inString = false, inChar = false;
    for (int i = 0; i < n; i++) {
      char c = src.charAt(i);
      char next = i + 1 < n ? src.charAt(i + 1) : 0;
      if (!inString && !inChar && c == '/' && next == '/') {
        while (i < n && src.charAt(i) != '\n') i++;
        if (i < n)
          out.append('\n');
        continue;
      }
      if (!inString && !inChar && c == '/' && next == '*') {
        i += 2;
        while (i + 1 < n && !(src.charAt(i) == '*' && src.charAt(i + 1) == '/')) {
          if (src.charAt(i) == '\n')
            out.append('\n');
          i++;
        }
        i++;
        continue;
      }
      if (c == '\\' && (inString || inChar) && i + 1 < n) {
        out.append(c).append(next);
        i++;
        continue;
      }
      if (c == '"' && !inChar)
        inString = !inString;
      else if (c == '\'' && !inString)
        inChar = !inChar;
      out.append(c);
    }
    return out.toString();
  }

  private static List<String> formatSpecifiers(String text) {
    List<String> specs = new ArrayList<>();
    Matcher m = Pattern.compile("%(\\d+\\$)?[,0-9.-]*[a-zA-Z]").matcher(text);
    while (m.find()) {
      String token = m.group();
      if (!token.equals("%%"))
        specs.add(token);
    }
    Collections.sort(specs);
    return specs;
  }

  private static void parseResources(
      Path xml, Map<String, String> strings, Map<String, Map<String, String>> plurals)
      throws Exception {
    Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.toFile());
    NodeList strNodes = doc.getElementsByTagName("string");
    for (int i = 0; i < strNodes.getLength(); i++) {
      Element el = (Element) strNodes.item(i);
      String name = el.getAttribute("name");
      String val = el.getTextContent();
      assert !name.isEmpty() && !val.isEmpty() : "Empty string in " + xml + ": " + name;
      assert strings.put(name, val) == null : "Duplicate string key in " + xml + ": " + name;
    }
    NodeList plurNodes = doc.getElementsByTagName("plurals");
    for (int i = 0; i < plurNodes.getLength(); i++) {
      Element el = (Element) plurNodes.item(i);
      String name = el.getAttribute("name");
      Map<String, String> items = new LinkedHashMap<>();
      NodeList itemNodes = el.getElementsByTagName("item");
      for (int j = 0; j < itemNodes.getLength(); j++) {
        Element it = (Element) itemNodes.item(j);
        String qty = it.getAttribute("quantity");
        String val = it.getTextContent();
        assert !qty.isEmpty() && !val.isEmpty() : "Empty plural item in " + xml + ": " + name;
        items.put(qty, val);
      }
      assert items.containsKey("one") && items.containsKey("other")
          : "Plural missing one/other in " + xml + ": " + name;
      assert plurals.put(name, items) == null : "Duplicate plural key in " + xml + ": " + name;
    }
  }

  private static String unescapeJavaLiteral(String raw) {
    return raw.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\");
  }

  public static void main(String[] args) throws Exception {
    Path base = Paths.get(System.getenv().getOrDefault("CARPETAS_PRUEBAS", ".")).toAbsolutePath();

    // 1. Verify strings.xml and values-es/strings.xml key and format specifier parity.
    Map<String, String> enStrings = new LinkedHashMap<>(), esStrings = new LinkedHashMap<>();
    Map<String, Map<String, String>> enPlurals = new LinkedHashMap<>(),
                                     esPlurals = new LinkedHashMap<>();
    parseResources(base.resolve("res/values/strings.xml"), enStrings, enPlurals);
    parseResources(base.resolve("res/values-es/strings.xml"), esStrings, esPlurals);

    assert enStrings.keySet().equals(esStrings.keySet())
        : "String key mismatch: en-es=" + diff(enStrings.keySet(), esStrings.keySet())
            + " es-en=" + diff(esStrings.keySet(), enStrings.keySet());
    assert enPlurals.keySet().equals(esPlurals.keySet())
        : "Plurals key mismatch: en-es=" + diff(enPlurals.keySet(), esPlurals.keySet())
            + " es-en=" + diff(esPlurals.keySet(), enPlurals.keySet());

    for (String key : enStrings.keySet()) {
      List<String> enSpecs = formatSpecifiers(enStrings.get(key));
      List<String> esSpecs = formatSpecifiers(esStrings.get(key));
      assert enSpecs.equals(esSpecs)
          : "Format spec mismatch for string " + key + ": en=" + enSpecs + " es=" + esSpecs;
      for (String spec : enSpecs)
        assert spec.contains("$") : "Non-positional format specifier in " + key + ": " + spec;
    }
    for (String key : enPlurals.keySet()) {
      for (String qty : List.of("one", "other")) {
        List<String> enSpecs = formatSpecifiers(enPlurals.get(key).get(qty));
        List<String> esSpecs = formatSpecifiers(esPlurals.get(key).get(qty));
        assert enSpecs.equals(esSpecs)
            : "Format spec mismatch for plural " + key + "[" + qty + "]: en=" + enSpecs
                + " es=" + esSpecs;
      }
    }

    // 2. Verify locales_config.xml and AndroidManifest.xml.
    String localesXml = Files.readString(base.resolve("res/xml/locales_config.xml"), StandardCharsets.UTF_8);
    assert localesXml.contains("android:name=\"en\"") && localesXml.contains("android:name=\"es\"")
        : "locales_config.xml must declare en and es";
    String manifest = Files.readString(base.resolve("AndroidManifest.xml"), StandardCharsets.UTF_8);
    assert manifest.contains("android:versionCode=\"8\"")
        && manifest.contains("android:versionName=\"1.5\"")
        && manifest.contains("android:label=\"@string/app_name\"")
        && manifest.contains("android:localeConfig=\"@xml/locales_config\"")
        && manifest.contains("android:supportsRtl=\"true\"")
        && manifest.contains("locale") && manifest.contains("layoutDirection")
        : "AndroidManifest.xml missing version or i18n attributes";

    // 3. Verify all Java files: R.string/R.plurals references, no hardcoded UI text,
    //    no Gravity.LEFT/RIGHT, no setCompoundDrawables(, and all ErrorCodigo keys exist.
    Pattern rStringPat = Pattern.compile("R\\.string\\.([a-z0-9_]+)");
    Pattern rPluralsPat = Pattern.compile("R\\.plurals\\.([a-z0-9_]+)");
    Pattern uiCallLiteral = Pattern.compile(
        "\\b(?:title|label|button|msg|section|item|action|primaryAction|setText|setHint"
        + "|setContentDescription|new\\s+Sheet|input|job|setContentTitle"
        + "|new\\s+IOException)\\s*\\(\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    Pattern uiSecondArgLiteral = Pattern.compile(
        "\\b(?:estiloCampo|createChooser|new\\s+NotificationChannel)\\s*\\([^,)]+,\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    Pattern errorCodeJava = Pattern.compile("new\\s+ErrorCodigo\\(\\s*\"([a-z0-9_]+)\"");

    List<Path> javaFiles = new ArrayList<>();
    try (var stream = Files.list(base.resolve("java"))) {
      stream.filter(p -> p.toString().endsWith(".java")).forEach(javaFiles::add);
    }
    assert !javaFiles.isEmpty();

    for (Path file : javaFiles) {
      String name = file.getFileName().toString();
      String code = stripComments(Files.readString(file, StandardCharsets.UTF_8));

      Matcher mStr = rStringPat.matcher(code);
      while (mStr.find()) {
        String key = mStr.group(1);
        assert enStrings.containsKey(key) : name + " references missing R.string." + key;
      }
      Matcher mPl = rPluralsPat.matcher(code);
      while (mPl.find()) {
        String key = mPl.group(1);
        assert enPlurals.containsKey(key) : name + " references missing R.plurals." + key;
      }

      Matcher mLit = uiCallLiteral.matcher(code);
      while (mLit.find()) {
        String lit = unescapeJavaLiteral(mLit.group(1));
        assert ALLOWED_UI_LITERALS.contains(lit)
            : "Hardcoded UI text in " + name + ": \"" + lit + "\" (" + mLit.group(0) + ")";
      }
      Matcher mLit2 = uiSecondArgLiteral.matcher(code);
      while (mLit2.find()) {
        String lit = unescapeJavaLiteral(mLit2.group(1));
        assert ALLOWED_UI_LITERALS.contains(lit)
            : "Hardcoded UI text in " + name + ": \"" + lit + "\" (" + mLit2.group(0) + ")";
      }

      Matcher mErr = errorCodeJava.matcher(code);
      while (mErr.find()) {
        String errKey = "err_" + mErr.group(1);
        assert enStrings.containsKey(errKey)
            : "Missing translation key " + errKey + " for Java ErrorCodigo in " + name;
      }

      assert !code.contains("Gravity.LEFT") && !code.contains("Gravity.RIGHT")
          : "Use Gravity.START/END instead of LEFT/RIGHT in " + name;
      assert !code.contains("setCompoundDrawables(")
          : "Use setCompoundDrawablesRelative( instead of setCompoundDrawables( in " + name;
    }

    // 4. Verify Rust error codes all map to translated strings.
    Pattern rustErrPat = Pattern.compile("err_(?:code|args)\\(\\s*\"([a-z0-9_]+)\"");
    try (var stream = Files.list(base.resolve("src"))) {
      for (Path rs : stream.filter(p -> p.toString().endsWith(".rs")
               && !p.getFileName().toString().equals("tests.rs")).toArray(Path[]::new)) {
        String code = Files.readString(rs, StandardCharsets.UTF_8);
        Matcher m = rustErrPat.matcher(code);
        while (m.find()) {
          String errKey = "err_" + m.group(1);
          assert enStrings.containsKey(errKey)
              : "Missing translation key " + errKey + " for Rust error in " + rs.getFileName();
        }
      }
    }

    // 5. Verify internal keys do not depend on translated text.
    for (String diskName : List.of("Download", "Downloads", "Documents", "Pictures", "Camera",
             "Movies", "Videos", "Music", "Screenshots", "Recordings", "Ringtones", "Projects",
             "Work", "DCIM", "WhatsApp")) {
      String k = Diseno.carpetaConocida(diskName);
      assert k.matches("[a-z_]*") : "Non-ASCII known folder key: " + k;
      String s = Diseno.simbolo(diskName);
      assert s.matches("[a-z_]*") : "Non-ASCII symbol key: " + s;
    }
    assert Estado.grupo(3, "", 0, 0).equals(Estado.SIZE_SMALL);
    assert Estado.grupo(3, "", 0, 2_000_000).equals(Estado.SIZE_MEDIUM);
    assert Estado.grupo(3, "", 0, 200_000_000).equals(Estado.SIZE_LARGE);
    String marcoCode = stripComments(
        Files.readString(base.resolve("java/Marco.java"), StandardCharsets.UTF_8));
    assert !marcoCode.contains("getText().toString()")
        || !marcoCode.contains("Aceptar")
        : "Marco.java must not inspect translated button text for logic";

    System.out.println("Idiomas: " + enStrings.size() + " strings, " + enPlurals.size()
        + " plurals verified (en/es parity, no hardcoded UI text, stable internal keys)");
  }

  private static Set<String> diff(Set<String> a, Set<String> b) {
    Set<String> r = new TreeSet<>(a);
    r.removeAll(b);
    return r;
  }
}
