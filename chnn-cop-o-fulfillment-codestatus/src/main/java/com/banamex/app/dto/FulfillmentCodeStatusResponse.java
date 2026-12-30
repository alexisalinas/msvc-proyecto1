package com.banamex.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Estatus y servicios configurados para un código de fulfillment. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FulfillmentCodeStatusResponse {

  /** Estatus y plantillas del código; no se envía si está vacío. */
  @JsonInclude(JsonInclude.Include.NON_EMPTY)
  private List<CodeStatus> codeStatus;

  /** Servicios relacionados con el código; no se envía si está vacío. */
  @JsonInclude(JsonInclude.Include.NON_EMPTY)
  private List<ServiceMapping> serviceMapping;
}
