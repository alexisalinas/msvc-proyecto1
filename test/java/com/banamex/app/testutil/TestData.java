package com.banamex.app.testutil;

import com.banamex.app.dto.ControlFieldDto;
import com.banamex.app.dto.UpdateOfferHeaders;
import com.banamex.app.dto.UpdateOfferRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Shared test data. */
public final class TestData {

  private TestData() {}

  public static final String USER_TEXT =
      "{\"userField1\":\"valor 1\",\"userField2\":\"valor 2\",\"userField30\":\"valor"
          + " 30\",\"userField100\":\"valor 100\"}";

  /** Time at which the request is received (used by UpdateTime and transactionTime). */
  public static LocalDateTime requestTime() {
    return LocalDateTime.of(2026, 10, 26, 10, 54, 55, 852_000_000);
  }

  /** Sample request with all the mandatory fields. */
  public static UpdateOfferRequest request() {
    UpdateOfferRequest r = new UpdateOfferRequest();
    r.setChannelCode("CAT");
    r.setCampaignId("CAMP001");
    r.setWaveId("WAVE01");
    r.setCustomerId("12345678");
    r.setAccountNumber("00112233445566");
    r.setCardNumber("1234567812345678");
    r.setOfferSource("WEB");
    r.setOfferPriority("1");
    r.setAssignedBy("USER1");
    r.setAssignedTo("AGENT1");
    r.setDepartmentId("DEP1");
    r.setBranchId("BR1");
    r.setAppointmentDate("2026-10-25");
    r.setAppointmentStartTime("10:30:00");
    r.setAppointmentEndTime("11:00:00");
    r.setOfferedNumber("Y");
    r.setOfferStatus("01");
    r.setReasonCode("R01");
    r.setReasonDescription("Prueba");
    r.setAmount("100.50");
    r.setOfferActionCode("UPD");
    r.setComments("Comentario de prueba");
    r.setUserText(USER_TEXT);
    r.setContactIndicatorNumber("5555555555");
    r.setCustomerReferenceNumber("REF123");
    r.setGiftCode("GIFT1");
    r.setGiftConfirmationNumber("GC1");
    r.setFulfillmentTrackerFlag("FT1");
    r.setLevelCode("LV1");
    r.setSchemaVersion("1.0");
    r.setWorkgroupId("WG1");
    r.setAgentName("Agente Uno");
    r.setDivisionCode("DIV1");
    r.setBranchRegionIdentifier("REG1");
    r.setAreaIdentifier("AREA1");
    r.setContactType("PHONE");
    r.setOfferCategory("CAT1");
    r.setBranchName("Sucursal");
    r.setPurpose("Proposito");
    r.setDepartmentName("COPS");
    r.setResponseChannel("SMS");
    r.setCustomerEmailAddress("a@b.com");
    r.setFulfillmentCode("SCRIPT1");
    r.setContextType(
        List.of(
            ControlFieldDto.builder().contextType("controlField1").build(),
            ControlFieldDto.builder().contextType("controlField2").build()));
    return r;
  }

  /** Request with only the 4 mandatory fields. */
  public static UpdateOfferRequest minimalRequest() {
    UpdateOfferRequest r = new UpdateOfferRequest();
    r.setChannelCode("CAT");
    r.setCampaignId("CAMP001");
    r.setWaveId("WAVE01");
    r.setCustomerId("12345678");
    return r;
  }

  /** Headers of a complete call: the ones in the swagger plus others seen in the request log. */
  public static UpdateOfferHeaders headers() {
    Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    all.put("uuid", "uuid-1");
    all.put("ChannelId", "CAT");
    all.put("client_id", "client-123");
    all.put("countryCode", "MX");
    all.put("Org", "1");
    all.put("OrgUnit", "1");
    all.put("TerminalID", "0001");
    all.put("UserID", "92023797");
    return UpdateOfferHeaders.builder()
        .uuid("uuid-1")
        .channelId("CAT")
        .countryCode("MX")
        .sid("sid-1")
        .all(all)
        .build();
  }
}
