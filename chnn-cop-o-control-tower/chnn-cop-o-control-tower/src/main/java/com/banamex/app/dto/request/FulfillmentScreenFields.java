package com.banamex.app.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Campo de una pantalla de fulfillment. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillmentScreenFields {

  /** Id del campo. */
  @NotBlank private String formFieldId;

  /** Nombre del campo. */
  private String formFieldName;

  /** Canal del campo. */
  @NotBlank private String formFieldType;

  /** Valor del campo. */
  @NotBlank private String trackValue;

  /** Campos ocultos. */
  private List<@Valid HiddenFieldDetails> hiddenFieldDetails;

  /** Identificador del controlField. */
  private String contextType;
}
