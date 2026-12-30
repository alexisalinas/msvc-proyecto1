package com.banamex.app.repository;

/**
 * Consultas de la configuración de fulfillment.
 *
 * <p>Las dos traen todas las filas de todos los códigos; {@code FulfillmentMappingCache} las
 * separa por código y las guarda en memoria.
 */
public final class FulfillmentMappingQuery {

  /** Estatus, plantillas y campos de todos los códigos de fulfillment. */
  public static final String FIND_ALL_CODE_STATUS =
      "SELECT CPFM_RECORD_TYPE, CPFM_CHANNEL, CPFM_FULFILLMENT_PROCESSID, CPFM_HOST_CODE, "
          + "CPFM_RESPONSE_CODE, CPFM_OFFER_STATUS, CPFM_RESPONSE_TEXT, CPFM_REQUEST_TEMPLATE, "
          + "CPFM_RESPONSE_TEMPLATE, CPFM_DATA_FIELD_NAME, CPFM_SCREEN_NAME, "
          + "CPFM_FIELD_ID_CHANNEL, CPFM_HIDDEN_FIELD_ID, CPFM_DATA_SOURCE, "
          + "CPFM_DATA_SOURCE_FIELD "
          + "FROM COP_PRMTC_FULFILLMENT_MAPPING cpfm "
          + "WHERE (CPFM_MAPPING_ID IN (SELECT CPSM_MAPPING_ID FROM COP_PRMTC_SERVICE_MAPPING "
          + "WHERE CPSM_STATUS = 'APPROVED') OR CPFM_MAPPING_ID IS NULL) "
          + "AND CPFM_RECORD_TYPE IN ('STATUSCODE', 'TEMPLATEDATA', 'REQUESTFIELD', 'SMSTEMPLATE')";

  /** Servicios aprobados de todos los códigos de fulfillment. */
  public static final String FIND_ALL_SERVICE_MAPPING =
      "SELECT CPSM_MAPPING_ID, CPSM_CHANNEL_ID, CPSM_SERVICE_NAME, CPSM_FULFILLMENT_PROCESSID, "
          + "CPSM_STATUS, CPSM_CREATED_BY, CPSM_UPDATED_BY, CPSM_AUTH_BY, CPSM_REMARKS, "
          + "CPSM_OPERATIONSTARTTIMESTAMP, CPSM_OPERATIONENDTIMESTAMP, "
          + "CPSM_PREVALIDATIONFLAG, CPSM_COOLINGPERIODTIME "
          + "FROM COP_PRMTC_SERVICE_MAPPING "
          + "WHERE CPSM_CHANNEL_ID IN ('ATM', 'CBOL', 'MOBILE_APP', 'IVR') "
          + "AND CPSM_STATUS = 'APPROVED'";

  private FulfillmentMappingQuery() {}
}
