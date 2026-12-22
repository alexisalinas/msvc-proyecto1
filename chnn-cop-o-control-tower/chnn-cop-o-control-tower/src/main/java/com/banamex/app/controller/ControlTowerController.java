package com.banamex.app.controller;

import com.banamex.app.constant.ControlTowerConstants;
import com.banamex.app.dto.ControlTowerHeaders;
import com.banamex.app.dto.request.FulfillParametricOfferRequest;
import com.banamex.app.dto.response.FulfillParametricOfferResponse;
import com.banamex.app.service.ControlTowerService;
import com.banamex.cops.commons.errors.headers.HeaderValidation;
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

/** Endpoint REST del fulfillment de ofertas parametricas. */
@RestController
@RequestMapping(ControlTowerConstants.BASE_PATH)
@RequiredArgsConstructor
@HeaderValidation
public class ControlTowerController {

  private final ControlTowerService controlTowerService;

  /**
   * Recibe la peticion, junta los headers y delega al servicio.
   *
   * @param httpHeaders headers HTTP (los valida la libreria de errores)
   * @param request cuerpo de la peticion
   * @return respuesta del fulfillment
   */
  @PostMapping
  public ResponseEntity<FulfillParametricOfferResponse> fulfillParametricOffer(
      @RequestHeader HttpHeaders httpHeaders,
      @RequestBody @Valid FulfillParametricOfferRequest request) {
    return ResponseEntity.ok(controlTowerService.fulfill(request, toHeaders(httpHeaders)));
  }

  /**
   * Copia los headers con valor a un mapa sin distinguir mayusculas.
   *
   * @param httpHeaders headers HTTP
   * @return headers que usa la logica
   */
  ControlTowerHeaders toHeaders(HttpHeaders httpHeaders) {
    Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    httpHeaders.forEach(
        (name, values) -> {
          if (values != null && !values.isEmpty()) {
            all.put(name, values.get(0));
          }
        });
    return ControlTowerHeaders.builder()
        .uuid(all.get(ControlTowerConstants.HEADER_UUID))
        .channelId(all.get(ControlTowerConstants.HEADER_CHANNEL_ID))
        .countryCode(all.get(ControlTowerConstants.HEADER_COUNTRY_CODE))
        .sid(all.get(ControlTowerConstants.HEADER_SID))
        .businessCode(all.get(ControlTowerConstants.HEADER_BUSINESS_CODE))
        .all(all)
        .build();
  }
}
