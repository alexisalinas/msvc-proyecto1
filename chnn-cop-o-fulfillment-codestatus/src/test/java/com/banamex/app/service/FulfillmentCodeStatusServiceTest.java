package com.banamex.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banamex.app.audit.AuditLogService;
import com.banamex.app.client.FulfillmentMappingCache;
import com.banamex.app.config.FulfillmentCodeStatusProperties;
import com.banamex.app.dto.CodeStatus;
import com.banamex.app.dto.FulfillmentCodeStatusRequest;
import com.banamex.app.dto.FulfillmentCodeStatusResponse;
import com.banamex.app.dto.RequestHeaders;
import com.banamex.app.dto.ServiceMapping;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FulfillmentCodeStatusServiceTest {

  private FulfillmentMappingCache cache;
  private AuditLogService auditLogService;
  private FulfillmentCodeStatusService service;
  private final RequestHeaders headers = RequestHeaders.builder().uuid("u-1").build();

  @BeforeEach
  void setUp() {
    FulfillmentCodeStatusProperties properties = new FulfillmentCodeStatusProperties();
    properties.setValidCodes(List.of("CARDACT", "MTCPRT"));
    cache = mock(FulfillmentMappingCache.class);
    auditLogService = mock(AuditLogService.class);
    service = new FulfillmentCodeStatusService(properties, cache, auditLogService);
  }

  @Test
  void unCodigoValidoRespondeSusEstatusYSusServicios() {
    // Given
    List<CodeStatus> statuses = List.of(CodeStatus.builder().fulfillmentCode("CARDACT").build());
    List<ServiceMapping> mappings =
        List.of(ServiceMapping.builder().fulfillmentCode("CARDACT").build());
    when(cache.codeStatus("CARDACT")).thenReturn(statuses);
    when(cache.serviceMapping("CARDACT")).thenReturn(mappings);

    // When
    FulfillmentCodeStatusResponse response = service.getStatus(request("CARDACT"), headers);

    // Then
    assertThat(response.getCodeStatus()).isEqualTo(statuses);
    assertThat(response.getServiceMapping()).isEqualTo(mappings);
    verify(cache, never()).invalidCodeStatus();
    verify(auditLogService).logRequest(headers, request("CARDACT"));
    verify(auditLogService).logResponse(headers, response);
  }

  @Test
  void unCodigoNoValidoRespondeLosEstatusDeCodigoInvalidoSinServicios() {
    // Given
    List<CodeStatus> invalid = List.of(CodeStatus.builder().hostName("-99").build());
    when(cache.invalidCodeStatus()).thenReturn(invalid);

    // When
    FulfillmentCodeStatusResponse response = service.getStatus(request("XYZ"), headers);

    // Then
    assertThat(response.getCodeStatus()).isEqualTo(invalid);
    assertThat(response.getServiceMapping()).isEmpty();
    verify(cache, never()).codeStatus(any());
    verify(cache, never()).serviceMapping(any());
  }

  @Test
  void laComparacionDelCodigoDistingueMayusculas() {
    // Given
    when(cache.invalidCodeStatus()).thenReturn(List.of());

    // When
    service.getStatus(request("cardact"), headers);

    // Then
    verify(cache).invalidCodeStatus();
    verify(cache, never()).codeStatus(any());
  }

  private static FulfillmentCodeStatusRequest request(String code) {
    return FulfillmentCodeStatusRequest.builder().fulfillmentCode(code).build();
  }
}
