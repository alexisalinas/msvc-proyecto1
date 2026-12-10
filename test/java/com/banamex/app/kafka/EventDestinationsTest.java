package com.banamex.app.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.jms.core.JmsTemplate;

/** Unit tests of {@code EventDestinations}. */
class EventDestinationsTest {

  private OfferKafkaProps kafka;
  private AlternateEmsProps alterno;
  private BeanFactory beans;
  private EventDestinations destinos;

  @BeforeEach
  void setUp() {
    kafka = new OfferKafkaProps();
    kafka.setMode("jms");
    kafka.setQueue("cola.kafka");
    alterno = new AlternateEmsProps();
    alterno.setQueue("cola.alterna");
    beans = mock(BeanFactory.class);
    destinos = new EventDestinations(kafka, alterno, beans);
  }

  @Test
  void conLosDosApagadosNoHayDestinos() {
    // Given
    kafka.setBridgeEnabled(false);
    alterno.setEnabled(false);

    // When / Then
    assertThat(destinos.enabled()).isEmpty();
  }

  @Test
  void soloEmsAlterno() {
    // Given
    alterno.setEnabled(true);

    // When / Then
    assertThat(destinos.enabled())
        .extracting(EventDestinations.EventDestination::tag)
        .containsExactly("EMS-ALTERNO");
  }

  @Test
  void soloKafka() {
    // Given
    kafka.setBridgeEnabled(true);

    // When / Then
    assertThat(destinos.enabled())
        .extracting(EventDestinations.EventDestination::tag)
        .containsExactly("KAFKA");
  }

  @Test
  void conLosDosEncendidosSoloSeUsaKafka() {
    // Given
    kafka.setBridgeEnabled(true);
    alterno.setEnabled(true);

    // When / Then
    assertThat(destinos.enabled())
        .extracting(EventDestinations.EventDestination::name)
        .containsExactly("Kafka");
  }

  @Test
  void conLosDosEncendidosNuncaSePideLaPlantillaDelAlterno() throws Exception {
    // Given
    kafka.setBridgeEnabled(true);
    alterno.setEnabled(true);
    JmsTemplate jms = mock(JmsTemplate.class);
    when(beans.getBean("updateOfferJmsTemplate", JmsTemplate.class)).thenReturn(jms);

    // When
    for (EventDestinations.EventDestination d : destinos.enabled()) {
      d.publisher().publish("ref1", "{}");
    }

    // Then
    verify(beans).getBean("updateOfferJmsTemplate", JmsTemplate.class);
    verify(beans, never()).getBean(eq("alternateEmsJmsTemplate"), eq(JmsTemplate.class));
  }

  @Test
  void alApagarKafkaElSiguienteEnvioVaAlEmsAlterno() {
    // Given
    kafka.setBridgeEnabled(true);
    alterno.setEnabled(true);
    assertThat(destinos.enabled())
        .extracting(EventDestinations.EventDestination::tag)
        .containsExactly("KAFKA");

    // When
    kafka.setBridgeEnabled(false);

    // Then
    assertThat(destinos.enabled())
        .extracting(EventDestinations.EventDestination::tag)
        .containsExactly("EMS-ALTERNO");
  }

  @Test
  void unCambioEnElYmlSeRespetaEnElSiguienteEnvio() {
    // Given
    alterno.setEnabled(false);
    assertThat(destinos.enabled()).isEmpty();

    // When
    alterno.setEnabled(true);

    // Then
    assertThat(destinos.enabled()).hasSize(1);
  }

  @Test
  void elJmsTemplateSePideAlPublicarNoAlArmarLosDestinos() {
    // Given
    alterno.setEnabled(true);

    // When
    destinos.enabled();

    // Then
    verify(beans, never()).getBean(eq("alternateEmsJmsTemplate"), eq(JmsTemplate.class));
  }

  @Test
  void elAlternoUsaElJmsTemplateConfigurado() throws Exception {
    // Given
    alterno.setEnabled(true);
    alterno.setJmsTemplateName("otroTemplate");
    JmsTemplate jms = mock(JmsTemplate.class);
    when(beans.getBean("otroTemplate", JmsTemplate.class)).thenReturn(jms);

    // When
    destinos.enabled().get(0).publisher().publish("ref1", "{}");

    // Then
    verify(beans).getBean("otroTemplate", JmsTemplate.class);
  }

  @Test
  void siNoExisteElJmsTemplateElErrorDiceQueRevisar() {
    // Given
    alterno.setEnabled(true);
    when(beans.getBean("alternateEmsJmsTemplate", JmsTemplate.class))
        .thenThrow(new NoSuchBeanDefinitionException("alternateEmsJmsTemplate"));

    // When / Then
    assertThatThrownBy(() -> destinos.enabled().get(0).publisher().publish("ref1", "{}"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("alternateEmsJmsTemplate")
        .hasMessageContaining("jmsTemplateName");
  }

  @Test
  void enDryRunNoSeConectaAningunEms() throws Exception {
    // Given
    kafka.setMode("dry-run");
    kafka.setBridgeEnabled(true);
    alterno.setEnabled(true);

    // When
    for (EventDestinations.EventDestination d : destinos.enabled()) {
      assertThat(d.publisher().publish("ref1", "{}")).isEqualTo("dry-run");
    }

    // Then
    verify(beans, never()).getBean(org.mockito.ArgumentMatchers.anyString(), eq(JmsTemplate.class));
  }

  @Test
  void springUsaElConstructorConLaConfiguracion() throws Exception {
    // Given
    var constructor =
        EventDestinations.class.getConstructor(
            OfferKafkaProps.class, AlternateEmsProps.class, BeanFactory.class);

    // When / Then
    assertThat(
            constructor.isAnnotationPresent(
                org.springframework.beans.factory.annotation.Autowired.class))
        .isTrue();
  }

  @Test
  void elContextoDeSpringLoCreaSinError() {
    // Given
    var runner =
        new org.springframework.boot.test.context.runner.ApplicationContextRunner()
            .withBean(OfferKafkaProps.class)
            .withBean(AlternateEmsProps.class)
            .withBean(EventDestinations.class);

    // When / Then
    runner.run(
        ctx -> {
          assertThat(ctx).hasNotFailed();
          assertThat(ctx.getBean(EventDestinations.class).enabled()).isEmpty();
        });
  }

  @Test
  void enDryRunSoloConElEmsAlternoTampocoSeConectaAlEms() throws Exception {
    // Given
    kafka.setMode("dry-run");
    kafka.setBridgeEnabled(false);
    alterno.setEnabled(true);

    // When
    var activos = destinos.enabled();

    // Then
    assertThat(activos).hasSize(1);
    assertThat(activos.get(0).publisher().publish("ref1", "{}")).isEqualTo("dry-run");
    verify(beans, never()).getBean(org.mockito.ArgumentMatchers.anyString(), eq(JmsTemplate.class));
  }
}
