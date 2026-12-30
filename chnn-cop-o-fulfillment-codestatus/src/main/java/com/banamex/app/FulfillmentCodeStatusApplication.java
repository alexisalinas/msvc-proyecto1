package com.banamex.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto de entrada del micro de estatus de códigos de fulfillment. */
@SpringBootApplication
public class FulfillmentCodeStatusApplication {

  /**
   * Arranca la aplicación.
   *
   * @param args argumentos de línea de comandos
   */
  public static void main(String[] args) {
    SpringApplication.run(FulfillmentCodeStatusApplication.class, args);
  }
}
