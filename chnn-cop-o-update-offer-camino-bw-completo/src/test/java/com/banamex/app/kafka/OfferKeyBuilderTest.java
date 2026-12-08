package com.banamex.app.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de {@code OfferKeyBuilder}. */
class OfferKeyBuilderTest {

  private OfferKafkaProps props;
  private OfferKeyBuilder keys;

  @BeforeEach
  void setUp() {
    props = new OfferKafkaProps();
    keys = new OfferKeyBuilder(props);
  }

  @Test
  void offerKeyLlevaCampanaOlaClienteAndCuentaPeroNoLaTarjeta() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When / Then
    assertThat(keys.offerKey("DIS_SPEI I 26 INC", "H2075HQMQM", "067799015", "0005499490574629473"))
        .isEqualTo("off:mx:DIS_SPEI I 26 INC:H2075HQMQM:067799015:0005499490574629473");
  }

  @Test
  void refIdIgualAlDelEjemploSinPrefijoAndConGuionBajo() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When / Then
    assertThat(
            keys.refId(
                "DIS_SPEI I 26 INC",
                "H2075HQMQM",
                "067799015",
                "0005499490574629473",
                "0005499490574629473"))
        .isEqualTo(
            "DIS_SPEI I 26 INC_H2075HQMQM_067799015_0005499490574629473_0005499490574629473");
  }

  @Test
  void cuentaAndTarjetaSeOmitenSiVienenVacias() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When / Then
    assertThat(keys.offerKey("C1", "W1", "123", null)).isEqualTo("off:mx:C1:W1:123");
    assertThat(keys.offerKey("C1", "W1", "123", " ")).isEqualTo("off:mx:C1:W1:123");
    assertThat(keys.offerKey("C1", "W1", "123", "ACC")).isEqualTo("off:mx:C1:W1:123:ACC");
    assertThat(keys.refId("C1", "W1", "123", null, null)).isEqualTo("C1_W1_123");
    assertThat(keys.refId("C1", "W1", "123", "ACC", null)).isEqualTo("C1_W1_123");
  }

  @Test
  void waveKeyUsaPrefijoDeOlaAndCanal() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When / Then
    assertThat(keys.waveKey("W1", "CAT")).isEqualTo("wvch:W1:CAT");
  }

  @Test
  void prefijosAndSeparadorSonConfigurablesPeroElRefIdSiempreUsaGuionBajo() {
    // Given
    props.setOfferPrefix("o:");
    props.setWavePrefix("w:");
    props.setKeySeparator("|");

    // When / Then
    assertThat(keys.offerKey("C1", "W1", "123", "ACC")).isEqualTo("o:C1|W1|123|ACC");
    assertThat(keys.waveKey("W1", "CAT")).isEqualTo("w:W1|CAT");
    assertThat(keys.refId("C1", "W1", "123", "ACC", "CARD")).isEqualTo("C1_W1_123_ACC_CARD");
  }

  @Test
  void elCustomerNoSeUsaTalCualSinRellenarCeros() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When / Then
    assertThat(keys.offerKey("C1", "W1", "7", null)).isEqualTo("off:mx:C1:W1:7");
    assertThat(keys.refId("C1", "W1", "7", null, null)).isEqualTo("C1_W1_7");
  }

  @Test
  void laTarjetaNuncaFormaParteDeLaClaveDeLaBdperoSiDelRefId() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When / Then
    assertThat(keys.offerKey("C1", "W1", "123", "ACC")).isEqualTo("off:mx:C1:W1:123:ACC");
    assertThat(keys.offerKey("C1", "W1", "123", "")).isEqualTo("off:mx:C1:W1:123");
    assertThat(keys.refId("C1", "W1", "123", "ACC", "CARD")).isEqualTo("C1_W1_123_ACC_CARD");
  }

  @Test
  void refIdSoloLlevaCuentaAndTarjetaSiLasDosTienenValorComoLaFormulaDeBw() {
    // Given
    // (sin precondiciones propias: se usan los datos de setUp)

    // When / Then
    assertThat(keys.refId("C1", "W1", "123", "ACC", "CARD")).isEqualTo("C1_W1_123_ACC_CARD");
    assertThat(keys.refId("C1", "W1", "123", "ACC", null)).isEqualTo("C1_W1_123");
    assertThat(keys.refId("C1", "W1", "123", "ACC", "")).isEqualTo("C1_W1_123");
    assertThat(keys.refId("C1", "W1", "123", null, "CARD")).isEqualTo("C1_W1_123");
    assertThat(keys.refId("C1", "W1", "123", " ", "CARD")).isEqualTo("C1_W1_123");
    assertThat(keys.refId("C1", "W1", "123", null, null)).isEqualTo("C1_W1_123");
  }
}
