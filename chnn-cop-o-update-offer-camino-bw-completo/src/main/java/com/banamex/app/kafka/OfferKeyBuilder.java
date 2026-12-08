package com.banamex.app.kafka;

import com.banamex.app.utils.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Arma las llaves de la oferta, de la ola y la referencia del evento a partir de los valores sin
 * modificar, tal como llegan en el request.
 */
@Component
@RequiredArgsConstructor
public class OfferKeyBuilder {

  /** Prefijos y separador configurados. */
  private final OfferKafkaProps props;

  /**
   * Llave de la oferta para la consulta ({@code D_OFFERPALETTE.EXTID$}): {@code
   * off:mx:campaña:ola:cliente[:cuenta]}.
   *
   * @param campaignId campaña
   * @param waveId ola
   * @param customerNo cliente
   * @param accountNo cuenta, opcional
   * @return llave de la oferta
   */
  public String offerKey(String campaignId, String waveId, String customerNo, String accountNo) {
    return props.getOfferPrefix()
        + join(props.getKeySeparator(), campaignId, waveId, customerNo, accountNo, null);
  }

  /**
   * Referencia del evento: {@code campaña_ola_cliente}, y con {@code _cuenta_tarjeta} solo si
   * vienen ambas.
   *
   * @param campaignId campaña
   * @param waveId ola
   * @param customerNo cliente
   * @param accountNo cuenta, opcional
   * @param cardNumber tarjeta, opcional
   * @return referencia del evento
   */
  public String refId(
      String campaignId, String waveId, String customerNo, String accountNo, String cardNumber) {
    boolean hasAccountAndCard = TextUtils.hasText(accountNo) && TextUtils.hasText(cardNumber);
    return hasAccountAndCard
        ? join("_", campaignId, waveId, customerNo, accountNo, cardNumber)
        : join("_", campaignId, waveId, customerNo, null, null);
  }

  /**
   * Llave de la ola con su canal ({@code D_WAVECHINFO.EXTID$}): {@code wvch:ola:canal}.
   *
   * @param waveId ola
   * @param channel canal
   * @return llave de la ola
   */
  public String waveKey(String waveId, String channel) {
    return props.getWavePrefix() + waveId + props.getKeySeparator() + channel;
  }

  /**
   * Une campaña, ola y cliente siempre; cuenta y tarjeta solo si traen valor.
   *
   * @param sep separador
   * @param campaignId campaña
   * @param waveId ola
   * @param customerNo cliente
   * @param accountNo cuenta
   * @param cardNumber tarjeta
   * @return partes unidas
   */
  private static String join(
      String sep,
      String campaignId,
      String waveId,
      String customerNo,
      String accountNo,
      String cardNumber) {
    StringBuilder sb = new StringBuilder();
    sb.append(campaignId).append(sep).append(waveId).append(sep).append(customerNo);
    if (TextUtils.hasText(accountNo)) {
      sb.append(sep).append(accountNo);
    }
    if (TextUtils.hasText(cardNumber)) {
      sb.append(sep).append(cardNumber);
    }
    return sb.toString();
  }
}
