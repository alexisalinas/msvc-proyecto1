package com.banamex.app.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Detalle de las pantallas de fulfillment. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillmentScreenDetails {

  /** Pantallas de fulfillment. */
  private List<@Valid FulfillmentScreens> fulfillmentScreens;

  /** Identificador del controlField. */
  private String contextType;
}
