package com.banamex.app.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Peticion de fulfillment de una oferta parametrica. */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FulfillParametricOfferRequest {

  /** Codigo de canal. */
  @NotBlank private String channelCode;

  /** Id de campana. */
  @NotBlank private String campaignId;

  /** Id de ola. */
  @NotBlank private String waveId;

  /** Id de cliente. */
  @NotBlank private String customerId;

  /** Numero de cuenta. */
  private String accountNumber;

  /** Numero de tarjeta. */
  private String cardNumber;

  /** Estatus de la oferta. */
  private String status;

  /** Id del proceso de fulfillment. */
  @NotBlank private String fulfillmentTrackerFlag;

  /** Id de la accion. */
  @NotBlank private String interactionId;

  /** Id de configuracion. */
  private String configurationId;

  /** Codigo de idioma. */
  private String languageCode;

  /** Detalle de pantallas de fulfillment. */
  @Valid private FulfillmentScreenDetails fulfillmentScreenDetails;

  /** Grupo de campos de fulfillment. */
  @Valid private FulfillmentFieldGroup fulfillmentFieldGroup;

  /** Identificador del controlField. */
  private String contextType;

  /** Identificador del offerStatus. */
  private String offerStatus;
}
