package com.banamex.app.client;

import com.banamex.app.config.FulfillmentCodeStatusProperties;
import com.banamex.app.dto.CodeStatus;
import com.banamex.app.dto.ServiceMapping;
import com.banamex.app.repository.FulfillmentMappingRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Guarda en memoria la configuración de todos los códigos de fulfillment.
 *
 * <p>La primera carga se hace en el primer request: se consultan todas las filas y se separan
 * por código. Desde ahí cada request lee de memoria. {@link FulfillmentMappingRefreshJob} llama a
 * {@link #refresh()} todos los días a la hora del yml para volver a consultar la BD.
 *
 * <p>Si la primera carga falla, no se guarda nada y el siguiente request la reintenta. Si falla
 * un refresco, se siguen usando los datos anteriores y el primer request después de {@code
 * retry-interval} (5 min por defecto) lo reintenta.
 */
@Slf4j
@Component
@SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Spring singleton beans injected by constructor")
public class FulfillmentMappingCache {

  /** Código de host que identifica las filas de un código de fulfillment no válido. */
  static final String INVALID_HOST_CODE = "-99";

  private final FulfillmentMappingRepository repository;
  private final FulfillmentCodeStatusProperties properties;
  private final Clock clock;

  private volatile Snapshot snapshot;
  private volatile Instant retryAt;

  /**
   * Crea la caché con el reloj del sistema.
   *
   * @param repository consultas de la configuración en la BD
   * @param properties propiedades del yml
   */
  @Autowired
  public FulfillmentMappingCache(
      FulfillmentMappingRepository repository, FulfillmentCodeStatusProperties properties) {
    this(repository, properties, Clock.systemUTC());
  }

  FulfillmentMappingCache(
      FulfillmentMappingRepository repository,
      FulfillmentCodeStatusProperties properties,
      Clock clock) {
    this.repository = repository;
    this.properties = properties;
    this.clock = clock;
  }

  /**
   * Estatus y plantillas de un código.
   *
   * @param fulfillmentCode código de fulfillment
   * @return filas del código; lista vacía si no tiene
   */
  public List<CodeStatus> codeStatus(String fulfillmentCode) {
    return snapshot().codeStatusByCode().getOrDefault(fulfillmentCode, List.of());
  }

  /**
   * Estatus que se responden para un código no válido.
   *
   * @return filas con el código de host de código no válido; lista vacía si no hay
   */
  public List<CodeStatus> invalidCodeStatus() {
    return snapshot().invalidCodeStatus();
  }

  /**
   * Servicios aprobados de un código.
   *
   * @param fulfillmentCode código de fulfillment
   * @return servicios del código; lista vacía si no tiene
   */
  public List<ServiceMapping> serviceMapping(String fulfillmentCode) {
    return snapshot().serviceMappingByCode().getOrDefault(fulfillmentCode, List.of());
  }

  /**
   * Vuelve a consultar la BD y reemplaza la configuración. Si falla, conserva los datos
   * anteriores y deja programado el reintento para el primer request después de {@code
   * retry-interval}. Si todavía no había datos y falla, el siguiente request hará la carga.
   */
  public synchronized void refresh() {
    tryRefresh(snapshot);
  }

  private Snapshot snapshot() {
    Snapshot current = snapshot;
    if (current != null && !retryDue()) {
      return current;
    }
    synchronized (this) {
      current = snapshot;
      if (current == null) {
        current = load();
        snapshot = current;
        retryAt = null;
      } else if (retryDue()) {
        current = tryRefresh(current);
      }
      return current;
    }
  }

  private boolean retryDue() {
    Instant pending = retryAt;
    return pending != null && !clock.instant().isBefore(pending);
  }

  private Snapshot tryRefresh(Snapshot current) {
    try {
      Snapshot loaded = load();
      snapshot = loaded;
      retryAt = null;
      return loaded;
    } catch (RuntimeException e) {
      if (current != null) {
        retryAt = clock.instant().plus(properties.getRetryInterval());
      }
      log.error(
          "No se pudo refrescar la configuración de fulfillment; se siguen usando los datos "
              + "anteriores y se reintenta en {}",
          properties.getRetryInterval(),
          e);
      return current;
    }
  }

  private Snapshot load() {
    List<CodeStatus> statuses = repository.findAllCodeStatus();
    List<ServiceMapping> mappings = repository.findAllServiceMapping();
    Snapshot loaded =
        new Snapshot(
            groupByCode(statuses, CodeStatus::getFulfillmentCode),
            statuses.stream().filter(s -> INVALID_HOST_CODE.equals(s.getHostName())).toList(),
            groupByCode(mappings, ServiceMapping::getFulfillmentCode));
    log.info(
        "Configuración de fulfillment cargada en memoria: {} estatus, {} servicios",
        statuses.size(),
        mappings.size());
    return loaded;
  }

  private static <T> Map<String, List<T>> groupByCode(List<T> rows, Function<T, String> code) {
    return rows.stream()
        .filter(row -> Objects.nonNull(code.apply(row)))
        .collect(Collectors.groupingBy(code, Collectors.toUnmodifiableList()));
  }

  /** Configuración separada por código. */
  private record Snapshot(
      Map<String, List<CodeStatus>> codeStatusByCode,
      List<CodeStatus> invalidCodeStatus,
      Map<String, List<ServiceMapping>> serviceMappingByCode) {}
}
