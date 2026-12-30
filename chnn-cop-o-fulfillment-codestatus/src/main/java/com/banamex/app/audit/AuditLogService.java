package com.banamex.app.audit;

import com.banamex.app.dto.FulfillmentCodeStatusRequest;
import com.banamex.app.dto.FulfillmentCodeStatusResponse;
import com.banamex.app.dto.RequestHeaders;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Escribe en el log lo que recibe y lo que responde el micro. */
@Slf4j
@Service
public class AuditLogService {

  /**
   * Registra la petición recibida.
   *
   * @param headers headers de la petición
   * @param request cuerpo de la petición
   */
  public void logRequest(RequestHeaders headers, FulfillmentCodeStatusRequest request) {
    log.info(
        "[REQUEST] uuid={} channelId={} fulfillmentCode={}",
        headers.getUuid(),
        headers.getChannelId(),
        request.getFulfillmentCode());
  }

  /**
   * Registra la respuesta enviada.
   *
   * @param headers headers de la petición
   * @param response respuesta enviada
   */
  public void logResponse(RequestHeaders headers, FulfillmentCodeStatusResponse response) {
    log.info(
        "[RESPONSE] uuid={} codeStatus={} serviceMapping={}",
        headers.getUuid(),
        size(response.getCodeStatus()),
        size(response.getServiceMapping()));
  }

  private static int size(List<?> list) {
    return list == null ? 0 : list.size();
  }
}
