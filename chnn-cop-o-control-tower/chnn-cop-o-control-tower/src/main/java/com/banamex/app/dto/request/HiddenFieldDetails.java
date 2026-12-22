package com.banamex.app.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Campo oculto de una pantalla. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HiddenFieldDetails {

  /** Id del campo oculto. */
  private String formFieldId;

  /** Nombre del campo oculto. */
  private String campaignName;

  /** Valor del campo oculto. */
  private String trackValue;

  /** Identificador del controlField. */
  private String contextType;
}
