package com.banamex.app.audit;

import static org.assertj.core.api.Assertions.assertThatCode;

import com.banamex.app.dto.CodeStatus;
import com.banamex.app.dto.FulfillmentCodeStatusRequest;
import com.banamex.app.dto.FulfillmentCodeStatusResponse;
import com.banamex.app.dto.RequestHeaders;
import java.util.List;
import org.junit.jupiter.api.Test;

class AuditLogServiceTest {

  private final AuditLogService auditLogService = new AuditLogService();
  private final RequestHeaders headers =
      RequestHeaders.builder().uuid("u-1").channelId("CBOL").build();

  @Test
  void registraLaPeticion() {
    // Given
    FulfillmentCodeStatusRequest request =
        FulfillmentCodeStatusRequest.builder().fulfillmentCode("PTERM").build();

    // When / Then
    assertThatCode(() -> auditLogService.logRequest(headers, request)).doesNotThrowAnyException();
  }

  @Test
  void registraLaRespuestaConListasONulas() {
    // Given
    FulfillmentCodeStatusResponse withData =
        FulfillmentCodeStatusResponse.builder()
            .codeStatus(List.of(CodeStatus.builder().build()))
            .serviceMapping(List.of())
            .build();
    FulfillmentCodeStatusResponse empty = new FulfillmentCodeStatusResponse();

    // When / Then
    assertThatCode(() -> auditLogService.logResponse(headers, withData))
        .doesNotThrowAnyException();
    assertThatCode(() -> auditLogService.logResponse(headers, empty)).doesNotThrowAnyException();
  }
}
