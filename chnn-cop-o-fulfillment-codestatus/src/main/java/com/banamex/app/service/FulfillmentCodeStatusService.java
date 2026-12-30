package com.banamex.app.service;

import com.banamex.app.audit.AuditLogService;
import com.banamex.app.client.FulfillmentMappingCache;
import com.banamex.app.config.FulfillmentCodeStatusProperties;
import com.banamex.app.dto.FulfillmentCodeStatusRequest;
import com.banamex.app.dto.FulfillmentCodeStatusResponse;
import com.banamex.app.dto.RequestHeaders;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Obtiene los estatus y servicios configurados para un código de fulfillment.
 *
 * <p>Si el código está en la lista de códigos válidos del yml, responde sus estatus y sus
 * servicios. Si no, responde los estatus configurados para código no válido, sin servicios. Los
 * datos salen de la configuración en memoria.
 */
@Service
@RequiredArgsConstructor
@SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Spring singleton bean injected by constructor")
public class FulfillmentCodeStatusService {

  private final FulfillmentCodeStatusProperties properties;
  private final FulfillmentMappingCache cache;
  private final AuditLogService auditLogService;

  /**
   * Consulta la configuración del código de fulfillment.
   *
   * @param request petición con el código
   * @param headers headers de la petición
   * @return estatus y servicios del código
   */
  public FulfillmentCodeStatusResponse getStatus(
      FulfillmentCodeStatusRequest request, RequestHeaders headers) {
    auditLogService.logRequest(headers, request);
    String code = request.getFulfillmentCode();
    FulfillmentCodeStatusResponse response =
        isValid(code) ? validCodeResponse(code) : invalidCodeResponse();
    auditLogService.logResponse(headers, response);
    return response;
  }

  private boolean isValid(String code) {
    return properties.getValidCodes().contains(code);
  }

  private FulfillmentCodeStatusResponse validCodeResponse(String code) {
    return FulfillmentCodeStatusResponse.builder()
        .codeStatus(cache.codeStatus(code))
        .serviceMapping(cache.serviceMapping(code))
        .build();
  }

  private FulfillmentCodeStatusResponse invalidCodeResponse() {
    return FulfillmentCodeStatusResponse.builder()
        .codeStatus(cache.invalidCodeStatus())
        .serviceMapping(List.of())
        .build();
  }
}
