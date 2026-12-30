package com.banamex.app.client;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Refresca la configuración de fulfillment todos los días a la hora del yml ({@code
 * fulfillment-codestatus.refresh-cron} y {@code refresh-zone}).
 *
 * <p>Va con {@code @Lazy(false)} porque el micro usa {@code lazy-initialization}: sin eso Spring no
 * crearía este bean y la tarea nunca se programaría.
 */
@Component
@Lazy(false)
@RequiredArgsConstructor
@SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Spring singleton bean injected by constructor")
public class FulfillmentMappingRefreshJob {

  private final FulfillmentMappingCache cache;

  /** Vuelve a consultar la BD y reemplaza la configuración en memoria. */
  @Scheduled(
      cron = "${fulfillment-codestatus.refresh-cron}",
      zone = "${fulfillment-codestatus.refresh-zone}")
  public void refresh() {
    cache.refresh();
  }
}
