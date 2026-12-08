package com.banamex.app.utils;

/** Utilidades de texto que comparten varias clases. */
public final class TextUtils {

  /** No se instancia. */
  private TextUtils() {}

  /**
   * Indica si el texto tiene contenido, es decir, algo más que espacios en blanco.
   *
   * @param s texto
   * @return {@code true} si no es nulo ni está en blanco
   */
  public static boolean hasText(String s) {
    return s != null && !s.isBlank();
  }

  /**
   * Indica si el texto es nulo o está en blanco.
   *
   * @param s texto
   * @return {@code true} si es nulo o está en blanco
   */
  public static boolean isBlank(String s) {
    return !hasText(s);
  }

  /**
   * Cambia un texto nulo por una cadena vacía.
   *
   * @param s texto
   * @return el mismo texto, o cadena vacía si es nulo
   */
  public static String nz(String s) {
    return s == null ? "" : s;
  }

  /**
   * Rellena el texto a la izquierda hasta llegar al largo pedido. Si ya lo alcanza, lo deja igual.
   *
   * @param s texto
   * @param length largo mínimo
   * @param padChar carácter de relleno
   * @return texto rellenado, o {@code null} si el texto es nulo
   */
  public static String padLeft(String s, int length, char padChar) {
    if (s == null) {
      return null;
    }
    StringBuilder sb = new StringBuilder();
    for (int i = s.length(); i < length; i++) {
      sb.append(padChar);
    }
    return sb.append(s).toString();
  }

  /**
   * Oculta con {@code *} todo el texto menos los últimos cuatro caracteres.
   *
   * @param s texto, por ejemplo un número de tarjeta
   * @return texto enmascarado; si tiene cuatro caracteres o menos, o es nulo, lo devuelve igual
   */
  public static String mask(String s) {
    if (s == null || s.length() <= 4) {
      return s;
    }
    return "*".repeat(s.length() - 4) + s.substring(s.length() - 4);
  }
}
