package com.banamex.app.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Códigos y textos de la respuesta de error de una oferta y de los resultados del envío del evento
 * ({@code update-offer.response.*}). Los textos aceptan los marcadores {@code {dateTime}}, {@code
 * {step}}, {@code {detail}} y {@code {destination}}.
 */
@Data
@Component
@ConfigurationProperties(prefix = "update-offer.response")
public class UpdateOfferResponseProperties {

  /** Código cuando algo falla. */
  private String errorCode = "ERROR";

  /** Texto de error: la fecha y en qué paso falló. */
  private String errorText = "Error update offer {dateTime}. Falló en {step}: {detail}";

  /** Formato de la fecha ({@link java.time.format.DateTimeFormatter}). */
  private String dateFormat = "yyyy/MM/dd HH:mm:ss";

  /** Texto del log cuando el evento se publicó. */
  private String kafkaSuccessText = "Successfully send offer to {destination} {dateTime}";

  /** Texto del log cuando el evento no tiene ningún destino activo. */
  private String kafkaDisabledText =
      "Envío del evento desactivado: no hay destino activo {dateTime}";

  /** Texto del log cuando el destino está en dry-run y no se publica nada. */
  private String kafkaDryRunText = "{destination} en dry-run: el mensaje no se publicó {dateTime}";

  /** Texto del log cuando el evento no se pudo enviar: la fecha y en qué falló. */
  private String kafkaErrorText =
      "Error send offer to {destination} {dateTime}. Falló en {step}: {detail}";
}
