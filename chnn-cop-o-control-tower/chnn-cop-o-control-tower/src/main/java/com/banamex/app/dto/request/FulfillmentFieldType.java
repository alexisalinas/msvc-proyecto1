package com.banamex.app.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Campo de fulfillment (nombre y valor). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillmentFieldType {

  /** Nombre del campo. */
  private String formFieldName;

  /** Valor del campo. */
  private String trackValue;
}
