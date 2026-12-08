package com.banamex.app.kafka;

import com.banamex.cops.app.model.CopOfferFulfillment;
import com.banamex.cops.app.service.CopOfferFulfillmentService;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Consulta en la base los datos de cumplimiento de una oferta (producto, motivo, citas, campos de
 * usuario y vigencias) a través de la librería {@code chnn-cop-lib-operation-db}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferDataClient {

  /** Servicio de la librería, que se obtiene hasta que se usa. */
  private final ObjectProvider<CopOfferFulfillmentService> service;

  /**
   * Trae los datos de cumplimiento de una oferta.
   *
   * @param waveKey llave de la ola con su canal
   * @param offerKey llave de la oferta
   * @return los datos, o vacío si la oferta no existe
   */
  public Optional<CopOfferFulfillment> find(String waveKey, String offerKey) {
    CopOfferFulfillmentService s = service.orderedStream().findFirst().orElse(null);
    if (s == null) {
      throw new IllegalStateException(
          "CopOfferFulfillmentService no está disponible: revisa que exista LibraryDbConfig"
              + " (registra la consulta de la librería) y que haya un spring.datasource"
              + " configurado");
    }
    List<CopOfferFulfillment> rows = s.findByWaveKeyAndOfferKey(waveKey, offerKey);
    if (rows != null && rows.size() > 1) {
      log.warn(
          "KAFKA-MULTI-ROWS la consulta devolvió {} filas; se usa la primera. waveKey={}"
              + " offerKey={}",
          rows.size(),
          waveKey,
          offerKey);
    }
    return rows == null ? Optional.empty() : rows.stream().findFirst();
  }
}
