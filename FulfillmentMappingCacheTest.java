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

  private FulfillmentMappingClient client;
  private MutableClock clock;
  private FulfillmentMappingCache cache;

  @BeforeEach
  void setUp() {
    client = mock(FulfillmentMappingClient.class);
    clock = new MutableClock(Instant.parse("2026-12-21T10:00:00Z"));
    FulfillmentCodeStatusProperties properties = new FulfillmentCodeStatusProperties();
    properties.setRefreshInterval(Duration.ofHours(24));
    properties.setRetryInterval(Duration.ofMinutes(5));
    cache = new FulfillmentMappingCache(client, properties, clock);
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
  void antesDeVeinticuatroHorasNoVuelveAConsultarLaBd() {
    // Given
    givenRows();
    cache.codeStatus("CARDACT");

    // When
    clock.advance(Duration.ofHours(23).plusMinutes(59));
    cache.codeStatus("CARDACT");
    cache.serviceMapping("CARDACT");
    cache.invalidCodeStatus();

    // Then
    verify(client, times(1)).findAllCodeStatus();
    verify(client, times(1)).findAllServiceMapping();
  }

  @Test
  void despuesDeVeinticuatroHorasRefrescaConLosDatosNuevos() {
    // Given
    givenRows();
    cache.codeStatus("CARDACT");
    doReturn(List.of(PTERM)).when(client).findAllCodeStatus();

    // When
    clock.advance(Duration.ofHours(24));
    List<CodeStatus> result = cache.codeStatus("CARDACT");

    // Then
    assertThat(result).isEmpty();
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    verify(client, times(2)).findAllCodeStatus();
  }

  @Test
  void siElRefrescoFallaSigueConLosDatosAnterioresYReintentaDespues() {
    // Given
    givenRows();
    cache.codeStatus("CARDACT");
    doThrow(new IllegalStateException("BD caída")).when(client).findAllCodeStatus();

    // When
    clock.advance(Duration.ofHours(24));
    List<CodeStatus> afterFailure = cache.codeStatus("CARDACT");
    clock.advance(Duration.ofMinutes(4));
    cache.codeStatus("CARDACT");

    // Then
    assertThat(afterFailure).containsExactly(CARDACT_1, CARDACT_2);
    verify(client, times(2)).findAllCodeStatus();

    // When
    doReturn(List.of(PTERM)).when(client).findAllCodeStatus();
    clock.advance(Duration.ofMinutes(1));

    // Then
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    verify(client, times(3)).findAllCodeStatus();
  }

  @Test
  void siLaPrimeraCargaFallaElSiguienteRequestLaReintenta() {
    // Given
    when(client.findAllCodeStatus())
        .thenThrow(new IllegalStateException("BD caída"))
        .thenReturn(List.of(PTERM));
    when(client.findAllServiceMapping()).thenReturn(List.of());

    // When / Then
    assertThatThrownBy(() -> cache.codeStatus("PTERM")).isInstanceOf(IllegalStateException.class);
    assertThat(cache.codeStatus("PTERM")).containsExactly(PTERM);
    verify(client, times(2)).findAllCodeStatus();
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
    when(client.findAllCodeStatus()).thenReturn(List.of(CARDACT_1, PTERM, CARDACT_2, INVALID));
    when(client.findAllServiceMapping()).thenReturn(List.of(CARDACT_SERVICE, NO_CODE_SERVICE));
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
