package com.banamex.app.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.banamex.cops.app.service.impl.CopOfferFulfillmentServiceImpl;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** Pruebas unitarias de {@code LibraryDbConfig}. */
class LibraryDbConfigTest {

  private final ComponentScan scan = LibraryDbConfig.class.getAnnotation(ComponentScan.class);

  private boolean incluye(String clase) {
    return Pattern.matches(scan.includeFilters()[0].pattern()[0], clase);
  }

  @Test
  void seCreaComoConfiguracionSinLogica() {
    // Given
    // (sin precondiciones propias)

    // When
    LibraryDbConfig config = new LibraryDbConfig();

    // Then
    assertThat(config).isNotNull();
  }

  @Test
  void escaneaLasEntidadesDeLaLibreria() {
    // Given
    EntityScan entityScan = LibraryDbConfig.class.getAnnotation(EntityScan.class);

    // When / Then
    assertThat(entityScan).isNotNull();
    assertThat(entityScan.basePackages()).containsExactly("com.banamex.cops.app");
  }

  @Test
  void registraElServicioDeCumplimientoDeLaLibreria() {
    // Given
    Import importa = LibraryDbConfig.class.getAnnotation(Import.class);

    // When / Then
    assertThat(importa.value()).containsExactly(CopOfferFulfillmentServiceImpl.class);
  }

  @Test
  void noHabilitaOtraVezLosRepositoriosJpa_loHaceCopsDbAutoConfiguration() {
    // Given
    // (sin precondiciones propias)

    // When / Then
    assertThat(LibraryDbConfig.class.getAnnotation(EnableJpaRepositories.class)).isNull();
  }

  @Test
  void soloEscaneaLaLibreriaSinLosFiltrosPorDefecto() {
    // Given
    // (sin precondiciones propias)

    // When / Then
    assertThat(scan.basePackages()).containsExactly("com.banamex.cops.app");
    assertThat(scan.useDefaultFilters()).isFalse();
    assertThat(scan.includeFilters()[0].type()).isEqualTo(FilterType.REGEX);
  }

  @Test
  void incluyeLasImplementacionesPersonalizadasDeRepositorios() {
    // Given
    // (sin precondiciones propias)

    // When / Then
    assertThat(incluye("com.banamex.cops.app.repository.impl.DOfferpaletteRepositoryCustomImpl"))
        .isTrue();
    assertThat(incluye("com.banamex.cops.app.repository.DOfferpaletteRepositoryImpl")).isTrue();
  }

  @Test
  void noIncluyeServiciosNiRepositoriosNormalesParaNoDuplicarlos() {
    // Given
    // (sin precondiciones propias)

    // When / Then
    assertThat(incluye("com.banamex.cops.app.service.impl.CopTimezoneLookupServiceImpl")).isFalse();
    assertThat(incluye("com.banamex.cops.app.repository.CopTimezoneLookupRepository")).isFalse();
    assertThat(incluye("com.banamex.cops.app.repository.CopFulfillmentSuppressionRepository"))
        .isFalse();
    assertThat(incluye("com.banamex.cops.app.service.impl.CopSuppressionServiceImpl")).isFalse();
  }
}
