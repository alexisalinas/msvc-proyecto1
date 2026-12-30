package com.banamex.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Servicio aprobado para un código de fulfillment. Los campos nulos no se envían. */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceMapping {

  /** Identificador del mapeo (cpsm_mapping_id). */
  private String transactionMappingIdentifier;

  /** Canal (cpsm_channel_id). */
  private String channelId;

  /** Nombre del servicio (cpsm_service_name). */
  private String productServiceName;

  /** Proceso de fulfillment (cpsm_fulfillment_processid). */
  private String fulfillmentCode;

  /** Estatus (cpsm_status). */
  private String status;

  /** Quién lo creó (cpsm_created_by). */
  private String createdChannel;

  /** Quién lo actualizó (cpsm_updated_by). */
  private String updatedByChannel;

  /** Quién lo autorizó (cpsm_auth_by). */
  private String authorizationCode;

  /** Observaciones (cpsm_remarks). */
  private String remarks;

  /** Inicio de la operación (cpsm_operationstarttimestamp). */
  private String operationStartTime;

  /** Fin de la operación (cpsm_operationendtimestamp). */
  private String operationEndTime;

  /** Bandera de prevalidación (cpsm_prevalidationflag). */
  private String firstNameFlag;

  /** Periodo de espera (cpsm_coolingperiodtime). */
  private String periodStartDate;
}
