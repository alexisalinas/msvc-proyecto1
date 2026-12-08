# Árbol de flujo de `OpUpdateOffer` y sus subprocesos: entradas, salidas y condicionales de TIBCO

Proceso de BW: `/ServiceImplementation/COPS/OfferManagementServices/UpdateOffer/OpUpdateOffer` y los subprocesos que llama.
Micro: `com.banamex.app` (Java 21, Spring Boot 4). **Versión "camino BW":** con las globales fijas de TIBCO (`TranslateTimeZone=false`, `CheckForSuppression=N`, `CustomerPadding=false`, `isKafkaOn_1=true`) BW recorre el `JMS Queue Requestor`, el `KafkaSender` y la última condicional del `Map Data`; este mapa solo cubre ese camino. La respuesta al cliente es solo lo que devolvió el JMS, en los campos del swagger.

Para leer una condición de TIBCO que no entiendas, ve a `guia-condicionales-tibco.md`. Para el detalle campo por campo de cada XPath, ve a `comparativa-tibco-metodos-y-xpath.md`. Este documento es el mapa: **qué entra, qué condición decide, qué sale y qué clase lo hace**.

## 0. Cómo leerlo

| Etiqueta | Significa |
|---|---|
| `IN` | Lo que recibe el proceso o la actividad |
| `IF` | La condicional de TIBCO (texto del XPath, resumido con `…` donde la ruta es larga) |
| `OUT` | Lo que entrega |
| `JAVA` | Clase y método del micro que lo hace |
| `POR QUÉ` | La razón de haberlo hecho así |
| **[C]** · **[R]** · **[?]** | El texto salió de un archivo tuyo · lo reconstruí · no lo he visto |
| ✅ · 🟡 · 🔴 · ➖ | Igual que BW · diferencia menor · diferencia que puede cambiar el resultado (`V1`…`V22`, ver la comparativa) · no migrado a propósito |

---

## 1. Vista general

```
POST /sd-campaing-management/v1/update-offer
│
├─ P0  Start + GetContext ............ headers + body            → UpdateOfferController
├─ P1  Log service request ........... [REQUEST]                  → AuditLogService.logRequest
│
├─ por cada oferta del body (UpdateOfferService.ejecutar) ──────────────────────────────
│   │
│   ├─ P4  JMS-Queue-Requestor (rama XSD)    arma el mensaje y lo manda al EMS
│   │       falla el envío → igual manda el evento (P6, sin respuesta) y responde ERROR
│   │
│   ├─ P5  Map-Data + End                     la respuesta = lo que devolvió el JMS
│   │
│   └─ P6  KafkaSenderDashboard → FulFillKafkaSender   asíncrono; nunca cambia la respuesta
│
└─ P7  Log service response .......... [RESPONSE]                 → AuditLogService.logResponse
```

El REST siempre contesta **200** con una lista: una respuesta por oferta, en el mismo orden. Los errores de headers o de body los responde la librería antes de entrar al service (400 o 406).

---

## 2. P0 · Entrada: `Start` + `GetContext`

```
P0
├─ IN : POST con headers HTTP y body = lista de UpdateOfferRequest
├─ validación de headers (librería chnn-cop-lib-errors-handling, antes del controller)
│    ├─ obligatorios: Accept · uuid · Content-Type · ChannelId · sid · countryCode · businessCode
│    ├─ ausente            → 400 "The mandatory header is missing"
│    ├─ vacío              → 400 "It cannot be empty…"
│    ├─ repetido           → 400 "Required a unique value"
│    ├─ Accept ≠ application/json                  → 406
│    ├─ uuid con formato UUID (36 caracteres)      → si no, 400
│    ├─ countryCode = 2 letras y estar en MX,US    → si no, 400   (catálogo catalogs.properties)
│    └─ Accept-Language, si viene, ∈ es-MX,en-US   → si no, 400
├─ validación del body (@Valid sobre cada UpdateOfferRequest)
│    ├─ obligatorios: channelCode · campaignId · waveId · customerId
│    └─ keyProcess, si viene ∈ V1, V2, V3
├─ OUT: UpdateOfferHeaders { uuid, channelId, countryCode, sid, all } + List<UpdateOfferRequest>
├─ JAVA: UpdateOfferController.updateOffer → toHeaders → allHeaders
└─ POR QUÉ: BW recibía esos datos en `Start` (body) y `GetContext` (cabecera de contexto). En REST llegan
   como headers; el controller solo los junta y delega. Las reglas de headers viven en la librería
   para que todos los micros respondan igual; el micro no las repite.
```

`uuid` y `sid` **no** los genera el micro: vienen en el header. `uuid` va al log y al evento; `sid` es el `ESBUUID` del log de auditoría y del evento.

---

## 3. P1 y P7 · Log de entrada y de salida

```
P1  /BW/Logging/LogRequest                       P7  /BW/Logging/LogResponse
├─ IF : "Check Audit Enabled"                    ├─ IF : "Check Audit Enabled"
│       substring(AuditPointsEnabled, 1, 1)="1"  │       substring(AuditPointsEnabled, 4, 1)="1"   [C]
│       (posición 1 = request)  [R]              │       (posición 4 = response)
├─ micro: se escribe SIEMPRE ➖ (decisión tuya:  ├─ micro: se escribe SIEMPRE ➖
│         son los únicos logs que se usan)       │
├─ IN : headers (sensibles enmascarados) + body  ├─ IN : lista de respuestas finales
├─ OUT: línea "[REQUEST] uuid=…" + JSON          ├─ OUT: línea "[RESPONSE] uuid=…" + JSON
├─ JAVA: AuditLogService.logRequest              ├─ JAVA: AuditLogService.logResponse
└─ POR QUÉ: BW armaba Header/ApplicationID,      └─ POR QUÉ: igual; el micro escribe lo que entra
   Timestamp y TransactionID para un log            y lo que sale, con la tarjeta a 4 dígitos.
   corporativo; el micro solo escribe lo que       Si el log falla (JSON no serializable) escribe
   entra y lo que sale.                            un WARN y no rompe la petición.
```

Enmascarado: `authorization`, `proxy-authorization`, `cookie`, `set-cookie`, `x-api-key`, `api-key` y `client_secret` salen como `****`; `cardNumber` deja los últimos 4 dígitos.

---

## 4. P2 y P3 · No se recorren con las globales fijas

| Proceso de BW | Condición | Valor fijo | Resultado |
|---|---|---|---|
| P2 `RequestTimeZoneValidation` | `TranslateTimeZone = true` | `false` | BW se salta la actividad. `ApptDate` y las horas salen como llegan (las horas sin segundos); `UpdateTime` es la hora de inicio de la oferta, sin offset |
| P3 `PerformSuppressionCheck` | `CheckForSuppression = "Y"` | `"N"` | BW no suprime. La transición hacia el JMS siempre pasa |

Por eso el micro no tiene esas clases. Si `TranslateTimeZone` cambiara, habría que volver a agregar P2 (la versión completa lo conserva, con su mapa en su propio `arbol-de-flujo-tibco.md`).

---

## 5. P4 · `JMS-Queue-Requestor` (rama XSD): armar y mandar al EMS

```
P4
├─ IN : request, hora de inicio de la oferta y header client_id
├─ armado de los campos (pestaña Input)                         JAVA: OfferEventMapper.map
│    ├─ obligatorios (siempre salen, vacíos si no hay dato)  → req(...)
│    ├─ opcionales (xsl:if: solo si traen valor)             → opt(...)
│    ├─ fecha y horas de la cita tal como llegan; las horas sin segundos (si traen hh:mm:ss, se quita :ss)
│    │  UpdateTime = hora de inicio de la oferta, sin offset
│    ├─ CustomerNO tal como llega (CustomerPadding = false)
│    ├─ UserField1..100 salen de userText (JSON); 1–20 y 29 obligatorios, el resto opcionales
│    │     JAVA: UserTextParser.parse (un JSON inválido se ignora con un WARN)
│    ├─ UpdatedBy = header client_id
│    └─ ControlField / LocationIndicator = contextType[0] / contextType[1]
│
├─ cuerpo y propiedades                          JAVA: UpdateOfferRequestXmlMapper.toEmsXml / toEmsProperties
│    └─ IF update-offer.ems.envelope = true  → envuelve en Envelope/Body
│       IF update-offer.ems.xml-namespace = true → agrega xmlns
│       las propiedades JMS llevan _nm_ (nombre), _ns_ (namespace) y todos los campos
│
├─ envío                                          JAVA: EmsSender.send(xml, propiedades)
│    ├─ IF dry-run = true            → solo escribe el mensaje y devuelve una respuesta simulada
│    ├─ IF message-format            → "properties" (cuerpo vacío), "xml" (sin propiedades) o "both"
│    ├─ IF timeout-seconds > 0       → cola temporal + JMSReplyTo y espera la respuesta
│    ├─ IF time-to-live-ms > 0       → vigencia del mensaje (BW usaba 30 ms; el EMS lo descartaba) 🟡 V16
│    └─ mensaje no persistente; la tarjeta sale enmascarada en el log
├─ OUT: reply (XML o JSON) o null si no contestó a tiempo
│
├─ lectura del reply                             JAVA: UpdateOfferResponseXmlMapper.fromReply
│    acepta varios nombres (Code / ResponseCode / ReturnCode …); sin código → "ERROR"
│    si no se puede leer: WARN y se sigue con null
└─ POR QUÉ: BW tiene tres ramas (XSD, Counter Offer, Json). Se migró solo la XSD, la que usa tu entorno.
   El mapper escribe el XML a mano (XmlUtil) porque el esquema es plano y así no depende de JAXB.
```

---

## 6. P5 · `Map-Data` + `End`: la respuesta de cada oferta

```
P5
├─ IN : respuesta del EMS ya leída (P3)
│
├─ RESPUESTA · solo lo que devolvió el JMS                                                    [C]
│     BW: Map-Data OTHERWISE → for-each $JMS-Queue-Requestor/…/UpdateOfferRes
│         (ResponseCode, ResponseText y ControlField del EMS, sin cambios)
│     JAVA: UpdateOfferService.ejecutar → return emsResponse
│           code ← ResponseCode · description ← ResponseText · contextType ← ControlField
│           (los campos que el reply no trae salen omitidos)
│
├─ NO SE MIGRA: el caso U del Map-Data (OfferStatus = "U" con updateoffer = Y: la llave off:mx:…),
│               la REST (RenderJSON → Invoke-REST-API → Parse-JSON → RsUpdateOffer),
│               la zona horaria (When 1 del Map-Data: el nodo no existe) ni la supresión (Otherwise del End)
│   🔴 V4: las condiciones del End piden un Indicator; con la supresión apagada no sé qué devuelve
│   PerformSuppressionCheck. Cambia lo que respondería BW, no lo que responde el micro.
│
├─ JAVA (errores): UpdateOfferResponseFactory.error(paso, causa) → code = error-code ("ERROR"),
│                  text con el nombre del paso y la causa más profunda
└─ POR QUÉ: el ResponseCode/Text del EMS también viaja en el evento (KafkaSenderDashboard). Con el EMS
   caído, o con un reply vacío o ilegible, no hay respuesta que devolver y la oferta responde ERROR
   (paso "Envío al EMS" o "Lectura de la respuesta del EMS").
```

---

## 7. P6 · `KafkaSenderDashboard` → `/BW/Kafka/FulFillKafkaSender`

```
P6  (corre en otro hilo; nunca cambia lo que responde el REST)
├─ IF (transición isKafkaOn_1)  [R]
│     JAVA: OfferFulfillmentEmsSender.isEnabled() = hay un destino activo (isKafkaOn_1 = true siempre)
│     NO → solo escribe "[KAFKA] Resultado: … desactivado"
│
├─ [KafkaSenderDashboard]  arma el evento de entrada                                   [C] guía Kafka
│     IN : request, headers, hora de inicio, respuesta del EMS (null si falló el envío)
│     OUT: OfferInput { uuid, esbUuid = sid, canal, transactionTime, refId, offerKey,
│                       campaña, ola, cliente, estado, responseCode/Text, responseTime … }
│     JAVA: KafkaSenderDashboard.build → OfferKeyBuilder.refId / offerKey
│
├─ JAVA: OfferFulfillmentEmsSender.sendAsync(in) → executor "offerFulfillmentExecutor"
│     cola llena (núcleo 2, máximo 4, cola 100) → rechaza, escribe KAFKA-REJECTED y no reintenta
│
└─ process(in)   (hilo del ejecutor)
    ├─ valid: RefID, OfferKey, CampaignID, WaveID, CustomerNo y OfferStatus con texto
    │     NO → KAFKA-INVALID y termina
    ├─ [Sleep] IntervalInMillisec = EHKafkaUpdate_Delay (200)                          [C]
    │     JAVA: Thread.sleep(offer.kafka.delay-ms)
    │     POR QUÉ: darle tiempo al EMS de dejar la oferta en la base antes de consultarla
    ├─ [DataFetch] /BW/Kafka/DataFetch                                                 [C]
    │     JDBC · timeout 10 s · máx. 100 filas
    │     WAVCH.EXTID$  = 'wvch:' + WaveID + sep + canal
    │     OFFPAL.EXTID$ = 'off:mx:' + CampaignID + sep + WaveID + sep + CustomerNo [+ sep + AccountNo]
    │     R = $JDBC-Query/resultSet/Record[1]  → solo la primera fila
    │     JAVA: OfferKeyBuilder.waveKey / offerKey · OfferDataClient.find (reintenta si lanza excepción)
    │     ├─ con filas ... → sigue
    │     └─ sin filas  ... IF send-without-db-rows = true → se envía con los campos de la BD vacíos
    │                       NO → KAFKA-NO-ROWS y termina
    ├─ [Render JSON]                                                                   [C]
    │     IF string-length(transactionTime) = 0 → current-dateTime()  (si no, el que trae)
    │     timeStamp = current-dateTime() siempre
    │     IF string-length(CustomerNo) < 9 → tib:pad-front(CustomerNo, '9', '0')
    │     IF AppointmentMinDur > 0 → se escribe; si no, se omite
    │     JAVA: OfferFulfillmentEmsSender.assemble · TextUtils.padLeft · appointmentMinutes
    │     IF omit-nulls = true → los campos nulos no se escriben
    ├─ [KafkaMsgSender]  JMS Queue Sender                                              [C]
    │     Body/root/RefId = RefID · Body/root/jsonString = JSON
    │     IF offer.kafka.bridge-enabled = true → cola del puente a Kafka (el EMS alterno no se usa)
    │        si no, IF offer.alternate-ems.enabled = true → cola del EMS alterno
    │     JAVA: JmsOfferPublisher.publish en ese destino
    │           espera inicial retry-backoff-ms 500 que se duplica)
    │     IF mode = "dry-run" → solo escribe el JSON, no publica
    │     IF message-format = "envelope" → <root><RefId/><jsonString/></root>; si no, el JSON
    ├─ [Catch] → [Log] → [End]   la falla NO se relanza                                [C]
    │     JAVA: process atrapa todo y escribe KAFKA-ERROR
    └─ POR QUÉ: BW lo corría como proceso aparte para no frenar la respuesta. Aquí es un ejecutor con cola
       acotada: si el envío se atrasa, rechaza en vez de acumular memoria. Los dos caminos
       y EMS alterno) se escogen en el yml sin tocar código; solo se usa uno.
```

Destinos (solo se usa uno): `offer.kafka.bridge-enabled` (cola del puente a Kafka; si está activo, el EMS alterno no se usa) y `offer.alternate-ems.enabled` (cola de otro EMS, solo si el puente está apagado). `EventDestinations.enabled()` lo decide en cada envío.

---

## 8. Qué pasa si falla un paso

`UpdateOfferService` marca cada paso con su nombre (`paso(nombre, acción)`). Una falla se convierte en la respuesta de **esa** oferta (`code = ERROR`, texto con el paso y la causa); las demás ofertas siguen.

| Paso | Si falla | La oferta | Evento (P6) |
|---|---|---|---|
| Armado del XML / de las propiedades | Excepción | `ERROR` con el paso | no se envía |
| Envío al EMS | Excepción de JMS o de conexión | `ERROR` con el paso | **se envía igual**, sin la respuesta del EMS |
| Lectura del reply | Vacío o no se puede leer | `ERROR` con el paso "Lectura de la respuesta del EMS" | se envía sin respuesta del EMS |
| Encolar el evento | Excepción | no afecta la respuesta | KAFKA-ERROR en el log |
| Evento (en su hilo) | Cualquier falla | no afecta la respuesta | KAFKA-ERROR y `Resultado: …` en el log |

---

## 9. Diferencias abiertas con TIBCO (resumen)

El detalle y la forma de verificarlas en el Designer están en `comparativa-tibco-metodos-y-xpath.md`, sección 4.

| # | Dónde | Resumen |
|---|---|---|
| 🔴 V5 | Evento | `Action_ID` queda vacío en BW y el micro lo llena |
| 🔴 V4 | `End` | Las ramas del `End` piden un `Indicator`; no sé qué devuelve la supresión cuando no corre. Cambia lo que respondería BW, no lo del micro |
| ➖ | Zona horaria, supresión y relleno de `CustomerNO` | No se migraron: BW no pasa por ahí con sus globales fijas (V1, V3, V6, V8 y V13 ya no aplican) |
