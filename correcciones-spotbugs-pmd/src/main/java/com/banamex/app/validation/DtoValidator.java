package com.banamex.app.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Aplica las reglas de validación (obligatorio, opcional, lista) que llevan los DTO internos del
 * flujo.
 */
@Component
public class DtoValidator {

  /** Proveedor del validador del contexto; es {@code null} si ya se recibió el validador. */
  private final ObjectProvider<Validator> provider;

  /** Validador de Jakarta Validation; se resuelve la primera vez que se necesita. */
  private volatile Validator validator;

  /**
   * Constructor que usa Spring: el validador se toma del contexto la primera vez que se usa o, si
   * no existe, se crea uno por defecto. El constructor no ejecuta lógica para que no pueda fallar a
   * medias.
   *
   * @param provider proveedor del validador
   */
  @Autowired
  public DtoValidator(ObjectProvider<Validator> provider) {
    this.provider = provider;
  }

  /**
   * Constructor con un validador ya creado (útil en las pruebas).
   *
   * @param validator validador
   */
  public DtoValidator(Validator validator) {
    this.provider = null;
    this.validator = validator;
  }

  /**
   * Validador en uso: el del contexto, o uno por defecto si el contexto no tiene.
   *
   * @return validador
   */
  private Validator validator() {
    Validator v = validator;
    if (v == null) {
      v = provider.getIfAvailable();
      if (v == null) {
        v = Validation.buildDefaultValidatorFactory().getValidator();
      }
      validator = v;
    }
    return v;
  }

  /**
   * Reglas incumplidas del DTO.
   *
   * @param dto objeto a validar
   * @return lista ordenada de {@code ruta: mensaje}, vacía si cumple todo
   */
  public List<String> violations(Object dto) {
    return validator().validate(dto).stream()
        .map((ConstraintViolation<Object> v) -> v.getPropertyPath() + ": " + v.getMessage())
        .sorted()
        .toList();
  }

  /**
   * Lanza una excepción con el detalle si el DTO incumple alguna regla.
   *
   * @param dto objeto a validar
   * @throws IllegalArgumentException si hay reglas incumplidas
   */
  public void validateOrThrow(Object dto) {
    List<String> v = violations(dto);
    if (!v.isEmpty()) {
      throw new IllegalArgumentException(
          "Datos inválidos en " + dto.getClass().getSimpleName() + ": " + String.join("; ", v));
    }
  }
}
