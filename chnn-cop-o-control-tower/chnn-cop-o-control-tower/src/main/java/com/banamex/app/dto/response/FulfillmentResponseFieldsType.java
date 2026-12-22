package com.banamex.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Campo de la respuesta (nombre y valor). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillmentResponseFieldsType {

  /** Nombre del campo. */
  private String formFieldName;

  /** Valor del campo. */
  private String trackValue;
}
