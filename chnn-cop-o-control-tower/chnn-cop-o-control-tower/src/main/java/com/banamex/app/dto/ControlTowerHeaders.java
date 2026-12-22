package com.banamex.app.dto;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Headers que usa la logica del micro, mas un mapa con todos los recibidos. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlTowerHeaders {

  /** UUID de la peticion. */
  private String uuid;

  /** Canal donde se origino la peticion. */
  private String channelId;

  /** Codigo de pais ISO 3166 de 2 caracteres. */
  private String countryCode;

  /** SessionId del consumidor. */
  private String sid;

  /** Codigo de negocio. */
  private String businessCode;

  /** Todos los headers recibidos, sin distinguir mayusculas. */
  private Map<String, String> all;
}
