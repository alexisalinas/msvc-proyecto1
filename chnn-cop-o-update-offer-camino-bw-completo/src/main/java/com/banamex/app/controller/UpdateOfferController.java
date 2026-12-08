package com.banamex.app.controller;

import com.banamex.app.dto.UpdateOfferHeaders;
import com.banamex.app.dto.UpdateOfferRequest;
import com.banamex.app.dto.UpdateOfferResponse;
import com.banamex.app.service.UpdateOfferService;
import com.banamex.cops.commons.errors.headers.HeaderValidation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST de la operación de actualización de ofertas. Expone {@code POST
 * /sd-campaing-management/v1/update-offer}. Los headers obligatorios los valida la librería de
 * errores con {@code @HeaderValidation}; el controlador solo reúne headers y body y delega el flujo
 * en {@link UpdateOfferService}.
 */
@Slf4j
@RestController
@RequestMapping("/sd-campaing-management/v1/update-offer")
@RequiredArgsConstructor
@HeaderValidation
public class UpdateOfferController {

  /** Servicio que ejecuta el flujo de la actualización. */
  private final UpdateOfferService updateOfferService;

  /**
   * Actualiza una o varias ofertas. Responde 200 aunque una oferta falle: el resultado de cada una
   * viaja en su propio {@code code} y {@code description}. Los errores de headers o de body los
   * resuelve la librería de errores antes de llegar aquí.
   *
   * @param httpHeaders todos los headers recibidos
   * @param requests ofertas a actualizar
   * @return una respuesta por oferta, en el mismo orden de la petición
   */
  @PostMapping
  public ResponseEntity<List<UpdateOfferResponse>> updateOffer(
      @RequestHeader HttpHeaders httpHeaders,
      @RequestBody List<@Valid UpdateOfferRequest> requests) {

    List<UpdateOfferResponse> responses =
        updateOfferService.updateOffer(requests, toHeaders(httpHeaders));

    return ResponseEntity.ok(responses);
  }

  /**
   * Arma los headers del flujo: los 4 que usa la lógica y el mapa de todos los recibidos. No valida
   * nada: cuáles son obligatorios y qué valores aceptan lo decide {@code @HeaderValidation}.
   *
   * @param httpHeaders headers de la petición
   * @return headers del flujo; los que no llegaron quedan en {@code null}
   */
  private static UpdateOfferHeaders toHeaders(HttpHeaders httpHeaders) {
    return UpdateOfferHeaders.builder()
        .uuid(httpHeaders.getFirst("uuid"))
        .channelId(httpHeaders.getFirst("ChannelId"))
        .countryCode(httpHeaders.getFirst("countryCode"))
        .sid(httpHeaders.getFirst("sid"))
        .all(allHeaders(httpHeaders))
        .build();
  }

  /**
   * Copia todos los headers recibidos en un mapa que no distingue mayúsculas, con el primer valor
   * de cada uno.
   *
   * @param httpHeaders headers de la petición
   * @return mapa de nombre a primer valor
   */
  private static Map<String, String> allHeaders(HttpHeaders httpHeaders) {
    Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    if (httpHeaders != null) {
      httpHeaders.forEach(
          (name, values) -> {
            if (values != null && !values.isEmpty()) {
              all.put(name, values.get(0));
            }
          });
    }
    return all;
  }
}
