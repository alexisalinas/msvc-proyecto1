package com.banamex.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Estatus, respuesta y plantilla configurados para un código de fulfillment. Los campos nulos no
 * se envían.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeStatus {

  /** Tipo de registro (record_type). */
  private String recordId;

  /** Canal (channel). */
  private String channelCode;

  /** Identificador del proceso de fulfillment (fulfillment_processid). */
  private String fulfillmentCode;

  /** Código del host (host_code). */
  private String hostName;

  /** Código de respuesta (response_code). */
  private String code;

  /** Estatus de la oferta (offer_status). */
  private String offerStatus;

  /** Texto de respuesta para el cliente (response_text). */
  private String clientResponseText;

  /** Plantilla del request (request_template). */
  private String templateText;

  /** Plantilla de la respuesta (response_template). */
  private String templateName;

  /** Nombre del campo de datos (data_field_name). */
  private String formFieldName;

  /** Nombre de la pantalla (screen_name). */
  private String screenName;

  /** Identificador del campo del canal (field_id_channel). */
  private String channelId;

  /** Identificador del campo oculto (hidden_field_id). */
  private String formFieldId;

  /** Origen de los datos (data_source). */
  private String sourceCode;

  /** Campo del origen de los datos (data_source_field). */
  private String sourceName;
}
