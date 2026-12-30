package com.banamex.app.config;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Propiedades del bloque {@code fulfillment-codestatus} del yml. */
@Data
@Configuration
@ConfigurationProperties(prefix = "fulfillment-codestatus")
@SuppressFBWarnings(
    value = {"EI_EXPOSE_REP", "EI_EXPOSE_REP2"},
    justification = "Spring binds the list from the yml")
public class FulfillmentCodeStatusProperties {

  /** Códigos de fulfillment que tienen configuración; cualquier otro es no válido. */
  private List<String> validCodes = new ArrayList<>();

  /** Cron del refresco diario (segundo, minuto, hora, día, mes, día de la semana). */
  private String refreshCron = "0 0 2 * * *";

  /** Zona horaria del cron del refresco. */
  private String refreshZone = "America/Mexico_City";

  /** Cuánto esperar para reintentar si un refresco falla. */
  private Duration retryInterval = Duration.ofMinutes(5);
}
