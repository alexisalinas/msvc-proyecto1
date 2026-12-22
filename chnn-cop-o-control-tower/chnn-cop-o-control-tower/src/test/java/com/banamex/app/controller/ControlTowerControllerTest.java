package com.banamex.app.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banamex.app.constant.ControlTowerConstants;
import com.banamex.app.dto.ControlTowerHeaders;
import com.banamex.app.dto.request.FulfillParametricOfferRequest;
import com.banamex.app.dto.response.FulfillParametricOfferResponse;
import com.banamex.app.service.ControlTowerService;
import java.util.List;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ControlTowerControllerTest {

  private static final String BODY =
      """
      {
        "channelCode": "CH01",
        "campaignId": "CMP01",
        "waveId": "W01",
        "customerId": "C01",
        "fulfillmentTrackerFlag": "F01",
        "interactionId": "I01"
      }
      """;

  @Mock private ControlTowerService service;

  private ControlTowerController controller;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    controller = new ControlTowerController(service);
    mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
  }

  @Test
  void elControllerJuntaHeadersYBodyYDelegaAlServicio() throws Exception {
    // Given
    when(service.fulfill(any(), any()))
        .thenReturn(
            FulfillParametricOfferResponse.builder().code("200").description("successful").build());

    // When
    mockMvc
        .perform(
            post(ControlTowerConstants.BASE_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("uuid", "123e4567-e89b-12d3-a456-426614174000")
                .header("channelid", "MOBILE")
                .header("countryCode", "MX")
                .header("sid", "S1")
                .header("businessCode", "GCB")
                .content(BODY))
        // Then
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("200"))
        .andExpect(jsonPath("$.description").value("successful"));

    ArgumentCaptor<FulfillParametricOfferRequest> requestCaptor =
        ArgumentCaptor.forClass(FulfillParametricOfferRequest.class);
    ArgumentCaptor<ControlTowerHeaders> headersCaptor =
        ArgumentCaptor.forClass(ControlTowerHeaders.class);
    verify(service).fulfill(requestCaptor.capture(), headersCaptor.capture());
    assertEquals("CMP01", requestCaptor.getValue().getCampaignId());
    ControlTowerHeaders headers = headersCaptor.getValue();
    assertEquals("123e4567-e89b-12d3-a456-426614174000", headers.getUuid());
    assertEquals("MOBILE", headers.getChannelId());
    assertEquals("MX", headers.getCountryCode());
    assertEquals("S1", headers.getSid());
    assertEquals("GCB", headers.getBusinessCode());
  }

  @Test
  @SuppressWarnings("unchecked")
  void losHeadersSinValoresNoSeCopianAlMapa() {
    // Given
    HttpHeaders httpHeaders = mock(HttpHeaders.class);
    doAnswer(
            invocation -> {
              BiConsumer<String, List<String>> consumer = invocation.getArgument(0);
              consumer.accept("sid", null);
              consumer.accept("countryCode", List.of());
              consumer.accept("uuid", List.of("u1"));
              return null;
            })
        .when(httpHeaders)
        .forEach(any());

    // When
    ControlTowerHeaders result = controller.toHeaders(httpHeaders);

    // Then
    assertEquals("u1", result.getUuid());
    assertNull(result.getSid());
    assertNull(result.getCountryCode());
    assertFalse(result.getAll().containsKey("sid"));
    assertFalse(result.getAll().containsKey("countryCode"));
  }
}
