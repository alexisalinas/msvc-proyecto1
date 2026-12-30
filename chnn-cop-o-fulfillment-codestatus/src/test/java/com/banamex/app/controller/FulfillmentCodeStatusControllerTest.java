package com.banamex.app.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banamex.app.dto.CodeStatus;
import com.banamex.app.dto.FulfillmentCodeStatusRequest;
import com.banamex.app.dto.FulfillmentCodeStatusResponse;
import com.banamex.app.dto.RequestHeaders;
import com.banamex.app.service.FulfillmentCodeStatusService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class FulfillmentCodeStatusControllerTest {

  private FulfillmentCodeStatusService service;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    service = mock(FulfillmentCodeStatusService.class);
    mockMvc =
        MockMvcBuilders.standaloneSetup(new FulfillmentCodeStatusController(service)).build();
  }

  @Test
  void juntaHeadersYBodyYDelegaAlServicio() throws Exception {
    // Given
    FulfillmentCodeStatusResponse response =
        FulfillmentCodeStatusResponse.builder()
            .codeStatus(List.of(CodeStatus.builder().fulfillmentCode("CARDACT").build()))
            .serviceMapping(List.of())
            .build();
    when(service.getStatus(any(), any())).thenReturn(response);

    // When
    mockMvc
        .perform(
            post("/v1/channels/cop/fulfillment/codes/status")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("uuid", "123e4567-e89b-12d3-a456-426614174000")
                .header("ChannelId", "CBOL")
                .header("countryCode", "MX")
                .header("sid", "S1")
                .header("businessCode", "COP")
                .content("{\"fulfillmentCode\":\"CARDACT\"}"))
        // Then
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.codeStatus[0].fulfillmentCode").value("CARDACT"))
        .andExpect(jsonPath("$.codeStatus[0].code").doesNotExist())
        .andExpect(jsonPath("$.codeStatus[0].templateName").doesNotExist())
        .andExpect(jsonPath("$.serviceMapping").doesNotExist());

    ArgumentCaptor<FulfillmentCodeStatusRequest> request =
        ArgumentCaptor.forClass(FulfillmentCodeStatusRequest.class);
    ArgumentCaptor<RequestHeaders> headers = ArgumentCaptor.forClass(RequestHeaders.class);
    verify(service).getStatus(request.capture(), headers.capture());
    assertThat(request.getValue().getFulfillmentCode()).isEqualTo("CARDACT");
    assertThat(headers.getValue().getUuid()).isEqualTo("123e4567-e89b-12d3-a456-426614174000");
    assertThat(headers.getValue().getChannelId()).isEqualTo("CBOL");
    assertThat(headers.getValue().getCountryCode()).isEqualTo("MX");
    assertThat(headers.getValue().getSid()).isEqualTo("S1");
    assertThat(headers.getValue().getAll()).containsEntry("BUSINESSCODE", "COP");
  }

  @Test
  void unBodySinCodigoSeRechaza() throws Exception {
    // When / Then
    mockMvc
        .perform(
            post("/v1/channels/cop/fulfillment/codes/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fulfillmentCode\":\"\"}"))
        .andExpect(status().isBadRequest());
  }
}
