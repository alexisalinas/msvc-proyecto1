package com.banamex.app.service;

import com.banamex.app.dto.ControlTowerHeaders;
import com.banamex.app.dto.request.FulfillParametricOfferRequest;
import com.banamex.app.dto.response.FulfillParametricOfferResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Orquesta el fulfillment de una oferta parametrica. Los pasos del proceso se agregan aqui. */
@Service
@RequiredArgsConstructor
public class ControlTowerService {

  private final ControlTowerResponseFactory responseFactory;

  /**
   * Procesa el fulfillment de una oferta parametrica.
   *
   * @param request peticion
   * @param headers headers de la peticion
   * @return respuesta exitosa
   */
  public FulfillParametricOfferResponse fulfill(
      FulfillParametricOfferRequest request, ControlTowerHeaders headers) {
    return responseFactory.success(null, request.getContextType());
  }
}
