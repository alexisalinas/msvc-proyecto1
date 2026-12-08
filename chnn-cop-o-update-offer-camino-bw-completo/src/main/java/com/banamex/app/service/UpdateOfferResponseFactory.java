package com.banamex.app.service;

import com.banamex.app.config.UpdateOfferResponseProperties;
import com.banamex.app.dto.UpdateOfferResponse;
import com.banamex.app.utils.TextUtils;
import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Arma la respuesta de error de una oferta y los textos de resultado del envío del evento. La
 * respuesta de éxito no se arma aquí: es la que contestó el EMS. Los códigos y los textos salen de
 * {@link UpdateOfferResponseProperties}; la fecha se escribe en la zona ECRM.
 */
@Component
@RequiredArgsConstructor
public class UpdateOfferResponseFactory {

  /** Códigos, textos y formato de fecha configurados. */
  private final UpdateOfferResponseProperties props;

  /** Zona en la que se escribe la fecha de los textos. */
  @Value("${update-offer.timezone.ecrm-time-zone:US/Central}")
  private String ecrmTimeZone = "US/Central";

  /** Reloj usado para la fecha; se reemplaza en las pruebas. */
  private Clock clock = Clock.systemUTC();

  /**
   * Respuesta de error de una oferta.
   *
   * @param step nombre del paso que falló
   * @param cause causa de la falla
   * @return código de error y texto con el paso y el detalle
   */
  public UpdateOfferResponse error(String step, Throwable cause) {
    return build(props.getErrorCode(), props.getErrorText(), step, detail(cause));
  }

  /**
   * Texto de resultado cuando el evento se publicó.
   *
   * @param destination nombre del destino
   * @return texto con la fecha
   */
  public String kafkaSuccessText(String destination) {
    return format(props.getKafkaSuccessText(), "", "")
        .replace("{destination}", TextUtils.nz(destination));
  }

  /**
   * Texto de resultado cuando el evento no tiene ningún destino activo.
   *
   * @return texto con la fecha
   */
  public String kafkaDisabledText() {
    return format(props.getKafkaDisabledText(), "", "");
  }

  /**
   * Texto de resultado cuando el destino está en dry-run y no se publicó nada.
   *
   * @param destination nombre del destino
   * @return texto con la fecha
   */
  public String kafkaDryRunText(String destination) {
    return format(props.getKafkaDryRunText(), "", "")
        .replace("{destination}", TextUtils.nz(destination));
  }

  /**
   * Texto de resultado cuando el envío al destino falló.
   *
   * @param destination nombre del destino
   * @param step paso que falló
   * @param detail detalle de la falla
   * @return texto con la fecha
   */
  public String kafkaErrorText(String destination, String step, String detail) {
    return format(props.getKafkaErrorText(), step, detail)
        .replace("{destination}", TextUtils.nz(destination));
  }

  /**
   * Igual que el anterior, con el detalle tomado de la causa más profunda de la excepción.
   *
   * @param destination nombre del destino
   * @param step paso que falló
   * @param cause excepción
   * @return texto con la fecha
   */
  public String kafkaErrorText(String destination, String step, Throwable cause) {
    return kafkaErrorText(destination, step, detail(cause));
  }

  /**
   * Crea la respuesta con el código y el texto ya completado.
   *
   * @param code código
   * @param textTemplate texto con marcadores
   * @param step paso para el marcador {@code {step}}
   * @param detail detalle para el marcador {@code {detail}}
   * @return respuesta
   */
  private UpdateOfferResponse build(String code, String textTemplate, String step, String detail) {
    UpdateOfferResponse r = new UpdateOfferResponse();
    r.setCode(code);
    r.setDescription(format(textTemplate, step, detail));
    return r;
  }

  /**
   * Reemplaza los marcadores {@code {dateTime}}, {@code {step}} y {@code {detail}} del texto.
   *
   * @param template texto con marcadores
   * @param step paso
   * @param detail detalle
   * @return texto completo
   */
  private String format(String template, String step, String detail) {
    return template
        .replace("{dateTime}", dateTime())
        .replace("{step}", step == null ? "" : step)
        .replace("{detail}", detail == null ? "" : detail);
  }

  /**
   * Fecha y hora actuales en la zona ECRM, con el formato configurado.
   *
   * @return fecha y hora en texto
   */
  String dateTime() {
    return ZonedDateTime.now(clock.withZone(ZoneId.of(ecrmTimeZone)))
        .format(DateTimeFormatter.ofPattern(props.getDateFormat()));
  }

  /**
   * Mensaje de la causa más profunda; si no tiene, el nombre de su clase.
   *
   * @param cause excepción
   * @return detalle de la falla
   */
  private static String detail(Throwable cause) {
    if (cause == null) {
      return "";
    }
    Throwable root = cause;
    while (root.getCause() != null && root.getCause() != root) {
      root = root.getCause();
    }
    return root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
  }
}
