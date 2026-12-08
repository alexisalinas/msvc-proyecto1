package com.banamex.app.mapper;

import com.banamex.app.dto.UpdateOfferRequest;
import com.banamex.app.utils.TextUtils;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Convierte la oferta recibida en los campos del evento {@code UpdateOffer} que se manda al EMS.
 * Los campos obligatorios siempre se escriben (vacíos si no hay dato) y los opcionales solo si
 * traen valor. La fecha y las horas de la cita salen tal como llegaron (las horas, sin segundos).
 */
@Component
@RequiredArgsConstructor
public class OfferEventMapper {

  /** Formato de la hora de actualización. */
  private static final DateTimeFormatter TS =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS");

  /** Extrae los campos de usuario del {@code userText}. */
  private final UserTextParser userTextParser;

  /**
   * Convierte la oferta en los campos del evento, en el orden en que se envían.
   *
   * @param rq oferta recibida
   * @param requestTime hora en que se empezó a procesar la oferta
   * @param updatedBy valor del header {@code client_id}
   * @return campos del evento, de nombre a valor
   */
  public Map<String, String> map(
      UpdateOfferRequest rq, LocalDateTime requestTime, String updatedBy) {
    Map<String, String> o = new LinkedHashMap<>();

    req(o, "RequestingChannel", rq.getChannelCode());
    req(o, "CampaignID", rq.getCampaignId());
    req(o, "WaveID", rq.getWaveId());
    req(o, "AccountNO", rq.getAccountNumber());
    req(o, "CardNO", rq.getCardNumber());
    req(o, "AssignedBy", rq.getAssignedBy());
    opt(o, "AgentID", rq.getAssignedTo());

    if (TextUtils.hasText(rq.getAppointmentDate())) {
      o.put("ApptDate", rq.getAppointmentDate());
    }
    req(o, "ApptStartTime", withoutSeconds(rq.getAppointmentStartTime()));
    req(o, "ApptEndTime", withoutSeconds(rq.getAppointmentEndTime()));

    opt(o, "ApptConfirmation", rq.getOfferedNumber());
    req(o, "ReasonCode", rq.getReasonCode());
    req(o, "ReasonDescription", rq.getReasonDescription());
    req(o, "Comments", rq.getComments());
    req(o, "ContactNumber", rq.getContactIndicatorNumber());
    req(o, "OfferStatus", rq.getOfferStatus());
    req(o, "SysVersion", rq.getSchemaVersion());

    req(o, "CustomerNO", rq.getCustomerId());
    req(o, "OfferSource", rq.getOfferSource());
    Map<Integer, String> uf = userTextParser.parse(rq.getUserText());
    for (int i = 1; i <= 100; i++) {
      if (i <= 20 || i == 29) {
        req(o, "UserField" + i, uf.get(i));
      } else {
        opt(o, "UserField" + i, uf.get(i));
      }
    }
    req(o, "OfferAction", rq.getOfferActionCode());
    req(o, "GiftCode", rq.getGiftCode());
    req(o, "GiftConfirmationNO", rq.getGiftConfirmationNumber());
    opt(o, "FulfillmentReferencedNO", rq.getFulfillmentTrackerFlag());
    opt(o, "ProbabilityAmount", rq.getAmount());
    opt(o, "Department", rq.getDepartmentId());
    opt(o, "Branch", rq.getBranchId());
    req(o, "ContactReference", rq.getCustomerReferenceNumber());
    opt(o, "Priority", rq.getOfferPriority());
    opt(o, "Workgroup", rq.getWorkgroupId());
    req(o, "LVCode", rq.getLevelCode());
    req(o, "UpdatedBy", updatedBy);
    req(o, "UpdateTime", requestTime != null ? requestTime.format(TS) : null);
    opt(o, "ControlField", contextTypeAt(rq, 0));

    opt(o, "AreaID", rq.getAreaIdentifier());
    opt(o, "DivisionID", rq.getDivisionCode());
    opt(o, "RegionID", rq.getBranchRegionIdentifier());
    opt(o, "AgentName", rq.getAgentName());
    req(o, "ContactType", rq.getContactType());
    req(o, "ContactInfo", rq.getContactIndicatorNumber());
    opt(o, "OfferCategory", rq.getOfferCategory());
    opt(o, "BranchName", rq.getBranchName());
    req(o, "DepartmentName", rq.getDepartmentName());
    opt(o, "ChannelResponse", rq.getResponseChannel());
    opt(o, "Purpose", rq.getPurpose());
    opt(o, "LocationIndicator", contextTypeAt(rq, 1));
    opt(o, "CustomerEmail", rq.getCustomerEmailAddress());
    opt(o, "FulfillmentScript", rq.getFulfillmentCode());
    return o;
  }

  /**
   * Quita los segundos a una hora {@code HH:mm:ss}; si no tiene tres partes, la deja igual.
   *
   * @param t hora
   * @return hora sin segundos, o cadena vacía si es nula
   */
  private static String withoutSeconds(String t) {
    if (t == null || t.isEmpty()) {
      return "";
    }
    return t.split(":", -1).length == 3 ? t.substring(0, t.lastIndexOf(':')) : t;
  }

  /**
   * Valor de {@code contextType} en la posición indicada.
   *
   * @param rq oferta
   * @param idx posición
   * @return valor, o {@code null} si no existe
   */
  private String contextTypeAt(UpdateOfferRequest rq, int idx) {
    return rq.getContextType() != null
            && idx < rq.getContextType().size()
            && rq.getContextType().get(idx) != null
        ? rq.getContextType().get(idx).getContextType()
        : null;
  }

  /**
   * Campo obligatorio: siempre se escribe (vacío si no hay dato).
   *
   * @param m campos
   * @param k nombre
   * @param v valor
   */
  private static void req(Map<String, String> m, String k, String v) {
    m.put(k, v == null ? "" : v);
  }

  /**
   * Campo opcional: solo se escribe si trae valor.
   *
   * @param m campos
   * @param k nombre
   * @param v valor
   */
  private static void opt(Map<String, String> m, String k, String v) {
    if (v != null) {
      m.put(k, v);
    }
  }
}
