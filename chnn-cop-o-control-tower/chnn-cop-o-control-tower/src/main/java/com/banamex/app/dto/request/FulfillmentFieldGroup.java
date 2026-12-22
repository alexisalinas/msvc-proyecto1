package com.banamex.app.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Grupo de campos de fulfillment. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillmentFieldGroup {

  /** Campos de fulfillment. */
  private List<FulfillmentFieldType> fulfillmentField;

  /** Identificador del controlField. */
  private String contextType;
}
