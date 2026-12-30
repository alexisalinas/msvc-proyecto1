package com.banamex.app.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banamex.app.config.FulfillmentCodeStatusProperties;
import com.banamex.app.dto.CodeStatus;
import com.banamex.app.dto.ServiceMapping;
import com.banamex.app.repository.FulfillmentMappingRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FulfillmentMappingCacheTest {

  private static final CodeStatus CARDACT_1 =
      CodeStatus.builder().fulfillmentCode("CARDACT").code("1").build();
  private static final CodeStatus CARDACT_2 =
      CodeStatus.builder().fulfillmentCode("CARDACT").code("2").build();
  private static final CodeStatus PTERM = CodeStatus.builder().fulfillmentCode("PTERM").build();
  private static final CodeStatus INVALID = CodeStatus.builder().hostName("-99").build();
  private static final ServiceMapping CARDACT_SERVICE =
      ServiceMapping.builder().fulfillmentCode("CARDACT").build();
  private static final ServiceMapping NO_CODE_SERVICE = ServiceMapping.builder().build();

  private FulfillmentMappingRepository repository;
  private MutableClock clock;
  private FulfillmentMappingCache cache;

  @BeforeEach
  void setUp() {
    repository = mock(FulfillmentMappingRepository.class);
    clock = new MutableClock(Instant.parse("2026-12-22T08:00:00Z"));
    FulfillmentCodeStatusProperties properties = new FulfillmentCodeStatusProperties();
    properties.setRetryInterval(Duration.ofMinutes(5));
    cache = new FulfillmentMappingCache(repository, properties, clock);
  }

  @Test
  void separaLosEstatusYServiciosPorCodigo() {
    // Given
    givenRows();

    // When / Then
    assertThat(cache.codeStatus("CARDACT")).containsExactly(CARDACT_1, CARDACT_2);
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    assertThat(cache.serviceMapping("CARDACT")).containsExactly(CARDACT_SERVICE);
  }

  @Test
  void unCodigoSinFilasRegresaListaVacia() {
    // Given
    givenRows();

    // When / Then
    assertThat(cache.codeStatus("PBAL")).isEmpty();
    assertThat(cache.serviceMapping("PTERM")).isEmpty();
  }

  @Test
  void losEstatusDeCodigoInvalidoSonLosDeHostMenosNoventaYNueve() {
    // Given
    givenRows();

    // When / Then
    assertThat(cache.invalidCodeStatus()).containsExactly(INVALID);
  }

  @Test
  void sinRefrescoLosRequestsNoVuelvenAConsultarLaBd() {
    // Given
    givenRows();
    cache.codeStatus("CARDACT");

    // When
    clock.advance(Duration.ofDays(3));
    cache.codeStatus("CARDACT");
    cache.serviceMapping("CARDACT");
    cache.invalidCodeStatus();

    // Then
    verify(repository, times(1)).findAllCodeStatus();
    verify(repository, times(1)).findAllServiceMapping();
  }

  @Test
  void elRefrescoReemplazaLosDatosConLosNuevos() {
    // Given
    givenRows();
    cache.codeStatus("CARDACT");
    doReturn(List.of(PTERM)).when(repository).findAllCodeStatus();

    // When
    cache.refresh();

    // Then
    assertThat(cache.codeStatus("CARDACT")).isEmpty();
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    verify(repository, times(2)).findAllCodeStatus();
  }

  @Test
  void elRefrescoAntesDelPrimerRequestHaceLaCarga() {
    // Given
    givenRows();

    // When
    cache.refresh();
    cache.codeStatus("CARDACT");

    // Then
    verify(repository, times(1)).findAllCodeStatus();
  }

  @Test
  void siElRefrescoFallaSigueConLosDatosAnterioresYReintentaDespues() {
    // Given
    givenRows();
    cache.codeStatus("CARDACT");
    doThrow(new IllegalStateException("BD caída")).when(repository).findAllCodeStatus();

    // When
    cache.refresh();
    List<CodeStatus> afterFailure = cache.codeStatus("CARDACT");
    clock.advance(Duration.ofMinutes(4));
    cache.codeStatus("CARDACT");

    // Then
    assertThat(afterFailure).containsExactly(CARDACT_1, CARDACT_2);
    verify(repository, times(2)).findAllCodeStatus();

    // When
    doReturn(List.of(PTERM)).when(repository).findAllCodeStatus();
    clock.advance(Duration.ofMinutes(1));

    // Then
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    verify(repository, times(3)).findAllCodeStatus();

    // When
    clock.advance(Duration.ofHours(1));
    cache.codeStatus("PTERM");

    // Then
    verify(repository, times(3)).findAllCodeStatus();
  }

  @Test
  void siElRefrescoFallaSinDatosPreviosElSiguienteRequestHaceLaCarga() {
    // Given
    when(repository.findAllCodeStatus())
        .thenThrow(new IllegalStateException("BD caída"))
        .thenReturn(List.of(PTERM));
    when(repository.findAllServiceMapping()).thenReturn(List.of());

    // When
    cache.refresh();

    // Then
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    verify(repository, times(2)).findAllCodeStatus();
  }

  @Test
  void siLaPrimeraCargaFallaElSiguienteRequestLaReintenta() {
    // Given
    when(repository.findAllCodeStatus())
        .thenThrow(new IllegalStateException("BD caída"))
        .thenReturn(List.of(PTERM));
    when(repository.findAllServiceMapping()).thenReturn(List.of());

    // When / Then
    assertThatThrownBy(() -> cache.codeStatus("PTERM")).isInstanceOf(IllegalStateException.class);
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    verify(repository, times(2)).findAllCodeStatus();
  }

  @Test
  void lasListasGuardadasNoSePuedenModificar() {
    // Given
    givenRows();

    // When
    List<CodeStatus> result = cache.codeStatus("CARDACT");

    // Then
    assertThatThrownBy(() -> result.add(PTERM)).isInstanceOf(UnsupportedOperationException.class);
  }

  private void givenRows() {
    when(repository.findAllCodeStatus()).thenReturn(List.of(CARDACT_1, PTERM, CARDACT_2, INVALID));
    when(repository.findAllServiceMapping()).thenReturn(List.of(CARDACT_SERVICE, NO_CODE_SERVICE));
  }

  /** Reloj que se puede adelantar en las pruebas. */
  private static final class MutableClock extends Clock {

    private Instant now;

    MutableClock(Instant now) {
      this.now = now;
    }

    void advance(Duration duration) {
      now = now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }
}
