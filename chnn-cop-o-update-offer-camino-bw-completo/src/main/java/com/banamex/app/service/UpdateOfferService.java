package com.banamex.app.service;

import com.banamex.app.audit.AuditLogService;
import com.banamex.app.dto.UpdateOfferHeaders;
import com.banamex.app.dto.UpdateOfferRequest;
import com.banamex.app.dto.UpdateOfferResponse;
import com.banamex.app.kafka.KafkaSenderDashboard;
import com.banamex.app.mapper.UpdateOfferRequestXmlMapper;
import com.banamex.app.mapper.UpdateOfferResponseXmlMapper;
import com.banamex.app.sender.EmsSender;
import com.banamex.app.sender.OfferFulfillmentEmsSender;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Flujo de actualización de una oferta. Por cada oferta de la petición:
 *
 * <ol>
 *   <li>Arma el XML y las propiedades del mensaje ({@link UpdateOfferRequestXmlMapper}) y los envía
 *       al EMS esperando su respuesta ({@link EmsSender}); la respuesta se lee con {@link
 *       UpdateOfferResponseXmlMapper}.
 *   <li>Encola el evento de cumplimiento de la oferta ({@link OfferFulfillmentEmsSender}); no
 *       bloquea la respuesta.
 *   <li>Responde lo que contestó el EMS, sin cambios: código, descripción y {@code ControlField} en
 *       los campos del swagger.
 * </ol>
 *
 * <p>No valida la zona horaria ni la supresión: las fechas y horas de la cita salen tal como
 * llegaron.
 *
 * <p>Si un paso falla, la oferta responde con el código de error y el nombre del paso; las demás
 * ofertas siguen.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class UpdateOfferService {

  /** Header del que sale {@code UpdatedBy} en el mensaje al EMS. */
  private static final String CLIENT_ID_HEADER = "client_id";

  /** Envía el mensaje al EMS y espera la respuesta. */
  private final EmsSender emsSender;

  /** Convierte la oferta en el XML y en las propiedades del mensaje al EMS. */
  private final UpdateOfferRequestXmlMapper requestXmlMapper;

  /** Convierte la respuesta del EMS en respuesta REST. */
  private final UpdateOfferResponseXmlMapper responseXmlMapper;

  /** Escribe en el log la petición recibida y la respuesta final. */
  private final AuditLogService auditLogService;

  /** Arma el evento de entrada del envío de cumplimiento. */
  private final KafkaSenderDashboard kafkaSenderDashboard;

  /** Publica el evento de cumplimiento de la oferta en los destinos activos. */
  private final OfferFulfillmentEmsSender offerFulfillmentEmsSender;

  /** Arma la respuesta de error de cada oferta y los textos del resultado del evento. */
  private final UpdateOfferResponseFactory responses;

  /**
   * Escribe el log de entrada, procesa cada oferta y escribe el log de salida.
   *
   * @param requests ofertas recibidas
   * @param headers headers de la petición
   * @return una respuesta por oferta, en el mismo orden
   */
  public List<UpdateOfferResponse> updateOffer(
      List<UpdateOfferRequest> requests, UpdateOfferHeaders headers) {
    auditLogService.logRequest(headers, requests);
    List<UpdateOfferResponse> responses =
        requests.stream().map(request -> procesarOferta(request, headers)).toList();
    auditLogService.logResponse(headers, responses);
    return responses;
  }

  /**
   * Procesa una oferta. Cualquier falla se convierte en una respuesta de error de esa oferta.
   *
   * @param request oferta a procesar
   * @param headers headers de la petición
   * @return respuesta de la oferta
   */
  private UpdateOfferResponse procesarOferta(
      UpdateOfferRequest request, UpdateOfferHeaders headers) {
    LocalDateTime requestTime = LocalDateTime.now();

    try {
      return ejecutar(request, headers, requestTime);
    } catch (StepFailedException e) {
      log.error("Falló '{}' uuid={}: {}", e.getStep(), headers.getUuid(), e.getCause().toString());
      return responses.error(e.getStep(), e.getCause());
    } catch (Exception e) {
      log.error("Falló el proceso de la oferta uuid={}", headers.getUuid(), e);
      return responses.error("Proceso de la oferta", e);
    }
  }

  /**
   * Ejecuta un paso y, si falla, lo marca con su nombre para saber en cuál falló.
   *
   * @param nombre nombre del paso
   * @param accion trabajo del paso
   * @param <T> tipo del resultado
   * @return resultado del paso
   */
  private <T> T paso(String nombre, Supplier<T> accion) {
    try {
      return accion.get();
    } catch (Exception e) {
      throw new StepFailedException(nombre, e);
    }
  }

  /** Un paso del flujo falló: lleva el nombre del paso y la causa. */
  private static final class StepFailedException extends RuntimeException {
    /** Nombre del paso que falló. */
    private final String step;

    /**
     * Crea la excepción del paso.
     *
     * @param step nombre del paso
     * @param cause causa de la falla
     */
    StepFailedException(String step, Throwable cause) {
      super(cause);
      this.step = step;
    }

    /**
     * Nombre del paso que falló.
     *
     * @return nombre del paso que falló
     */
    String getStep() {
      return step;
    }
  }

  /**
   * Ejecuta el flujo de una oferta: envío al EMS, evento de cumplimiento y respuesta. Si el envío o
   * la lectura de la respuesta del EMS fallan, el evento de cumplimiento se envía igual (sin la
   * respuesta del EMS) y el error se propaga.
   *
   * @param request oferta a procesar
   * @param headers headers de la petición
   * @param requestTime hora en que se empezó a procesar la oferta
   * @return respuesta de la oferta
   */
  private UpdateOfferResponse ejecutar(
      UpdateOfferRequest request, UpdateOfferHeaders headers, LocalDateTime requestTime) {
    String xml =
        paso(
            "Armado del XML para el EMS",
            () -> requestXmlMapper.toEmsXml(request, requestTime, headers.get(CLIENT_ID_HEADER)));
    Map<String, String> propiedades =
        paso(
            "Armado de las propiedades del mensaje",
            () ->
                requestXmlMapper.toEmsProperties(
                    request, requestTime, headers.get(CLIENT_ID_HEADER)));
    UpdateOfferResponse emsResponse;
    try {
      emsResponse = consultarAlEms(xml, propiedades);
    } catch (StepFailedException e) {
      sendToKafka(request, headers, requestTime, null); // el evento no depende del EMS
      throw e;
    }

    sendToKafka(request, headers, requestTime, emsResponse);

    return emsResponse;
  }

  /**
   * Envía el mensaje al EMS y lee su respuesta en los campos del swagger. Una respuesta vacía o que
   * no se puede leer es una falla del paso de lectura.
   *
   * @param xml cuerpo del mensaje
   * @param propiedades propiedades del mensaje
   * @return respuesta del EMS convertida en respuesta REST
   */
  private UpdateOfferResponse consultarAlEms(String xml, Map<String, String> propiedades) {
    String reply = paso("Envío al EMS", () -> emsSender.send(xml, propiedades));
    return paso("Lectura de la respuesta del EMS", () -> responseXmlMapper.fromReply(reply));
  }

  /**
   * Encola el evento de cumplimiento si hay un destino activo. Nunca propaga errores: el evento no
   * afecta la respuesta.
   *
   * @param request oferta procesada
   * @param headers headers de la petición
   * @param requestTime hora en que se empezó a procesar la oferta
   * @param response respuesta del EMS, o {@code null} si no hubo
   */
  private void sendToKafka(
      UpdateOfferRequest request,
      UpdateOfferHeaders headers,
      LocalDateTime requestTime,
      UpdateOfferResponse response) {
    try {
      if (offerFulfillmentEmsSender.isEnabled()) {
        offerFulfillmentEmsSender.sendAsync(
            kafkaSenderDashboard.build(request, headers, requestTime, response));
      } else {
        log.info("[KAFKA] Resultado: {}", responses.kafkaDisabledText());
      }
    } catch (Exception e) {
      log.error("KAFKA-ERROR no se pudo encolar uuid={}: {}", headers.getUuid(), e.toString(), e);
    }
  }
}
