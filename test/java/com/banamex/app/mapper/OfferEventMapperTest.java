package com.banamex.app.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.banamex.app.dto.UpdateOfferRequest;
import com.banamex.app.testutil.TestData;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests of {@code OfferEventMapper}. */
class OfferEventMapperTest {

  private OfferEventMapper mapper;

  @BeforeEach
  void setUp() {
    mapper = new OfferEventMapper(new UserTextParser(JsonMapper.builder().build()));
  }

  @Test
  void camposObligatoriosSiempreSeEscribenVaciosSiNoHayDato() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.minimalRequest(), null, null);

    // Then
    assertThat(m)
        .containsEntry("RequestingChannel", "CAT")
        .containsEntry("CampaignID", "CAMP001")
        .containsEntry("WaveID", "WAVE01");
    for (String k :
        List.of(
            "AccountNO",
            "CardNO",
            "AssignedBy",
            "ApptStartTime",
            "ApptEndTime",
            "ReasonCode",
            "ReasonDescription",
            "Comments",
            "ContactNumber",
            "OfferStatus",
            "SysVersion",
            "OfferSource",
            "UserField1",
            "UserField20",
            "UserField29",
            "OfferAction",
            "GiftCode",
            "GiftConfirmationNO",
            "ContactReference",
            "LVCode",
            "UpdatedBy",
            "UpdateTime",
            "ContactType",
            "ContactInfo",
            "DepartmentName")) {
      assertThat(m).as(k).containsEntry(k, "");
    }
  }

  @Test
  void camposOpcionalesNoSeEscribenSinValor() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.minimalRequest(), null, null);

    // Then
    assertThat(m)
        .doesNotContainKeys(
            "AgentID",
            "ApptDate",
            "ApptConfirmation",
            "FulfillmentReferencedNO",
            "ProbabilityAmount",
            "Department",
            "Branch",
            "Priority",
            "Workgroup",
            "ControlField",
            "LocationIndicator",
            "AreaID",
            "DivisionID",
            "RegionID",
            "AgentName",
            "OfferCategory",
            "BranchName",
            "ChannelResponse",
            "Purpose",
            "CustomerEmail",
            "FulfillmentScript",
            "UserField21",
            "UserField100");
  }

  @Test
  void losNombresNuevosSeMapeanAlCampoDelEvento() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(m)
        .containsEntry("RequestingChannel", "CAT")
        .containsEntry("AccountNO", "00112233445566")
        .containsEntry("CardNO", "1234567812345678")
        .containsEntry("AgentID", "AGENT1")
        .containsEntry("ApptConfirmation", "Y")
        .containsEntry("ContactNumber", "5555555555")
        .containsEntry("ContactInfo", "5555555555")
        .containsEntry("SysVersion", "1.0")
        .containsEntry("OfferAction", "UPD")
        .containsEntry("GiftConfirmationNO", "GC1")
        .containsEntry("FulfillmentReferencedNO", "FT1")
        .containsEntry("ProbabilityAmount", "100.50")
        .containsEntry("Department", "DEP1")
        .containsEntry("Branch", "BR1")
        .containsEntry("ContactReference", "REF123")
        .containsEntry("Priority", "1")
        .containsEntry("Workgroup", "WG1")
        .containsEntry("LVCode", "LV1")
        .containsEntry("AreaID", "AREA1")
        .containsEntry("DivisionID", "DIV1")
        .containsEntry("RegionID", "REG1")
        .containsEntry("AgentName", "Agente Uno")
        .containsEntry("ChannelResponse", "SMS")
        .containsEntry("CustomerEmail", "a@b.com")
        .containsEntry("FulfillmentScript", "SCRIPT1")
        .containsEntry("Purpose", "Proposito");
  }

  @Test
  void controlFieldAndLocationIndicatorSalenDeContextType() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(m)
        .containsEntry("ControlField", "controlField1")
        .containsEntry("LocationIndicator", "controlField2");
  }

  @Test
  void contextTypeConUnSoloElementoNoEscribeLocationIndicator() {
    // Given
    UpdateOfferRequest r = TestData.request();
    r.setContextType(List.of(r.getContextType().get(0)));

    // When
    Map<String, String> m = mapper.map(r, TestData.requestTime(), null);

    // Then
    assertThat(m)
        .containsEntry("ControlField", "controlField1")
        .doesNotContainKey("LocationIndicator");
  }

  @Test
  void userFieldsVienenDeUserTextAndSalenCorridos() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(m)
        .containsEntry("UserField1", "valor 1")
        .containsEntry("UserField2", "valor 2")
        .containsEntry("UserField3", "")
        .containsEntry("UserField30", "valor 30")
        .containsEntry("UserField100", "valor 100")
        .doesNotContainKeys("UserField21", "UserField99");

    List<String> primeros = new ArrayList<>();
    for (int i = 1; i <= 20; i++) {
      primeros.add("UserField" + i);
    }
    List<String> keys = new ArrayList<>(m.keySet());
    int first = keys.indexOf("UserField1");
    assertThat(keys.subList(first, first + 20)).containsExactlyElementsOf(primeros);
    int segundo = keys.indexOf("UserField29");
    assertThat(keys.subList(segundo, segundo + 3))
        .containsExactly("UserField29", "UserField30", "UserField100");
  }

  @Test
  void elElementoUserField29SiempreSeEscribe() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.minimalRequest(), null, null);

    // Then
    assertThat(m).containsEntry("UserField29", "");
  }

  @Test
  void lasHorasQuitanLosSegundosCuandoVienenTresPartes() {
    // Given
    UpdateOfferRequest r = TestData.request();
    r.setAppointmentStartTime("10:30:00");
    r.setAppointmentEndTime("11:00");

    // When
    Map<String, String> m = mapper.map(r, TestData.requestTime(), null);

    // Then
    assertThat(m).containsEntry("ApptStartTime", "10:30").containsEntry("ApptEndTime", "11:00");
  }

  @Test
  void laFechaDeLaCitaSeEnviaTalCual() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(m).containsEntry("ApptDate", "2026-10-25");
  }

  @Test
  void sinFechaDeCitaNoSeEscribeApptDate() {
    // Given
    UpdateOfferRequest r = TestData.request();
    r.setAppointmentDate("  ");

    // When
    Map<String, String> m = mapper.map(r, TestData.requestTime(), null);

    // Then
    assertThat(m).doesNotContainKey("ApptDate");
  }

  @Test
  void customerNoQuedaTalComoLlega() {
    // Given
    // (no preconditions of its own)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(m).containsEntry("CustomerNO", "12345678");
  }

  @Test
  void customerNoVacioQuedaVacio() {
    // Given
    UpdateOfferRequest r = TestData.request();
    r.setCustomerId("");

    // When
    Map<String, String> m = mapper.map(r, TestData.requestTime(), null);

    // Then
    assertThat(m).containsEntry("CustomerNO", "");
  }

  @Test
  void updateTimeEsLaHoraDeInicioSinOffset() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(m).containsEntry("UpdateTime", "2026-10-26T10:54:55.852");
  }

  @Test
  void elOrdenInicialEsElDelMapperDeBw() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    List<String> keys =
        new ArrayList<>(mapper.map(TestData.request(), TestData.requestTime(), null).keySet());

    // Then
    assertThat(keys.subList(0, 8))
        .containsExactly(
            "RequestingChannel",
            "CampaignID",
            "WaveID",
            "AccountNO",
            "CardNO",
            "AssignedBy",
            "AgentID",
            "ApptDate");
    assertThat(keys.indexOf("OfferSource") + 1).isEqualTo(keys.indexOf("UserField1"));
    assertThat(keys.indexOf("UserField20") + 1).isEqualTo(keys.indexOf("OfferAction"));
    assertThat(keys.indexOf("ControlField") + 1).isEqualTo(keys.indexOf("UserField29"));
    assertThat(keys.indexOf("UserField100")).isLessThan(keys.indexOf("AreaID"));
  }

  @Test
  void elOrdenDeTodosLosCamposEsElDelInputDeBw() {
    // Given
    List<String> bw =
        new ArrayList<>(
            List.of(
                "RequestingChannel",
                "CampaignID",
                "WaveID",
                "AccountNO",
                "CardNO",
                "AssignedBy",
                "AgentID",
                "ApptDate",
                "ApptStartTime",
                "ApptEndTime",
                "ApptConfirmation",
                "ReasonCode",
                "ReasonDescription",
                "Comments",
                "ContactNumber",
                "OfferStatus",
                "SysVersion",
                "CustomerNO",
                "OfferSource"));
    for (int i = 1; i <= 20; i++) {
      bw.add("UserField" + i);
    }
    bw.addAll(
        List.of(
            "OfferAction",
            "GiftCode",
            "GiftConfirmationNO",
            "FulfillmentReferencedNO",
            "ProbabilityAmount",
            "Department",
            "Branch",
            "ContactReference",
            "Priority",
            "Workgroup",
            "LVCode",
            "UpdatedBy",
            "UpdateTime",
            "ControlField"));
    for (int i = 21; i <= 100; i++) {
      bw.add("UserField" + i);
    }
    bw.addAll(
        List.of(
            "AreaID",
            "DivisionID",
            "RegionID",
            "AgentName",
            "ContactType",
            "ContactInfo",
            "OfferCategory",
            "BranchName",
            "DepartmentName",
            "ChannelResponse",
            "LocationIndicator",
            "CustomerEmail",
            "FulfillmentScript"));

    // When
    List<String> keys =
        new ArrayList<>(mapper.map(TestData.request(), TestData.requestTime(), "u").keySet());

    // Then
    List<String> conocidas = keys.stream().filter(bw::contains).toList();
    assertThat(conocidas).isEqualTo(bw.stream().filter(keys::contains).toList());
  }

  @Test
  void ningunaClaveSeRepite() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(new ArrayList<>(m.keySet())).doesNotHaveDuplicates();
  }

  @Test
  void updatedByLlevaElClientIdDelHeader() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), "client-123");

    // Then
    assertThat(m.get("UpdatedBy")).isEqualTo("client-123");
  }

  @Test
  void sinClientIdUpdatedByVaVacioPeroElElementoSiSeEscribe() {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    Map<String, String> m = mapper.map(TestData.request(), TestData.requestTime(), null);

    // Then
    assertThat(m).containsKey("UpdatedBy");
    assertThat(m.get("UpdatedBy")).isNullOrEmpty();
  }

  @Test
  void unElementoNuloEnContextTypeSeIgnora() {
    // Given
    UpdateOfferRequest r = TestData.request();
    var campos = new ArrayList<>(r.getContextType());
    campos.set(0, null);
    r.setContextType(campos);

    // When
    Map<String, String> m = mapper.map(r, TestData.requestTime(), null);

    // Then
    assertThat(m)
        .doesNotContainKey("ControlField")
        .containsEntry("LocationIndicator", "controlField2");
  }

  @Test
  void unaHoraVaciaOrNulaSeEscribeVacia() {
    // Given
    UpdateOfferRequest r = TestData.request();
    r.setAppointmentStartTime("");
    r.setAppointmentEndTime(null);

    // When
    Map<String, String> m = mapper.map(r, TestData.requestTime(), null);

    // Then
    assertThat(m).containsEntry("ApptStartTime", "").containsEntry("ApptEndTime", "");
  }
}
