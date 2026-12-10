package com.banamex.app.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.banamex.app.dto.ControlFieldDto;
import com.banamex.app.dto.UpdateOfferResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests of {@code UpdateOfferResponseXmlMapper}. */
class UpdateOfferResponseXmlMapperTest {

  private UpdateOfferResponseXmlMapper mapper;

  @BeforeEach
  void setUp() {
    mapper = new UpdateOfferResponseXmlMapper();
  }

  @Test
  void xmlConTodosLosCamposDelOutputDeBw() {
    // Given
    String reply =
        "<UpdateOfferRes><ResponseCode>000</ResponseCode><ResponseText>OK</ResponseText>"
            + "<ContactReference>REF1</ContactReference><StartDate>2026-10-01</StartDate>"
            + "<EndDate>2026-10-31</EndDate><CmpMode>M1</CmpMode>"
            + "<ControlField>c1</ControlField><ControlField>c2</ControlField></UpdateOfferRes>";

    // When
    UpdateOfferResponse r = mapper.fromReply(reply);

    // Then
    assertThat(r.getCode()).isEqualTo("000");
    assertThat(r.getDescription()).isEqualTo("OK");
    assertThat(r.getCustomerReferenceNumber()).isEqualTo("REF1");
    assertThat(r.getStartDate()).isEqualTo("2026-10-01");
    assertThat(r.getEndDate()).isEqualTo("2026-10-31");
    assertThat(r.getSurveyModeCode()).isEqualTo("M1");
    assertThat(r.getContextType())
        .extracting(ControlFieldDto::getContextType)
        .containsExactly("c1", "c2");
  }

  @Test
  void cmpModeVaAlCampoSurveyModeCode() {
    // Given
    String reply =
        "<UpdateOfferRes><ResponseCode>0</ResponseCode><ResponseText>ok</ResponseText>"
            + "<CmpMode>MC</CmpMode></UpdateOfferRes>";

    // When
    UpdateOfferResponse r = mapper.fromReply(reply);

    // Then
    assertThat(r.getSurveyModeCode()).isEqualTo("MC");
  }

  @Test
  void xmlConPrefijosDeNamespaceSeEncuentraIgual() {
    // Given
    String reply =
        "<a:UpdateOfferRes xmlns:a=\"urn:x\"><a:ResponseCode>7</a:ResponseCode>"
            + "<a:ResponseText>desc</a:ResponseText></a:UpdateOfferRes>";

    // When
    UpdateOfferResponse r = mapper.fromReply(reply);

    // Then
    assertThat(r.getCode()).isEqualTo("7");
    assertThat(r.getDescription()).isEqualTo("desc");
  }

  @Test
  void losCamposOpcionalesQueNoVienenQuedanSinInformar() {
    // Given
    String reply =
        "<UpdateOfferRes><ResponseCode>0</ResponseCode><ResponseText>ok</ResponseText>"
            + "</UpdateOfferRes>";

    // When
    UpdateOfferResponse r = mapper.fromReply(reply);

    // Then
    assertThat(r.getCustomerReferenceNumber()).isNull();
    assertThat(r.getStartDate()).isNull();
    assertThat(r.getEndDate()).isNull();
    assertThat(r.getSurveyModeCode()).isNull();
    assertThat(r.getContextType()).isNull();
  }

  @Test
  void xmlSinCodeNiDescriptionUsaValoresPorDefecto() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    UpdateOfferResponse r = mapper.fromReply("<UpdateOfferRes><Otra>x</Otra></UpdateOfferRes>");

    // Then
    assertThat(r.getCode()).isEqualTo("ERROR");
    assertThat(r.getDescription()).isNotBlank();
    assertThat(r.getContextType()).isNull();
  }

  @Test
  void losNombresQueNoSonDelOutputDeBwNoSeLeen() {
    // Given
    String reply =
        "<Response><Code>000</Code><Description>OK</Description>"
            + "<SurveyModeCode>M</SurveyModeCode><ModeCmp>M</ModeCmp></Response>";

    // When
    UpdateOfferResponse r = mapper.fromReply(reply);

    // Then
    assertThat(r.getCode()).isEqualTo("ERROR");
    assertThat(r.getDescription()).isEqualTo("Respuesta del EMS sin descripción");
    assertThat(r.getSurveyModeCode()).isNull();
  }

  @Test
  void xmlMalFormadoLanzaIllegalState() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThatThrownBy(() -> mapper.fromReply("<Rs><ResponseCode>0</Rs>"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("No se pudo leer la respuesta XML del EMS");
  }

  @Test
  void xmlConDoctypeSeRechaza() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThatThrownBy(
            () ->
                mapper.fromReply(
                    "<!DOCTYPE a [<!ENTITY x \"y\">]><a><ResponseCode>&x;</ResponseCode></a>"))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void respuestaVaciaOrNulaLanzaIllegalState() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThatThrownBy(() -> mapper.fromReply(null)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> mapper.fromReply("  ")).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void unJsonYaNoSeLeeLanzaIllegalState() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When / Then
    assertThatThrownBy(() -> mapper.fromReply("{\"code\":\"000\",\"description\":\"OK\"}"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("No se pudo leer la respuesta XML del EMS");
  }

  private static final String RESPUESTA_REAL =
      "<ns0:UpdateOfferRs xmlns:ns0=\"urn:services\"><ns1:ResponseCode"
          + " xmlns:ns1=\"urn:types\">COP_UPDOF_0</ns1:ResponseCode><ns1:ResponseText"
          + " xmlns:ns1=\"urn:types\">Successfully update offer"
          + " off:mx:RETAILRS25:RH52KYVD39:116740699</ns1:ResponseText><ns1:ControlField"
          + " xmlns:ns1=\"urn:types\">2</ns1:ControlField><ns1:ControlField"
          + " xmlns:ns1=\"urn:types\">881362001797184</ns1:ControlField></ns0:UpdateOfferRs>";

  @Test
  void respuestaRealSeLeeResponseCodeResponseTextAndLosDosControlField() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    UpdateOfferResponse r = mapper.fromReply(RESPUESTA_REAL);

    // Then
    assertThat(r.getCode()).isEqualTo("COP_UPDOF_0");
    assertThat(r.getDescription())
        .isEqualTo("Successfully update offer off:mx:RETAILRS25:RH52KYVD39:116740699");
    assertThat(r.getContextType())
        .extracting(ControlFieldDto::getContextType)
        .containsExactly("2", "881362001797184");
  }

  @Test
  void respuestaRealConElSegundoControlFieldVacioLoConservaComoCadenaVacia() {
    // Given
    String reply =
        "<UpdateOfferRes><ResponseCode>COP_UPDOF_0</ResponseCode><ResponseText>ok</ResponseText>"
            + "<ControlField>3</ControlField><ControlField/></UpdateOfferRes>";

    // When
    UpdateOfferResponse r = mapper.fromReply(reply);

    // Then
    assertThat(r.getContextType())
        .extracting(ControlFieldDto::getContextType)
        .containsExactly("3", "");
  }

  @Test
  void xmlEncuentraLosCamposSinImportarLaRutaNiLaProfundidad() {
    // Given
    String plano = "<Rs><ResponseCode>7</ResponseCode><ResponseText>desc</ResponseText></Rs>";
    String profundo =
        "<a><b><c><d><ResponseCode>7</ResponseCode><ResponseText>desc</ResponseText></d></c></b>"
            + "</a>";
    String conOtroNombreDeRaiz =
        "<Cualquiera><Header/><Body><X><ResponseCode>7</ResponseCode>"
            + "<ResponseText>desc</ResponseText></X></Body></Cualquiera>";

    // When
    List<UpdateOfferResponse> respuestas =
        List.of(
            mapper.fromReply(plano),
            mapper.fromReply(profundo),
            mapper.fromReply(conOtroNombreDeRaiz));

    // Then
    for (UpdateOfferResponse r : respuestas) {
      assertThat(r.getCode()).isEqualTo("7");
      assertThat(r.getDescription()).isEqualTo("desc");
    }
  }

  @Test
  void unElementoConSoloEspaciosSeTomaComoSinValor() {
    // Given
    String reply =
        "<UpdateOfferRes><ResponseCode>  </ResponseCode>"
            + "<ResponseText>OK</ResponseText></UpdateOfferRes>";

    // When
    UpdateOfferResponse r = mapper.fromReply(reply);

    // Then
    assertThat(r.getCode()).isEqualTo("ERROR");
    assertThat(r.getDescription()).isEqualTo("OK");
  }
}
