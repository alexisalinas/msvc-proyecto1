package com.banamex.app.controller;

import com.banamex.app.dto.FulfillmentCodeStatusRequest;
import com.banamex.app.dto.FulfillmentCodeStatusResponse;
import com.banamex.app.dto.RequestHeaders;
import com.banamex.app.service.FulfillmentCodeStatusService;
import com.banamex.cops.commons.errors.headers.HeaderValidation;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Operación REST de estatus de códigos de fulfillment. */
@RestController
@RequiredArgsConstructor
@HeaderValidation
@RequestMapping("/v1/channels/cop/fulfillment/codes")
@SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Spring singleton bean injected by constructor")
public class FulfillmentCodeStatusController {

  private final FulfillmentCodeStatusService service;

  /**
   * Consulta los estatus y servicios de un código de fulfillment.
   *
   * @param httpHeaders headers de la petición; los valida la librería de errores
   * @param request cuerpo con el código de fulfillment
   * @return estatus y servicios del código
   */
  @PostMapping("/status")
  public ResponseEntity<FulfillmentCodeStatusResponse> getStatus(
      @RequestHeader HttpHeaders httpHeaders,
      @Valid @RequestBody FulfillmentCodeStatusRequest request) {
    return ResponseEntity.ok(service.getStatus(request, toHeaders(httpHeaders)));
  }

  private static RequestHeaders toHeaders(HttpHeaders httpHeaders) {
    Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    all.putAll(httpHeaders.toSingleValueMap());
    return RequestHeaders.builder()
        .uuid(all.get("uuid"))
        .channelId(all.get("ChannelId"))
        .countryCode(all.get("countryCode"))
        .sid(all.get("sid"))
        .all(all)
        .build();
  }
}
