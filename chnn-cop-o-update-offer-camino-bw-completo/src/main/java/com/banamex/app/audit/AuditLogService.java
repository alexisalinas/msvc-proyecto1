package com.banamex.app.audit;

import com.banamex.app.dto.UpdateOfferHeaders;
import com.banamex.app.dto.UpdateOfferRequest;
import com.banamex.app.dto.UpdateOfferResponse;
import com.banamex.app.utils.TextUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Escribe en el log, en JSON, la petición que recibe el micro y la respuesta que devuelve. Los dos
 * se escriben siempre. Los headers sensibles y el número de tarjeta se enmascaran.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

  /** Headers cuyo valor nunca se escribe en el log. */
  private static final Set<String> SENSITIVE_HEADERS =
      Set.of(
          "authorization",
          "proxy-authorization",
          "cookie",
          "set-cookie",
          "x-api-key",
          "api-key",
          "client_secret");

  /** Serializa los mensajes del log a JSON. */
  private final ObjectMapper jsonMapper;

  /**
   * Escribe la petición recibida: headers y body.
   *
   * @param headers headers de la petición
   * @param requests ofertas del body
   */
  public void logRequest(UpdateOfferHeaders headers, List<UpdateOfferRequest> requests) {
    try {
      Map<String, Object> message = new LinkedHashMap<>();
      message.put("headers", receivedHeaders(headers));
      message.put("body", maskedBody(requests));
      log.info("[REQUEST] uuid={}\n{}", uuid(headers), pretty(message));
    } catch (Exception e) {
      log.warn("No se pudo escribir el log del request: {}", e.getMessage());
    }
  }

  /**
   * Escribe la respuesta final del micro.
   *
   * @param headers headers de la petición
   * @param responses respuestas por oferta
   */
  public void logResponse(UpdateOfferHeaders headers, List<UpdateOfferResponse> responses) {
    try {
      log.info("[RESPONSE] uuid={}\n{}", uuid(headers), pretty(responses));
    } catch (Exception e) {
      log.warn("No se pudo escribir el log de la respuesta: {}", e.getMessage());
    }
  }

  /**
   * Serializa el objeto a JSON con sangría.
   *
   * @param value objeto
   * @return JSON en texto
   */
  private String pretty(Object value) {
    try {
      return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
    } catch (Exception e) {
      throw new IllegalStateException("No se pudo serializar a JSON: " + e.getMessage(), e);
    }
  }

  /**
   * Obtiene el uuid de los headers.
   *
   * @param headers headers de la petición
   * @return el uuid, o {@code null} si no hay headers
   */
  private static String uuid(UpdateOfferHeaders headers) {
    return headers == null ? null : headers.getUuid();
  }

  /**
   * Headers recibidos con los sensibles enmascarados; si no llegó el mapa completo, usa los headers
   * conocidos.
   *
   * @param h headers de la petición
   * @return mapa de nombre a valor
   */
  private Map<String, Object> receivedHeaders(UpdateOfferHeaders h) {
    Map<String, Object> out = new LinkedHashMap<>();
    if (h == null) {
      return out;
    }
    Map<String, String> source = new LinkedHashMap<>();
    if (h.getAll() != null && !h.getAll().isEmpty()) {
      source.putAll(h.getAll());
    } else {
      put(source, "uuid", h.getUuid());
      put(source, "ChannelId", h.getChannelId());
      put(source, "countryCode", h.getCountryCode());
      put(source, "sid", h.getSid());
    }
    source.forEach(
        (name, value) ->
            out.put(
                name, SENSITIVE_HEADERS.contains(name.toLowerCase(Locale.ROOT)) ? "****" : value));
    return out;
  }

  /**
   * Agrega el header al mapa solo si tiene valor.
   *
   * @param map mapa destino
   * @param name nombre del header
   * @param value valor
   */
  private static void put(Map<String, String> map, String name, String value) {
    if (value != null) {
      map.put(name, value);
    }
  }

  /**
   * El body tal como llegó, con el número de tarjeta enmascarado.
   *
   * @param requests ofertas del body
   * @return ofertas como mapas, o {@code null} si no hay body
   */
  @SuppressWarnings("unchecked")
  private List<Object> maskedBody(List<UpdateOfferRequest> requests) {
    if (requests == null) {
      return null;
    }
    return requests.stream()
        .map(
            rq -> {
              Map<String, Object> fields = jsonMapper.convertValue(rq, Map.class);
              if (fields != null && fields.get("cardNumber") instanceof String card) {
                fields.put("cardNumber", TextUtils.mask(card));
              }
              return (Object) fields;
            })
        .toList();
  }
}
