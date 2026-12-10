package com.banamex.app.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import org.junit.jupiter.api.Test;

/** Unit tests of {@code XmlUtil}. */
class XmlUtilTest {

  @Test
  void escEscapaLosCincoCaracteresEspecialesAndTrataElNuloComoVacio() {
    // Given
    // (no preconditions)

    // When / Then
    assertThat(XmlUtil.esc("a&b<c>d\"e'f")).isEqualTo("a&amp;b&lt;c&gt;d&quot;e&apos;f");
    assertThat(XmlUtil.esc("sin especiales")).isEqualTo("sin especiales");
    assertThat(XmlUtil.esc(null)).isEmpty();
  }

  @Test
  void tagEscribeElElementoConSuSangriaAndOmiteLosValoresNulos() {
    // Given
    StringBuilder x = new StringBuilder();

    // When
    XmlUtil.tag(x, "  ", "Nombre", "a&b");
    XmlUtil.tag(x, "  ", "Omitido", null);

    // Then
    assertThat(x.toString()).isEqualTo("  <Nombre>a&amp;b</Nombre>\n");
  }

  @Test
  void elConstructorPrivadoNoHaceNada() throws Exception {
    // Given
    Constructor<XmlUtil> constructor = XmlUtil.class.getDeclaredConstructor();
    constructor.setAccessible(true);

    // When / Then
    assertThat(constructor.newInstance()).isNotNull();
  }
}
