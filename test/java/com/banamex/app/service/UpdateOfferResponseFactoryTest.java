package com.banamex.app.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.banamex.app.config.UpdateOfferResponseProperties;
import com.banamex.app.dto.UpdateOfferResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit tests of {@code UpdateOfferResponseFactory}. */
class UpdateOfferResponseFactoryTest {

  /** 2026-11-11 16:30:45 UTC = 10:30:45 in US/Central (standard time, UTC-6). */
  private static final Instant AHORA = Instant.parse("2026-11-11T16:30:45Z");

  private UpdateOfferResponseProperties props;
  private UpdateOfferResponseFactory factory;

  @BeforeEach
  void setUp() {
    props = new UpdateOfferResponseProperties();
    factory = new UpdateOfferResponseFactory(props);
    ReflectionTestUtils.setField(factory, "clock", Clock.fixed(AHORA, ZoneOffset.UTC));
  }

  @Test
  void laFechaSigueElFormatoAndYyymmddhh24Miss() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThat(factory.kafkaSuccessText("Kafka"))
        .matches(".* \\d{4}/\\d{2}/\\d{2} \\d{2}:\\d{2}:\\d{2}$");
  }

  @Test
  void laFechaUsaLaZonaEcrmConfigurada() {
    // Given
    ReflectionTestUtils.setField(factory, "ecrmTimeZone", "Asia/Tokyo");

    // When
    String texto = factory.kafkaSuccessText("Kafka");

    // Then
    assertThat(texto).endsWith("2026/11/12 01:30:45");
  }

  @Test
  void elFormatoDeLaFechaEsConfigurable() {
    // Given
    props.setDateFormat("dd-MM-yyyy HH:mm");

    // When
    String texto = factory.kafkaSuccessText("Kafka");

    // Then
    assertThat(texto).endsWith("11-11-2026 10:30");
  }

  @Test
  void elTextoSinMarcadoresSeDevuelveTalCual() {
    // Given
    props.setErrorText("Listo");

    // When / Then
    assertThat(factory.error("EMS", null).getDescription()).isEqualTo("Listo");
  }

  @Test
  void errorLlevaLaFechaElPasoAndLaCausa() {
    // Given
    Throwable causa = new IllegalStateException("sin conexión");

    // When
    UpdateOfferResponse r = factory.error("Envío al EMS", causa);

    // Then
    assertThat(r.getCode()).isEqualTo("ERROR");
    assertThat(r.getDescription())
        .isEqualTo("Error update offer 2026/11/11 10:30:45. Falló en Envío al EMS: sin conexión");
  }

  @Test
  void errorUsaLaCausaMasProfunda() {
    // Given
    Throwable causa =
        new RuntimeException(
            "Error enviando al EMS",
            new RuntimeException(
                "Uncategorized", new java.net.ConnectException("Connection refused")));

    // When
    UpdateOfferResponse r = factory.error("Envío al EMS", causa);

    // Then
    assertThat(r.getDescription()).endsWith("Connection refused");
  }

  @Test
  void errorSiLaCausaNoTieneMensajeUsaElNombreDeSuClase() {
    // Given
    Throwable causa = new NullPointerException();

    // When
    UpdateOfferResponse r = factory.error("Armado del XML para el EMS", causa);

    // Then
    assertThat(r.getDescription()).endsWith("NullPointerException");
  }

  @Test
  void errorSinCausaDejaElDetalleVacioSinFallar() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    UpdateOfferResponse r = factory.error("Validación de supresión", null);

    // Then
    assertThat(r.getCode()).isEqualTo("ERROR");
    assertThat(r.getDescription()).contains("Validación de supresión").doesNotContain("{detail}");
  }

  @Test
  void elCodigoAndElTextoDeErrorSonConfigurables() {
    // Given
    props.setErrorCode("COP_ERR");
    props.setErrorText("{step} falló: {detail} ({dateTime})");

    // When
    UpdateOfferResponse r = factory.error("EMS", new RuntimeException("boom"));

    // Then
    assertThat(r.getCode()).isEqualTo("COP_ERR");
    assertThat(r.getDescription()).isEqualTo("EMS falló: boom (2026/11/11 10:30:45)");
  }

  @Test
  void kafkaExitoLlevaLaFechaDeLaZonaEcrm() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThat(factory.kafkaSuccessText("Kafka"))
        .isEqualTo("Successfully send offer to Kafka 2026/11/11 10:30:45");
  }

  @Test
  void kafkaDryRunLlevaLaFecha() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThat(factory.kafkaDryRunText("Kafka"))
        .isEqualTo("Kafka en dry-run: el mensaje no se publicó 2026/11/11 10:30:45");
  }

  @Test
  void kafkaErrorLlevaLaFechaElPasoAndElDetalle() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThat(
            factory.kafkaErrorText(
                "Kafka", "Consulta a la base de datos", "no se encontró la oferta"))
        .isEqualTo(
            "Error send offer to Kafka 2026/11/11 10:30:45. Falló en Consulta a la base de datos:"
                + " no se encontró la oferta");
  }

  @Test
  void kafkaErrorConExcepcionUsaLaCausaMasProfunda() {
    // Given
    Throwable causa = new RuntimeException("envoltorio", new IllegalStateException("broker caído"));

    // When / Then
    assertThat(factory.kafkaErrorText("Kafka", "Publicación en la cola de Kafka", causa))
        .endsWith("broker caído");
  }

  @Test
  void kafkaLosTextosSonConfigurables() {
    // Given
    props.setKafkaSuccessText("Enviado {dateTime}");
    props.setKafkaErrorText("Falló {step}: {detail}");

    // When / Then
    assertThat(factory.kafkaSuccessText("Kafka")).isEqualTo("Enviado 2026/11/11 10:30:45");
    assertThat(factory.kafkaErrorText("Kafka", "X", "Y")).isEqualTo("Falló X: Y");
  }

  @Test
  void kafkaDesactivadoDiceQueNoSeEnvioNadaConLaFecha() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThat(factory.kafkaDisabledText())
        .isEqualTo("Envío del evento desactivado: no hay destino activo 2026/11/11 10:30:45");
  }

  @Test
  void textosDeEnvioPorDestino() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThat(factory.kafkaSuccessText("EMS alterno"))
        .isEqualTo("Successfully send offer to EMS alterno 2026/11/11 10:30:45");
    assertThat(factory.kafkaDryRunText("EMS alterno"))
        .isEqualTo("EMS alterno en dry-run: el mensaje no se publicó 2026/11/11 10:30:45");
    assertThat(factory.kafkaErrorText("EMS alterno", "Publicación", "sin red"))
        .isEqualTo(
            "Error send offer to EMS alterno 2026/11/11 10:30:45. Falló en Publicación: sin red");
  }

  @Test
  void sinPasoDetalleNiDestinoLosMarcadoresQuedanVacios() {
    // Given
    // (no preconditions)

    // When
    String texto = factory.kafkaErrorText(null, null, (String) null);

    // Then
    assertThat(texto).isEqualTo("Error send offer to  2026/11/11 10:30:45. Falló en : ");
  }

  @Test
  void unaCausaQueApuntaASiMismaUsaSuPropioMensaje() {
    // Given
    Throwable ciclica =
        new IllegalStateException("ciclo") {
          @Override
          public synchronized Throwable getCause() {
            return this;
          }
        };

    // When
    UpdateOfferResponse r = factory.error("Paso", ciclica);

    // Then
    assertThat(r.getDescription()).endsWith("ciclo");
  }
}
