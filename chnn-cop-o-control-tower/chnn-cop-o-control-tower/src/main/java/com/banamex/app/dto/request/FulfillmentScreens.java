package com.banamex.app.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Pantalla de fulfillment. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillmentScreens {

  /** Id de pantalla. */
  @NotBlank private String screeningIdentifier;

  /** Nombre de pantalla. */
  @NotBlank private String screenName;

  /** Canal de la pantalla. */
  @NotBlank private String screeningMode;

  /** Campos de la pantalla. */
  private List<@Valid FulfillmentScreenFields> fulfillmentScreenFields;

  /** Identificador del controlField. */
  private String contextType;
}
