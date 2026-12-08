package com.banamex.app.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.banamex.app.testutil.TestData;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Prueba las reglas de Bean Validation del contrato REST. */
class UpdateOfferRequestValidationTest {

  private static Validator validator;

  @BeforeAll
  static void init() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  private Set<String> campos(UpdateOfferRequest r) {
    return validator.validate(r).stream()
        .map(ConstraintViolation::getPropertyPath)
        .map(Object::toString)
        .collect(Collectors.toSet());
  }

  @Test
  void requestCompletoEsValido() {
    // Given
    // (sin precondiciones)

    // When / Then
    assertThat(validator.validate(TestData.request())).isEmpty();
  }

  @Test
  void soloConLosCuatroObligatoriosEsValido() {
    // Given
    // (sin precondiciones)

    // When / Then
    assertThat(validator.validate(TestData.minimalRequest())).isEmpty();
  }

  @Test
  void sinLosObligatoriosFallanLosCuatro() {
    // Given
    // (sin precondiciones)

    // When / Then
    assertThat(campos(new UpdateOfferRequest()))
        .containsExactlyInAnyOrder("channelCode", "campaignId", "waveId", "customerId");
  }

  @Test
  void campaignIdWaveIdAndCustomerIdMaximo20Caracteres() {
    // Given
    UpdateOfferRequest r = TestData.minimalRequest();
    r.setCampaignId("x".repeat(21));
    r.setWaveId("x".repeat(21));
    r.setCustomerId("x".repeat(21));

    // When / Then
    assertThat(campos(r)).containsExactlyInAnyOrder("campaignId", "waveId", "customerId");

    r.setCampaignId("x".repeat(20));
    r.setWaveId("x");
    r.setCustomerId("x".repeat(20));
    assertThat(validator.validate(r)).isEmpty();
  }

  @Test
  void campaignIdVacioNoCumpleElMinimo() {
    // Given
    UpdateOfferRequest r = TestData.minimalRequest();
    r.setCampaignId("");

    // When / Then
    assertThat(campos(r)).containsExactly("campaignId");
  }

  @Test
  void limitesDeTamanoDeLosOpcionales() {
    // Given
    UpdateOfferRequest r = TestData.minimalRequest();
    r.setAccountNumber("x".repeat(36));
    r.setCardNumber("x".repeat(20));
    r.setOfferPriority("x".repeat(6));
    r.setOfferStatus("123");
    r.setSchemaVersion("1.00");

    // When / Then
    assertThat(campos(r))
        .containsExactlyInAnyOrder(
            "accountNumber", "cardNumber", "offerPriority", "offerStatus", "schemaVersion");
  }

  @Test
  void limitesDeTamanoEnElMaximoSonValidos() {
    // Given
    UpdateOfferRequest r = TestData.minimalRequest();
    r.setAccountNumber("x".repeat(35));
    r.setCardNumber("x".repeat(19));
    r.setOfferPriority("x".repeat(5));
    r.setOfferStatus("12");
    r.setSchemaVersion("1.0");

    // When / Then
    assertThat(validator.validate(r)).isEmpty();
  }

  @Test
  void userTextDebeEmpezarConLlaveAndTerminarConLlave() {
    // Given
    UpdateOfferRequest r = TestData.minimalRequest();

    r.setUserText("no es json");

    // When / Then
    assertThat(campos(r)).containsExactly("userText");

    r.setUserText("[{\"a\":1}]");
    assertThat(campos(r)).containsExactly("userText");

    r.setUserText("{\"userField1\":\"a\"}");
    assertThat(validator.validate(r)).isEmpty();
  }

  @Test
  void userTextAceptaSaltosDeLinea() {
    // Given
    UpdateOfferRequest r = TestData.minimalRequest();
    r.setUserText("{\n  \"userField1\": \"a\",\n  \"userField2\": \"b\"\n}");

    // When / Then
    assertThat(validator.validate(r)).isEmpty();
  }
}
