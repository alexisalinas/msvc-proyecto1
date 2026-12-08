package com.banamex.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.banamex.app.audit.AuditLogService;
import com.banamex.app.dto.UpdateOfferHeaders;
import com.banamex.app.dto.UpdateOfferRequest;
import com.banamex.app.dto.UpdateOfferResponse;
import com.banamex.app.kafka.KafkaSenderDashboard;
import com.banamex.app.kafka.OfferInput;
import com.banamex.app.mapper.UpdateOfferRequestXmlMapper;
import com.banamex.app.mapper.UpdateOfferResponseXmlMapper;
import com.banamex.app.sender.EmsSender;
import com.banamex.app.sender.OfferFulfillmentEmsSender;
import com.banamex.app.testutil.TestData;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** Pruebas unitarias de {@code UpdateOfferService}. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UpdateOfferServiceTest {

  private static final java.util.Map<String, String> PROPIEDADES =
      java.util.Map.of("_nm_", "UpdateOffer", "CampaignID", "CAMP001");

  @Mock EmsSender emsSender;
  @Mock UpdateOfferRequestXmlMapper requestXmlMapper;
  @Mock UpdateOfferResponseXmlMapper responseXmlMapper;
  @Mock AuditLogService auditLogService;
  @Mock KafkaSenderDashboard kafkaSenderDashboard;
  @Mock OfferFulfillmentEmsSender offerFulfillmentEmsSender;
  @Mock UpdateOfferResponseFactory responses;
  @InjectMocks UpdateOfferService service;

  private final UpdateOfferHeaders headers = TestData.headers();
  private UpdateOfferResponse emsResponse;
  private final OfferInput kafkaInput = new OfferInput();

  @BeforeEach
  void setUp() {
    emsResponse = new UpdateOfferResponse();
    emsResponse.setCode("000");
    emsResponse.setDescription("OK");

    when(responses.error(anyString(), any(Throwable.class)))
        .thenAnswer(
            inv -> {
              UpdateOfferResponse r = new UpdateOfferResponse();
              r.setCode("ERROR");
              Throwable causa = inv.getArgument(1);
              r.setDescription(inv.getArgument(0) + ": " + causa.getMessage());
              return r;
            });

    when(requestXmlMapper.toEmsXml(any(), any(), any())).thenReturn("<ems/>");
    when(requestXmlMapper.toEmsProperties(any(), any(), any())).thenReturn(PROPIEDADES);
    when(emsSender.send(eq("<ems/>"), any())).thenReturn("<reply/>");
    when(responseXmlMapper.fromReply("<reply/>")).thenReturn(emsResponse);
    when(offerFulfillmentEmsSender.isEnabled()).thenReturn(true);
    when(kafkaSenderDashboard.build(any(), any(), any(), any())).thenReturn(kafkaInput);
  }

  @Test
  void flujoNormalEnviaAlEmsAndDevuelveLaRespuestaQueContestoElEms() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When
    List<UpdateOfferResponse> out = service.updateOffer(List.of(TestData.request()), headers);

    // Then
    assertThat(out).containsExactly(emsResponse);
    verify(emsSender).send(eq("<ems/>"), any());
  }

  @Test
  void flujoNormalEscribeLogDeRequestAntesAndLogDeResponseDespues() {
    // Given
    List<UpdateOfferRequest> requests = List.of(TestData.request());

    // When
    service.updateOffer(requests, headers);

    // Then
    InOrder o = inOrder(auditLogService, emsSender);
    o.verify(auditLogService).logRequest(headers, requests);
    o.verify(emsSender).send(eq("<ems/>"), any());
    o.verify(auditLogService).logResponse(headers, List.of(emsResponse));
  }

  @Test
  void conVariasOfertasElLogDeRequestAndDeResponseSeEscribeUnaSolaVezPorLlamada() {
    // Given
    List<UpdateOfferRequest> requests = List.of(TestData.request(), TestData.request());

    // When
    List<UpdateOfferResponse> out = service.updateOffer(requests, headers);

    // Then
    verify(auditLogService, org.mockito.Mockito.times(1)).logRequest(headers, requests);
    verify(auditLogService, org.mockito.Mockito.times(1)).logResponse(headers, out);
    assertThat(out).hasSize(2);
  }

  @Test
  void elXmlSeArmaConLaOfertaTalComoLlegaYElClientIdDelHeader() {
    // Given
    UpdateOfferRequest rq = TestData.request();

    // When
    service.updateOffer(List.of(rq), headers);

    // Then
    verify(requestXmlMapper).toEmsXml(eq(rq), any(LocalDateTime.class), eq("client-123"));
  }

  @Test
  void variasPeticionesDevuelveUnaRespuestaPorCada() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When
    List<UpdateOfferResponse> out =
        service.updateOffer(List.of(TestData.request(), TestData.request()), headers);

    // Then
    assertThat(out).hasSize(2);
    verify(emsSender, org.mockito.Mockito.times(2)).send(eq("<ems/>"), any());
  }

  @Test
  void errorDelEmsDevuelveRespuestaErroryaunAsiEscribeElLogDeRespuesta() {
    // Given
    when(emsSender.send(eq("<ems/>"), any()))
        .thenThrow(new RuntimeException("Timeout esperando respuesta del EMS"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    assertThat(out.getCode()).isEqualTo("ERROR");
    assertThat(out.getDescription()).contains("Timeout esperando respuesta del EMS");
    verify(auditLogService)
        .logResponse(
            eq(headers),
            org.mockito.ArgumentMatchers.<List<UpdateOfferResponse>>argThat(
                l -> l.size() == 1 && "ERROR".equals(l.get(0).getCode())));
  }

  @Test
  void siNoSePuedeLeerLaRespuestaDelEmsRespondeErrorAndKafkaVaSinRespuesta() {
    // Given
    UpdateOfferRequest rq = TestData.request();
    when(responseXmlMapper.fromReply("<reply/>"))
        .thenThrow(new IllegalStateException("respuesta ilegible"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(rq), headers).get(0);

    // Then
    verify(responses).error(eq("Lectura de la respuesta del EMS"), any(Throwable.class));
    assertThat(out.getCode()).isEqualTo("ERROR");
    assertThat(out.getDescription()).contains("respuesta ilegible");
    verify(kafkaSenderDashboard).build(eq(rq), eq(headers), any(LocalDateTime.class), isNull());
  }

  @Test
  void siElJmsNoContestaRespondeErrorAndKafkaVaSinRespuesta() {
    // Given
    UpdateOfferRequest rq = TestData.request();
    when(emsSender.send(eq("<ems/>"), any())).thenReturn(null);
    when(responseXmlMapper.fromReply(null))
        .thenThrow(new IllegalStateException("Respuesta vacía del EMS"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(rq), headers).get(0);

    // Then
    verify(responses).error(eq("Lectura de la respuesta del EMS"), any(Throwable.class));
    assertThat(out.getCode()).isEqualTo("ERROR");
    verify(kafkaSenderDashboard).build(eq(rq), eq(headers), any(LocalDateTime.class), isNull());
  }

  @Test
  void siElEmsContestaOtroCodigoElMicroRespondeEseMismoAndKafkaLoRecibe() {
    // Given
    UpdateOfferRequest rq = TestData.request();
    emsResponse.setCode("COP_UPDOF_1");
    emsResponse.setDescription("campaña no existe");

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(rq), headers).get(0);

    // Then
    assertThat(out).isSameAs(emsResponse);
    assertThat(out.getCode()).isEqualTo("COP_UPDOF_1");
    assertThat(out.getDescription()).isEqualTo("campaña no existe");
    verify(kafkaSenderDashboard)
        .build(eq(rq), eq(headers), any(LocalDateTime.class), eq(emsResponse));
  }

  @Test
  void laRespuestaDelMicroLlevaTodosLosCamposQueLeyoDelEmsSinCambios() {
    // Given
    emsResponse.setCode("COP_UPDOF_0");
    emsResponse.setDescription("Successfully update offer off:mx:CAMP001_WAVE01_12345678");
    emsResponse.setCustomerReferenceNumber("REF-1");
    emsResponse.setContextType(
        List.of(com.banamex.app.dto.ControlFieldDto.builder().contextType("5").build()));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    assertThat(out).isSameAs(emsResponse);
    assertThat(out.getCustomerReferenceNumber()).isEqualTo("REF-1");
    assertThat(out.getContextType()).hasSize(1);
    verify(responses, never()).error(anyString(), any(Throwable.class));
  }

  @Test
  void conOfferStatusUElMicroTambienRespondeLoQueContestoElEms() {
    // Given
    UpdateOfferRequest rq = TestData.request();
    rq.setOfferStatus("U");

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(rq), headers).get(0);

    // Then
    assertThat(out).isSameAs(emsResponse);
  }

  @Test
  void siFallaElEnvioAlEmsRespondeErrorIndicandoElPaso() {
    // Given
    when(emsSender.send(eq("<ems/>"), any())).thenThrow(new RuntimeException("sin conexión"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    verify(responses).error(eq("Envío al EMS"), any(Throwable.class));
    assertThat(out.getCode()).isEqualTo("ERROR");
    assertThat(out.getDescription()).contains("Envío al EMS").contains("sin conexión");
  }

  @Test
  void siFallaElArmadoDelXmlRespondeErrorIndicandoElPaso() {
    // Given
    when(requestXmlMapper.toEmsXml(any(), any(), any()))
        .thenThrow(new IllegalStateException("campo inválido"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    verify(responses).error(eq("Armado del XML para el EMS"), any(Throwable.class));
    assertThat(out.getDescription()).contains("campo inválido");
    verifyNoInteractions(emsSender);
  }

  @Test
  void unaPeticionConErrorNoImpideProcesarLasDemas() {
    // Given
    UpdateOfferRequest mala = TestData.request();
    mala.setCampaignId("MALA");
    when(requestXmlMapper.toEmsXml(eq(mala), any(), any()))
        .thenThrow(new RuntimeException("fallo"));

    // When
    List<UpdateOfferResponse> out = service.updateOffer(List.of(mala, TestData.request()), headers);

    // Then
    assertThat(out.get(0).getCode()).isEqualTo("ERROR");
    assertThat(out.get(1)).isSameAs(emsResponse);
  }

  @Test
  void exitoDelEmsEncolaElEnvioAkafkaConLaRespuestaDelEms() {
    // Given
    UpdateOfferRequest rq = TestData.request();

    // When
    service.updateOffer(List.of(rq), headers);

    // Then
    verify(kafkaSenderDashboard)
        .build(eq(rq), eq(headers), any(LocalDateTime.class), eq(emsResponse));
    verify(offerFulfillmentEmsSender).sendAsync(kafkaInput);
  }

  @Test
  void kafkaDeshabilitadoNoArmaNiEncolaNadaPeroEscribeElResultado() {
    // Given
    when(offerFulfillmentEmsSender.isEnabled()).thenReturn(false);
    when(responses.kafkaDisabledText())
        .thenReturn("Envío del evento desactivado: no hay destino activo 2026/11/11 10:30:45");
    var appender = escucharElLog();

    // When
    try {
      service.updateOffer(List.of(TestData.request()), headers);
    } finally {
      dejarDeEscucharElLog(appender);
    }

    // Then
    verifyNoInteractions(kafkaSenderDashboard);
    verify(offerFulfillmentEmsSender, never()).sendAsync(any());
    assertThat(appender.list)
        .anyMatch(
            e ->
                e.getFormattedMessage()
                    .startsWith("[KAFKA] Resultado: Envío del evento desactivado"));
  }

  @Test
  void errorDelEmsElEventoSeEnviaIgualSinRespuestaDelEms() {
    // Given
    when(emsSender.send(eq("<ems/>"), any())).thenThrow(new RuntimeException("timeout"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    verify(kafkaSenderDashboard).build(any(), any(), any(), org.mockito.ArgumentMatchers.isNull());
    verify(offerFulfillmentEmsSender).sendAsync(any());
    assertThat(out.getCode()).isEqualTo("ERROR"); // la respuesta sigue diciendo que falló el EMS
  }

  @Test
  void fallaAlEncolarEnKafkaNoAfectaLaRespuesta() {
    // Given
    org.mockito.Mockito.doThrow(new RuntimeException("cola llena"))
        .when(offerFulfillmentEmsSender)
        .sendAsync(any());

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    assertThat(out).isSameAs(emsResponse);
  }

  @Test
  void fallaAlArmarElEventoDeKafkaNoAfectaLaRespuesta() {
    // Given
    when(kafkaSenderDashboard.build(any(), any(), any(), any()))
        .thenThrow(new IllegalStateException("sin datos"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    assertThat(out).isSameAs(emsResponse);
    verify(auditLogService).logResponse(eq(headers), anyList());
  }

  @Test
  void laMismaHoraDeLaPeticionSePasaAlXmlDelEmsAndAlEventoDeKafka() {
    // Given
    UpdateOfferRequest rq = TestData.request();

    // When
    service.updateOffer(List.of(rq), headers);

    // Then
    ArgumentCaptor<LocalDateTime> alXml = ArgumentCaptor.forClass(LocalDateTime.class);
    ArgumentCaptor<LocalDateTime> kafkaTime = ArgumentCaptor.forClass(LocalDateTime.class);
    verify(requestXmlMapper).toEmsXml(eq(rq), alXml.capture(), any());
    verify(kafkaSenderDashboard).build(eq(rq), eq(headers), kafkaTime.capture(), any());
    assertThat(alXml.getValue()).isNotNull().isEqualTo(kafkaTime.getValue());
  }

  @Test
  void updatedBySalDelHeaderClientId() {
    // Given
    UpdateOfferRequest rq = TestData.request();

    // When
    service.updateOffer(List.of(rq), headers);

    // Then
    verify(requestXmlMapper).toEmsXml(eq(rq), any(LocalDateTime.class), eq("client-123"));
  }

  @Test
  void sinHeaderClientIdUpdatedByVaNulo() {
    // Given
    UpdateOfferRequest rq = TestData.request();
    UpdateOfferHeaders sinClientId = TestData.headers();
    sinClientId.getAll().remove("client_id");

    // When
    service.updateOffer(List.of(rq), sinClientId);

    // Then
    verify(requestXmlMapper).toEmsXml(eq(rq), any(LocalDateTime.class), isNull());
  }

  private ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>
      escucharElLog() {
    ch.qos.logback.classic.Logger logger =
        (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(UpdateOfferService.class);
    ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
        new ch.qos.logback.core.read.ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    return appender;
  }

  private void dejarDeEscucharElLog(
      ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender) {
    ((ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(UpdateOfferService.class))
        .detachAppender(appender);
  }

  @Test
  void alEmsVaElXmlAndLasPropiedadesDelMensaje() {
    // Given
    UpdateOfferRequest rq = TestData.request();

    // When
    service.updateOffer(List.of(rq), headers);

    // Then
    verify(emsSender).send("<ems/>", PROPIEDADES);
    verify(requestXmlMapper).toEmsProperties(eq(rq), any(LocalDateTime.class), eq("client-123"));
  }

  @Test
  void siFallaElArmadoDeLasPropiedadesRespondeErrorIndicandoElPasoAndNoEnviaAlEms() {
    // Given
    when(requestXmlMapper.toEmsProperties(any(), any(), any()))
        .thenThrow(new IllegalStateException("campo inválido"));

    // When
    UpdateOfferResponse out = service.updateOffer(List.of(TestData.request()), headers).get(0);

    // Then
    verify(responses).error(eq("Armado de las propiedades del mensaje"), any(Throwable.class));
    assertThat(out.getDescription()).contains("campo inválido");
    verifyNoInteractions(emsSender);
  }
}
