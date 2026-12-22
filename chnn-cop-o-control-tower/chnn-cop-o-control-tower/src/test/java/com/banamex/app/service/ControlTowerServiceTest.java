package com.banamex.app.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

import com.banamex.app.dto.ControlTowerHeaders;
import com.banamex.app.dto.request.FulfillParametricOfferRequest;
import com.banamex.app.dto.response.FulfillParametricOfferResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ControlTowerServiceTest {

  @Mock private ControlTowerResponseFactory responseFactory;

  @InjectMocks private ControlTowerService service;

  @Test
  void respondeConLaRespuestaExitosaYElContextTypeDeLaPeticion() {
    // Given
    FulfillParametricOfferRequest request =
        FulfillParametricOfferRequest.builder().contextType("ctx").build();
    FulfillParametricOfferResponse expected =
        FulfillParametricOfferResponse.builder().code("200").build();
    when(responseFactory.success(null, "ctx")).thenReturn(expected);

    // When
    FulfillParametricOfferResponse result =
        service.fulfill(request, ControlTowerHeaders.builder().uuid("u1").build());

    // Then
    assertSame(expected, result);
  }
}
