package com.banamex.app.repository;

import com.banamex.app.dto.CodeStatus;
import com.banamex.app.dto.ServiceMapping;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Ejecuta las consultas de {@link FulfillmentMappingQuery} y convierte cada fila al objeto del
 * contrato. El límite de tiempo de cada consulta sale de {@code
 * spring.jdbc.template.query-timeout} (10 s).
 *
 * <p>Las columnas CLOB ({@code CPFM_REQUEST_TEMPLATE}, {@code CPFM_RESPONSE_TEMPLATE}) se leen
 * completas con {@code getString}.
 */
@Repository
@RequiredArgsConstructor
@SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Spring singleton bean injected by constructor")
public class FulfillmentMappingRepository {

  private final JdbcTemplate jdbcTemplate;

  /**
   * Estatus, plantillas y campos de todos los códigos.
   *
   * @return todas las filas; lista vacía si no hay
   */
  public List<CodeStatus> findAllCodeStatus() {
    return jdbcTemplate.query(
        FulfillmentMappingQuery.FIND_ALL_CODE_STATUS, FulfillmentMappingRepository::toCodeStatus);
  }

  /**
   * Servicios aprobados de todos los códigos.
   *
   * @return todas las filas; lista vacía si no hay
   */
  public List<ServiceMapping> findAllServiceMapping() {
    return jdbcTemplate.query(
        FulfillmentMappingQuery.FIND_ALL_SERVICE_MAPPING,
        FulfillmentMappingRepository::toServiceMapping);
  }

  /** Convierte una fila de {@code COP_PRMTC_FULFILLMENT_MAPPING} al contrato. */
  static CodeStatus toCodeStatus(ResultSet rs, int rowNum) throws SQLException {
    return CodeStatus.builder()
        .recordId(rs.getString("CPFM_RECORD_TYPE"))
        .channelCode(rs.getString("CPFM_CHANNEL"))
        .fulfillmentCode(rs.getString("CPFM_FULFILLMENT_PROCESSID"))
        .hostName(rs.getString("CPFM_HOST_CODE"))
        .code(rs.getString("CPFM_RESPONSE_CODE"))
        .offerStatus(rs.getString("CPFM_OFFER_STATUS"))
        .clientResponseText(rs.getString("CPFM_RESPONSE_TEXT"))
        .templateText(rs.getString("CPFM_REQUEST_TEMPLATE"))
        .templateName(rs.getString("CPFM_RESPONSE_TEMPLATE"))
        .formFieldName(rs.getString("CPFM_DATA_FIELD_NAME"))
        .screenName(rs.getString("CPFM_SCREEN_NAME"))
        .channelId(rs.getString("CPFM_FIELD_ID_CHANNEL"))
        .formFieldId(rs.getString("CPFM_HIDDEN_FIELD_ID"))
        .sourceCode(rs.getString("CPFM_DATA_SOURCE"))
        .sourceName(rs.getString("CPFM_DATA_SOURCE_FIELD"))
        .build();
  }

  /** Convierte una fila de {@code COP_PRMTC_SERVICE_MAPPING} al contrato. */
  static ServiceMapping toServiceMapping(ResultSet rs, int rowNum) throws SQLException {
    return ServiceMapping.builder()
        .transactionMappingIdentifier(rs.getString("CPSM_MAPPING_ID"))
        .channelId(rs.getString("CPSM_CHANNEL_ID"))
        .productServiceName(rs.getString("CPSM_SERVICE_NAME"))
        .fulfillmentCode(rs.getString("CPSM_FULFILLMENT_PROCESSID"))
        .status(rs.getString("CPSM_STATUS"))
        .createdChannel(rs.getString("CPSM_CREATED_BY"))
        .updatedByChannel(rs.getString("CPSM_UPDATED_BY"))
        .authorizationCode(rs.getString("CPSM_AUTH_BY"))
        .remarks(rs.getString("CPSM_REMARKS"))
        .operationStartTime(rs.getString("CPSM_OPERATIONSTARTTIMESTAMP"))
        .operationEndTime(rs.getString("CPSM_OPERATIONENDTIMESTAMP"))
        .firstNameFlag(rs.getString("CPSM_PREVALIDATIONFLAG"))
        .periodStartDate(rs.getString("CPSM_COOLINGPERIODTIME"))
        .build();
  }
}
