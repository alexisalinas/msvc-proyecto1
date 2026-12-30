package com.banamex.app.dto;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Headers de la petición que usa el micro, más un mapa con todos. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestHeaders {

  /** Identificador del request. */
  private String uuid;

  /** Canal que origina el request. */
  private String channelId;

  /** País en formato ISO 3166 de 2 letras. */
  private String countryCode;

  /** Sesión del consumidor. */
  private String sid;

  /** Todos los headers, sin distinguir mayúsculas. */
  private Map<String, String> all;
}
