package com.banamex.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Respuesta del fulfillment de una oferta parametrica. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillParametricOfferResponse {

  /** Codigo de respuesta. */
  private String code;

  /** Descripcion del resultado. */
  private String description;

  /** Campos de respuesta. */
  private List<FulfillmentResponseFieldsType> fulfillmentResponseFields;

  /** Identificador del controlField. */
  private String contextType;
}
