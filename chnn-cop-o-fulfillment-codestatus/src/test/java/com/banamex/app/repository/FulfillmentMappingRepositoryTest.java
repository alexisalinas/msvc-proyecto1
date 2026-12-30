package com.banamex.app.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.banamex.app.dto.CodeStatus;
import com.banamex.app.dto.ServiceMapping;
import java.sql.ResultSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class FulfillmentMappingRepositoryTest {

  private JdbcTemplate jdbcTemplate;
  private FulfillmentMappingRepository repository;

  @BeforeEach
  void setUp() {
    jdbcTemplate = mock(JdbcTemplate.class);
    repository = new FulfillmentMappingRepository(jdbcTemplate);
  }

  @Test
  void consultaTodosLosEstatusConLaConsultaDeLaTablaDeMapeo() {
    // Given
    List<CodeStatus> rows = List.of(CodeStatus.builder().fulfillmentCode("PTERM").build());
    when(jdbcTemplate.query(
            eq(FulfillmentMappingQuery.FIND_ALL_CODE_STATUS),
            ArgumentMatchers.<RowMapper<CodeStatus>>any()))
        .thenReturn(rows);

    // When
    List<CodeStatus> result = repository.findAllCodeStatus();

    // Then
    assertThat(result).isEqualTo(rows);
  }

  @Test
  void consultaTodosLosServiciosConLaConsultaDeLaTablaDeServicios() {
    // Given
    List<ServiceMapping> rows = List.of(ServiceMapping.builder().fulfillmentCode("PTERM").build());
    when(jdbcTemplate.query(
            eq(FulfillmentMappingQuery.FIND_ALL_SERVICE_MAPPING),
            ArgumentMatchers.<RowMapper<ServiceMapping>>any()))
        .thenReturn(rows);

    // When
    List<ServiceMapping> result = repository.findAllServiceMapping();

    // Then
    assertThat(result).isEqualTo(rows);
  }

  @Test
  void cadaColumnaDeEstatusVaASuCampoDelContrato() throws Exception {
    // Given
    ResultSet rs = columnNameResultSet();

    // When
    CodeStatus result = FulfillmentMappingRepository.toCodeStatus(rs, 0);

    // Then
    assertThat(result)
        .isEqualTo(
            new CodeStatus(
                "CPFM_RECORD_TYPE",
                "CPFM_CHANNEL",
                "CPFM_FULFILLMENT_PROCESSID",
                "CPFM_HOST_CODE",
                "CPFM_RESPONSE_CODE",
                "CPFM_OFFER_STATUS",
                "CPFM_RESPONSE_TEXT",
                "CPFM_REQUEST_TEMPLATE",
                "CPFM_RESPONSE_TEMPLATE",
                "CPFM_DATA_FIELD_NAME",
                "CPFM_SCREEN_NAME",
                "CPFM_FIELD_ID_CHANNEL",
                "CPFM_HIDDEN_FIELD_ID",
                "CPFM_DATA_SOURCE",
                "CPFM_DATA_SOURCE_FIELD"));
  }

  @Test
  void cadaColumnaDeServicioVaASuCampoDelContrato() throws Exception {
    // Given
    ResultSet rs = columnNameResultSet();

    // When
    ServiceMapping result = FulfillmentMappingRepository.toServiceMapping(rs, 0);

    // Then
    assertThat(result)
        .isEqualTo(
            new ServiceMapping(
                "CPSM_MAPPING_ID",
                "CPSM_CHANNEL_ID",
                "CPSM_SERVICE_NAME",
                "CPSM_FULFILLMENT_PROCESSID",
                "CPSM_STATUS",
                "CPSM_CREATED_BY",
                "CPSM_UPDATED_BY",
                "CPSM_AUTH_BY",
                "CPSM_REMARKS",
                "CPSM_OPERATIONSTARTTIMESTAMP",
                "CPSM_OPERATIONENDTIMESTAMP",
                "CPSM_PREVALIDATIONFLAG",
                "CPSM_COOLINGPERIODTIME"));
  }

  @Test
  void lasConsultasSonLasOriginalesSinFiltroPorCodigo() {
    // Then
    assertThat(FulfillmentMappingQuery.FIND_ALL_CODE_STATUS)
        .contains("CPFM_MAPPING_ID IS NULL")
        .doesNotContain("?");
    assertThat(FulfillmentMappingQuery.FIND_ALL_SERVICE_MAPPING)
        .endsWith("CPSM_STATUS = 'APPROVED'")
        .doesNotContain("?");
  }

  /** ResultSet que regresa el nombre de la columna como valor, para revisar el mapeo. */
  private static ResultSet columnNameResultSet() throws Exception {
    ResultSet rs = mock(ResultSet.class);
    when(rs.getString(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    return rs;
  }
}
