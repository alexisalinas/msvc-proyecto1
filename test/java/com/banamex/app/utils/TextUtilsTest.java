package com.banamex.app.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import org.junit.jupiter.api.Test;

/** Unit tests of {@code TextUtils}. */
class TextUtilsTest {

  @Test
  void hasTextEsVerdaderoSoloSiHayAlgoMasQueEspacios() {
    // Given
    // (no preconditions)

    // When / Then
    assertThat(TextUtils.hasText("a")).isTrue();
    assertThat(TextUtils.hasText(" a ")).isTrue();
    assertThat(TextUtils.hasText("")).isFalse();
    assertThat(TextUtils.hasText("   ")).isFalse();
    assertThat(TextUtils.hasText(null)).isFalse();
  }

  @Test
  void isBlankEsLoContrarioDeHasText() {
    // Given
    // (no preconditions)

    // When / Then
    assertThat(TextUtils.isBlank(null)).isTrue();
    assertThat(TextUtils.isBlank(" ")).isTrue();
    assertThat(TextUtils.isBlank("a")).isFalse();
  }

  @Test
  void nzCambiaElNuloPorCadenaVacia() {
    // Given
    // (no preconditions)

    // When / Then
    assertThat(TextUtils.nz(null)).isEmpty();
    assertThat(TextUtils.nz("x")).isEqualTo("x");
  }

  @Test
  void padLeftRellenaHastaElLargoPedido() {
    // Given
    // (no preconditions)

    // When / Then
    assertThat(TextUtils.padLeft("7", 3, '0')).isEqualTo("007");
    assertThat(TextUtils.padLeft("", 2, '*')).isEqualTo("**");
    assertThat(TextUtils.padLeft("1234", 3, '0')).isEqualTo("1234");
    assertThat(TextUtils.padLeft(null, 3, '0')).isNull();
  }

  @Test
  void maskDejaSoloLosUltimosCuatroCaracteres() {
    // Given
    // (no preconditions)

    // When / Then
    assertThat(TextUtils.mask("1234567812345678")).isEqualTo("************5678");
    assertThat(TextUtils.mask("12345")).isEqualTo("*2345");
    assertThat(TextUtils.mask("1234")).isEqualTo("1234");
    assertThat(TextUtils.mask("")).isEmpty();
    assertThat(TextUtils.mask(null)).isNull();
  }

  @Test
  void elConstructorPrivadoNoHaceNada() throws Exception {
    // Given
    Constructor<TextUtils> constructor = TextUtils.class.getDeclaredConstructor();
    constructor.setAccessible(true);

    // When / Then
    assertThat(constructor.newInstance()).isNotNull();
  }
}
