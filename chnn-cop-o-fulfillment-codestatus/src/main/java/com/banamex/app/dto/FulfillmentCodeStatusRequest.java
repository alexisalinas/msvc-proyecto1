package com.banamex.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Petición de estatus de un código de fulfillment. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FulfillmentCodeStatusRequest {

  /** Identificador del proceso de fulfillment. */
  @NotBlank
  private String fulfillmentCode;
}
