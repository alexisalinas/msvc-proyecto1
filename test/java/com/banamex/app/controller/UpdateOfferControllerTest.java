package com.banamex.app.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banamex.app.dto.UpdateOfferHeaders;
import com.banamex.app.dto.UpdateOfferRequest;
import com.banamex.app.dto.UpdateOfferResponse;
import com.banamex.app.service.UpdateOfferService;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/** Unit tests of {@code UpdateOfferController}; header validation belongs to the errors library. */
@ExtendWith(MockitoExtension.class)
class UpdateOfferControllerTest {

  private static final String URL = "/sd-campaing-management/v1/update-offer";
  private static final String BODY =
      "[{\"channelCode\":\"CAT\",\"campaignId\":\"C1\",\"waveId\":\"W1\",\"customerId\":\"123\"}]";

  @Mock UpdateOfferService service;
  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    mvc = MockMvcBuilders.standaloneSetup(new UpdateOfferController(service)).build();
  }

  private MockHttpServletRequestBuilder conTodosLosHeaders() {
    return post(URL)
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .header("uuid", "uuid-1")
        .header("ChannelId", "CAT")
        .header("sid", "sid-1")
        .header("countryCode", "MX")
        .header("businessCode", "COP")
        .header("host", "api.test")
        .header("Accept-Language", "es-MX")
        .content(BODY);
  }

  @Test
  void conTodoCorrectoResponde200ConLaListaDeRespuestas() throws Exception {
    // Given
    UpdateOfferResponse rs = new UpdateOfferResponse();
    rs.setCode("000");
    rs.setDescription("OK");
    when(service.updateOffer(anyList(), any())).thenReturn(List.of(rs));

    // When
    mvc.perform(conTodosLosHeaders())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].code").value("000"))
        .andExpect(jsonPath("$[0].description").value("OK"));
  }

  @Test
  void pasaAlServiceLosHeadersAndElBody() throws Exception {
    // Given
    when(service.updateOffer(anyList(), any())).thenReturn(List.of());

    // When
    mvc.perform(conTodosLosHeaders()).andExpect(status().isOk());

    // Then
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<UpdateOfferRequest>> requests = ArgumentCaptor.forClass(List.class);
    ArgumentCaptor<UpdateOfferHeaders> headers = ArgumentCaptor.forClass(UpdateOfferHeaders.class);
    verify(service).updateOffer(requests.capture(), headers.capture());

    assertThat(requests.getValue()).hasSize(1);
    assertThat(requests.getValue().get(0).getCampaignId()).isEqualTo("C1");
    assertThat(headers.getValue().getUuid()).isEqualTo("uuid-1");
    assertThat(headers.getValue().getChannelId()).isEqualTo("CAT");
    assertThat(headers.getValue().getCountryCode()).isEqualTo("MX");
    assertThat(headers.getValue().getSid()).isEqualTo("sid-1");
    assertThat(headers.getValue().get("businessCode")).isEqualTo("COP");
    assertThat(headers.getValue().get("host")).isEqualTo("api.test");
    assertThat(headers.getValue().get("Accept-Language")).isEqualTo("es-MX");
  }

  @Test
  void acceptLanguageEsOpcional() throws Exception {
    // Given
    when(service.updateOffer(anyList(), any())).thenReturn(List.of());

    // When
    mvc.perform(
            post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("uuid", "u")
                .header("ChannelId", "CAT")
                .header("sid", "s")
                .header("countryCode", "MX")
                .header("businessCode", "COP")
                .header("host", "api.test")
                .content(BODY))
        .andExpect(status().isOk());

    // Then
    ArgumentCaptor<UpdateOfferHeaders> headers = ArgumentCaptor.forClass(UpdateOfferHeaders.class);
    verify(service).updateOffer(anyList(), headers.capture());
    assertThat(headers.getValue().get("Accept-Language")).isNull();
  }

  @Test
  void sinBodyResponde400() throws Exception {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    mvc.perform(
            post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("uuid", "u")
                .header("ChannelId", "CAT")
                .header("sid", "s")
                .header("countryCode", "MX")
                .header("businessCode", "COP")
                .header("host", "api.test"))
        .andExpect(status().isBadRequest());

    // Then
    verifyNoInteractions(service);
  }

  @Test
  void jsonMalFormadoResponde400() throws Exception {
    // Given
    // (no preconditions of its own: the setUp data is used)

    // When
    mvc.perform(conTodosLosHeaders().content("[{no es json")).andExpect(status().isBadRequest());

    // Then
    verifyNoInteractions(service);
  }

  @Test
  void pasaAlServiceTodosLosHeadersRecibidosTambienLosDelGetContext() throws Exception {
    // Given
    when(service.updateOffer(anyList(), any())).thenReturn(List.of());

    // When
    mvc.perform(
            conTodosLosHeaders()
                .header("Org", "1")
                .header("OrgUnit", "Citi")
                .header("TerminalID", "0001")
                .header("UserID", "92023797")
                .header("UserGroup", "PWS"))
        .andExpect(status().isOk());

    // Then
    ArgumentCaptor<UpdateOfferHeaders> headers = ArgumentCaptor.forClass(UpdateOfferHeaders.class);
    verify(service).updateOffer(anyList(), headers.capture());
    UpdateOfferHeaders h = headers.getValue();

    assertThat(h.get("Org")).isEqualTo("1");
    assertThat(h.get("OrgUnit")).isEqualTo("Citi");
    assertThat(h.get("TerminalID")).isEqualTo("0001");
    assertThat(h.get("UserID")).isEqualTo("92023797");
    assertThat(h.get("UserGroup")).isEqualTo("PWS");
    assertThat(h.get("uuid")).isEqualTo("uuid-1");
  }

  @Test
  void losNombresDeHeadersNoDistinguenMayusculasEnElMapa() throws Exception {
    // Given
    when(service.updateOffer(anyList(), any())).thenReturn(List.of());

    // When
    mvc.perform(conTodosLosHeaders().header("terminalid", "0001")).andExpect(status().isOk());

    // Then
    ArgumentCaptor<UpdateOfferHeaders> headers = ArgumentCaptor.forClass(UpdateOfferHeaders.class);
    verify(service).updateOffer(anyList(), headers.capture());
    assertThat(headers.getValue().get("TerminalID")).isEqualTo("0001");
  }

  @Test
  void unHeaderConValorVacioSeConservaComoElUserIdVacioDeIvr() throws Exception {
    // Given
    when(service.updateOffer(anyList(), any())).thenReturn(List.of());

    // When
    mvc.perform(conTodosLosHeaders().header("UserID", "")).andExpect(status().isOk());

    // Then
    ArgumentCaptor<UpdateOfferHeaders> headers = ArgumentCaptor.forClass(UpdateOfferHeaders.class);
    verify(service).updateOffer(anyList(), headers.capture());
    assertThat(headers.getValue().getAll()).containsEntry("UserID", "");
  }

  @Test
  void unHeaderQueNoLlegaDevuelveNull() throws Exception {
    // Given
    when(service.updateOffer(anyList(), any())).thenReturn(List.of());

    // When
    mvc.perform(conTodosLosHeaders()).andExpect(status().isOk());

    // Then
    ArgumentCaptor<UpdateOfferHeaders> headers = ArgumentCaptor.forClass(UpdateOfferHeaders.class);
    verify(service).updateOffer(anyList(), headers.capture());
    assertThat(headers.getValue().get("Org")).isNull();
  }

  @Test
  void losHeadersSinValoresNoSeCopianAlMapa() {
    // Given
    MultiValueMap<String, String> valores = new LinkedMultiValueMap<>();
    valores.add("uuid", "uuid-1");
    valores.put("X-Sin-Valores", new ArrayList<>());
    valores.put("X-Nulo", null);
    when(service.updateOffer(anyList(), any())).thenReturn(List.of());

    // When
    new UpdateOfferController(service).updateOffer(new HttpHeaders(valores), List.of());

    // Then
    ArgumentCaptor<UpdateOfferHeaders> headers = ArgumentCaptor.forClass(UpdateOfferHeaders.class);
    verify(service).updateOffer(anyList(), headers.capture());
    assertThat(headers.getValue().getAll())
        .containsEntry("uuid", "uuid-1")
        .doesNotContainKey("X-Sin-Valores")
        .doesNotContainKey("X-Nulo");
  }
}
