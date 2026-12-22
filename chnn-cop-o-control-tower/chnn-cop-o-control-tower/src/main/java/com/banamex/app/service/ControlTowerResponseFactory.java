package com.banamex.app.service;

import com.banamex.app.config.ControlTowerProperties;
import com.banamex.app.dto.response.FulfillParametricOfferResponse;
import com.banamex.app.dto.response.FulfillmentResponseFieldsType;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Arma las respuestas del micro. */
@Component
@RequiredArgsConstructor
@SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Spring singleton bean injected by constructor")
public class ControlTowerResponseFactory {

  private final ControlTowerProperties properties;

  /**
   * Arma la respuesta exitosa.
   *
   * @param fields campos que devuelve el backend (puede ser {@code null})
   * @param contextType contextType de la peticion
   * @return respuesta con el codigo y la descripcion de exito del yml
   */
  public FulfillParametricOfferResponse success(
      List<FulfillmentResponseFieldsType> fields, String contextType) {
    return FulfillParametricOfferResponse.builder()
        .code(properties.getResponse().getSuccessCode())
        .description(properties.getResponse().getSuccessDescription())
        .fulfillmentResponseFields(fields == null || fields.isEmpty() ? null : List.copyOf(fields))
        .contextType(contextType)
        .build();
  }
}
