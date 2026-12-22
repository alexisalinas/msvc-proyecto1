package com.banamex.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Propiedades del bloque {@code control-tower} del yml. */
@Getter
@Setter
@ConfigurationProperties(prefix = "control-tower")
public class ControlTowerProperties {

  /** Valores fijos de la respuesta exitosa. */
  private Response response = new Response();

  /** Valores de la respuesta exitosa. */
  @Getter
  @Setter
  public static class Response {

    /** Codigo de exito. */
    private String successCode = "200";

    /** Descripcion de exito. */
    private String successDescription = "successful";
  }
}
