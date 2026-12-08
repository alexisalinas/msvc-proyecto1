package com.banamex.app.dto;

import java.util.Map;
import java.util.TreeMap;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Headers HTTP de la petición. Lleva sueltos solo los que usa la lógica del flujo; los demás se
 * consultan en {@link #all} con {@link #get(String)}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOfferHeaders {
  /** Identificador de la transacción. */
  private String uuid;

  /** Canal que invoca la operación. */
  private String channelId;

  /** Código de país de 2 letras. */
  private String countryCode;

  /** Identificador de sesión. */
  private String sid;

  /** Todos los headers recibidos, sin distinguir mayúsculas. */
  @Builder.Default private Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

  /**
   * Valor del header con ese nombre, sin distinguir mayúsculas.
   *
   * @param name nombre del header
   * @return valor, o {@code null} si no llegó
   */
  public String get(String name) {
    return name == null || all == null ? null : all.get(name);
  }
}
