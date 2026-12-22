package com.banamex.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Punto de entrada del microservicio Control Tower. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ControlTowerApplication {

  /**
   * Arranca la aplicacion.
   *
   * @param args argumentos de linea de comandos
   */
  public static void main(String[] args) {
    SpringApplication.run(ControlTowerApplication.class, args);
  }
}
