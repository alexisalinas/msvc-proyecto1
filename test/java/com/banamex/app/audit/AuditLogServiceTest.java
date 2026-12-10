package com.banamex.app.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.banamex.app.dto.UpdateOfferHeaders;
import com.banamex.app.dto.UpdateOfferResponse;
import com.banamex.app.testutil.TestData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/** Requires Logback as the logging implementation. */
class AuditLogServiceTest {

  private final JsonMapper mapper = JsonMapper.builder().build();
  private AuditLogService service;
  private ListAppender<ILoggingEvent> appender;
  private Logger logger;
  private UpdateOfferHeaders headers;

  @BeforeEach
  void setUp() {
    service = new AuditLogService(mapper);
    headers = TestData.headers();

    logger = (Logger) LoggerFactory.getLogger(AuditLogService.class);
    appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
  }

  @AfterEach
  void tearDown() {
    logger.detachAppender(appender);
  }

  private List<ILoggingEvent> eventos() {
    return appender.list;
  }

  private String mensaje() {
    return eventos().get(0).getFormattedMessage();
  }

  /** The JSON is everything after the first line ("[REQUEST] uuid=..."). */
  private JsonNode json(String mensaje) {
    try {
      return mapper.readTree(mensaje.substring(mensaje.indexOf('\n') + 1));
    } catch (Exception e) {
      throw new IllegalStateException("El log no trae un JSON válido: " + e.getMessage(), e);
    }
  }

  /** The JSON of the response is on the same line, after "[RESPONSE] uuid=... ". */
  private JsonNode jsonDeLaRespuesta(String mensaje) {
    try {
      return mapper.readTree(mensaje.substring(mensaje.indexOf(' ', mensaje.indexOf("uuid=")) + 1));
    } catch (Exception e) {
      throw new IllegalStateException("El log no trae un JSON válido: " + e.getMessage(), e);
    }
  }

  @Test
  void logRequestEscribeLosHeadersAndElJsonDelBody() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logRequest(headers, List.of(TestData.request()));

    // Then
    assertThat(eventos()).hasSize(1);
    assertThat(mensaje()).startsWith("[REQUEST] uuid=uuid-1\n");
    JsonNode j = json(mensaje());
    assertThat(j.get("headers").get("uuid").asText()).isEqualTo("uuid-1");
    assertThat(j.get("headers").get("ChannelId").asText()).isEqualTo("CAT");
    assertThat(j.get("headers").get("Org").asText()).isEqualTo("1");
    assertThat(j.get("headers").get("UserID").asText()).isEqualTo("92023797");
    assertThat(j.get("body").isArray()).isTrue();
    assertThat(j.get("body").get(0).get("campaignId").asText()).isEqualTo("CAMP001");
  }

  @Test
  void logRequestConVariasOfertasEscribeTodasEnElBody() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logRequest(headers, List.of(TestData.request(), TestData.minimalRequest()));

    // Then
    assertThat(json(mensaje()).get("body")).hasSize(2);
  }

  @Test
  void logRequestNoLlevaLaEstructuraDeBwclientDetailsNiXml() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logRequest(headers, List.of(TestData.request()));

    // Then
    assertThat(mensaje())
        .doesNotContain(
            "ClientDetails",
            "RqHeader",
            "ApplicationID",
            "ComponentName",
            "TransactionID",
            "<root>",
            "<Header>",
            "Logging Service");
  }

  @Test
  void logRequestEnmascaraElNumeroDeTarjeta() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logRequest(headers, List.of(TestData.request()));

    // Then
    assertThat(json(mensaje()).get("body").get(0).get("cardNumber").asText())
        .isEqualTo("************5678");
    assertThat(mensaje()).doesNotContain("1234567812345678");
  }

  @Test
  void logRequestEnmascaraLosHeadersDeSeguridadSinImportarMayusculas() {
    // Given
    Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    all.put("uuid", "uuid-1");
    all.put("Authorization", "Bearer secreto");
    all.put("COOKIE", "sesion=abc");
    all.put("x-api-key", "clave");
    headers.setAll(all);

    // When
    service.logRequest(headers, List.of(TestData.request()));

    // Then
    JsonNode h = json(mensaje()).get("headers");
    assertThat(h.get("Authorization").asText()).isEqualTo("****");
    assertThat(h.get("COOKIE").asText()).isEqualTo("****");
    assertThat(h.get("x-api-key").asText()).isEqualTo("****");
    assertThat(h.get("uuid").asText()).isEqualTo("uuid-1");
    assertThat(mensaje()).doesNotContain("secreto", "sesion=abc", "clave");
  }

  @Test
  void logRequestSinElMapaCompletoDeHeadersUsaLosQueUsaElFlujo() {
    // Given
    UpdateOfferHeaders soloSwagger =
        UpdateOfferHeaders.builder()
            .uuid("u-9")
            .channelId("CAT")
            .countryCode("MX")
            .sid("s-1")
            .build();

    // When
    service.logRequest(soloSwagger, List.of(TestData.request()));

    // Then
    JsonNode h = json(mensaje()).get("headers");
    assertThat(h.get("uuid").asText()).isEqualTo("u-9");
    assertThat(h.get("ChannelId").asText()).isEqualTo("CAT");
    assertThat(h.get("countryCode").asText()).isEqualTo("MX");
    assertThat(h.get("sid").asText()).isEqualTo("s-1");
    assertThat(h.has("host")).isFalse();
  }

  @Test
  void logRequestConHeadersOrBodyNulosNoLanzaExcepcion() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThatCode(() -> service.logRequest(null, null)).doesNotThrowAnyException();
    assertThat(eventos()).hasSize(1);
  }

  private UpdateOfferResponse respuesta(String code, String description) {
    UpdateOfferResponse r = new UpdateOfferResponse();
    r.setCode(code);
    r.setDescription(description);
    return r;
  }

  @Test
  void logResponseEscribeElJsonQueResponde() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logResponse(
        headers, List.of(respuesta("COP_UPDOF_0", "Successfully update offer off:mx:C1:W1:111")));

    // Then
    assertThat(eventos()).hasSize(1);
    assertThat(mensaje()).startsWith("[RESPONSE] uuid=uuid-1 [");
    JsonNode j = jsonDeLaRespuesta(mensaje());
    assertThat(j.isArray()).isTrue();
    assertThat(j.get(0).get("code").asText()).isEqualTo("COP_UPDOF_0");
    assertThat(j.get(0).get("description").asText())
        .isEqualTo("Successfully update offer off:mx:C1:W1:111");
  }

  @Test
  void logResponseSeEscribeEnUnaSolaLinea() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logResponse(headers, List.of(respuesta("A", "uno"), respuesta("ERROR", "dos")));

    // Then
    assertThat(eventos()).hasSize(1);
    assertThat(mensaje()).doesNotContain("\n", "\r");
    assertThat(mensaje()).startsWith("[RESPONSE] uuid=uuid-1 [{");
  }

  @Test
  void logResponseConVariasOfertasEscribeUnElementoPorOfertaEnOrden() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logResponse(headers, List.of(respuesta("A", "uno"), respuesta("ERROR", "dos")));

    // Then
    JsonNode j = jsonDeLaRespuesta(mensaje());
    assertThat(j).hasSize(2);
    assertThat(j.get(0).get("code").asText()).isEqualTo("A");
    assertThat(j.get(1).get("code").asText()).isEqualTo("ERROR");
  }

  @Test
  void logResponseNoLlevaLaEstructuraDeBw() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logResponse(headers, List.of(respuesta("A", "uno")));

    // Then
    assertThat(mensaje())
        .doesNotContain("LogPayload", "RsHeader", "<UpdateOfferRs>", "Logging Service");
  }

  @Test
  void logResponseConListaOrNulaAndHeadersNulosNoLanzaExcepcion() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThatCode(() -> service.logResponse(null, null)).doesNotThrowAnyException();
    assertThatCode(() -> service.logResponse(headers, List.of())).doesNotThrowAnyException();
  }

  @SuppressWarnings("unchecked")
  @Test
  void siFallaElLogNoSePropagaLaExcepcionAndQuedaUnWarn() {
    // Given
    JsonMapper roto = mock(JsonMapper.class);
    when(roto.convertValue(any(), eq(Map.class)))
        .thenThrow(new IllegalStateException("no serializa"));
    AuditLogService conFalla = new AuditLogService(roto);

    // When / Then
    assertThatCode(() -> conFalla.logRequest(headers, List.of(TestData.request())))
        .doesNotThrowAnyException();

    assertThat(eventos()).hasSize(1);
    assertThat(eventos().get(0).getLevel()).isEqualTo(Level.WARN);
    assertThat(mensaje()).contains("No se pudo escribir el log del request", "no serializa");
  }

  @Test
  void elNivelDeEscrituraEsInfo() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logRequest(headers, List.of(TestData.request()));
    service.logResponse(headers, List.of(respuesta("A", "uno")));

    // Then
    assertThat(eventos()).extracting(ILoggingEvent::getLevel).containsOnly(Level.INFO);
  }

  @Test
  void elRequestYLaRespuestaSiempreSeRegistran() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    service.logRequest(headers, List.of(TestData.request()));
    service.logResponse(headers, List.of(respuesta("A", "uno")));

    // Then
    assertThat(eventos()).hasSize(2);
  }

  @SuppressWarnings("unchecked")
  @Test
  void siFallaLaSerializacionDeLaRespuestaNoSePropagaLaExcepcionAndQuedaUnWarn() throws Exception {
    // Given
    JsonMapper roto = mock(JsonMapper.class);
    when(roto.writeValueAsString(any())).thenThrow(new IllegalStateException("no serializa"));
    AuditLogService conFalla = new AuditLogService(roto);

    // When
    assertThatCode(() -> conFalla.logResponse(headers, List.of(respuesta("A", "uno"))))
        .doesNotThrowAnyException();

    // Then
    assertThat(eventos()).hasSize(1);
    assertThat(eventos().get(0).getLevel()).isEqualTo(Level.WARN);
    assertThat(mensaje()).contains("No se pudo escribir el log de la respuesta", "no serializa");
  }

  @Test
  void logRequestConMapaCompletoVacioUsaLosHeadersDelFlujoAndOmiteLosNulos() {
    // Given
    UpdateOfferHeaders sinMapa =
        UpdateOfferHeaders.builder().uuid("u-8").channelId("CAT").all(new TreeMap<>()).build();

    // When
    service.logRequest(sinMapa, List.of(TestData.request()));

    // Then
    JsonNode h = json(mensaje()).get("headers");
    assertThat(h.get("uuid").asText()).isEqualTo("u-8");
    assertThat(h.get("ChannelId").asText()).isEqualTo("CAT");
    assertThat(h.has("countryCode")).isFalse();
    assertThat(h.has("sid")).isFalse();
  }

  @Test
  void logRequestConOfertaNulaOrSinTarjetaEscribeElBodySinFallar() {
    // Given
    List<com.banamex.app.dto.UpdateOfferRequest> ofertas =
        java.util.Arrays.asList(TestData.minimalRequest(), null);

    // When
    service.logRequest(headers, ofertas);

    // Then
    JsonNode body = json(mensaje()).get("body");
    assertThat(body.size()).isEqualTo(2);
    assertThat(body.get(1).isNull()).isTrue();
  }
}
