package com.banamex.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.banamex.app.config.ControlTowerProperties;
import com.banamex.app.dto.response.FulfillParametricOfferResponse;
import com.banamex.app.dto.response.FulfillmentResponseFieldsType;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ControlTowerResponseFactoryTest {

  private ControlTowerResponseFactory factory;

  @BeforeEach
  void setUp() {
    factory = new ControlTowerResponseFactory(new ControlTowerProperties());
  }

  @Test
  void laRespuestaExitosaUsaCodigoYDescripcionDelYml() {
    // Given
    List<FulfillmentResponseFieldsType> fields =
        List.of(FulfillmentResponseFieldsType.builder().formFieldName("f").trackValue("v").build());

    // When
    FulfillParametricOfferResponse response = factory.success(fields, "ctx");

    // Then
    assertEquals("200", response.getCode());
    assertEquals("successful", response.getDescription());
    assertEquals(fields, response.getFulfillmentResponseFields());
    assertEquals("ctx", response.getContextType());
  }

  @Test
  void sinCamposNoSeIncluyeLaLista() {
    // When
    FulfillParametricOfferResponse sinLista = factory.success(null, null);
    FulfillParametricOfferResponse listaVacia = factory.success(List.of(), null);

    // Then
    assertNull(sinLista.getFulfillmentResponseFields());
    assertNull(listaVacia.getFulfillmentResponseFields());
  }
}
