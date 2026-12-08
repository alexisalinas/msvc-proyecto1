# Cada pieza del micro: por qué existe y qué relación tiene con TIBCO y con el flujo

Micro `chnn-cop-o-update-offer` (paquete `com.banamex.app`) y librería `chnn-cop-lib-operation-db` (paquete `com.banamex.cops.app`). **Versión "camino BW":** solo lleva lo que el proceso recorre de verdad con sus variables globales fijas.
Proceso de BW que se migra: `OpUpdateOffer` (COPS / OfferManagementServices / UpdateOffer).

Cómo leerlo: cada clase dice **qué hace**, **por qué existe**, **su equivalente en TIBCO** y **dónde entra en el flujo del micro**.
Los valores del yml son los de `application.yml` actual. Lo que sigue abierto está marcado como *(supuesto)* y se detalla en `pendientes-y-suposiciones.md`.

---

## 0. El camino real de BW (por qué esta versión es más corta)

Las variables globales de TIBCO son constantes; solo `TranslateTimeZone` puede cambiar. Con los valores actuales:

| Global | Valor | Efecto en `OpUpdateOffer` |
|---|---|---|
| `TranslateTimeZone` | `false` | No entra a la zona horaria: fecha y horas de la cita salen tal como llegan |
| `CheckForSuppression` | `N` | No entra a la supresión |
| `CustomerPadding` | `false` | `CustomerNO` sale tal como llega |
| `isKafkaOn_1` | `true` | El evento siempre se manda |
| `updateoffer` (`COP/Connections/JSON`) | `Y` | Con `OfferStatus = "U"` BW arma la llave de la oferta; esta versión no lo migra: el micro responde siempre lo que devolvió el JMS |

El camino que queda: **JMS Queue Requestor (XSD) → KafkaSender → respuesta = lo que devolvió el JMS**.
La respuesta del micro es **solo lo que devolvió el JMS**, capturado en los campos del swagger (`UpdateOfferResponse`): `ResponseCode` → `code`, `ResponseText` → `description` y `ControlField` → `contextType` (la rama *Otherwise* del `Map Data`). Si el reply viene vacío o no se puede leer, la oferta responde `ERROR` en el paso "Lectura de la respuesta del EMS". El caso `OfferStatus = "U"` (la llave `off:mx:…` que arma BW con `updateoffer = Y`) **no se migró** por decisión: con `U` el micro también responde lo del JMS.

**Sin verificar en el Designer (V4):** las condiciones del `End` piden un `Indicator` de `PerformSuppressionCheck`, y con la supresión apagada no sé qué devuelve. Eso cambia lo que respondería BW, no lo que responde el micro.

No se migraron: zona horaria, supresión, relleno de `CustomerNO`, la REST (`RenderJSON`, `Invoke-REST-API`, `Parse-JSON`, `RsUpdateOffer`) ni las ramas Counter Offer, Json Format y AbInitio. La versión completa (con todo eso detrás de banderas) sigue aparte.

---

## 1. Vista general

### 1.1 Flujo del micro

```
POST /sd-campaing-management/v1/update-offer   (lista de ofertas + headers)
  │
  ├─ @HeaderValidation (librería) . ¿vienen los headers obligatorios?  (si no: 400 / 406)
  ├─ UpdateOfferController ....... arma UpdateOfferHeaders, valida el body (@Valid)
  │
  └─ UpdateOfferService.updateOffer
       ├─ AuditLogService.logRequest ............ [REQUEST] en el log
       ├─ por cada oferta (procesarOferta → ejecutar):
       │    1. UpdateOfferRequestXmlMapper ...... XML + propiedades para el EMS
       │    2. EmsSender.send ................... envía a la cola y espera la respuesta
       │    3. OfferFulfillmentEmsSender ........ evento JSON, asíncrono (Kafka / EMS alterno)
       │    4. (respuesta) ...................... la respuesta del EMS, sin cambios
       └─ AuditLogService.logResponse ........... [RESPONSE] en el log
```

### 1.2 Actividad de BW → clase del micro

| Actividad o subproceso de BW | Clase(s) del micro |
|---|---|
| Start + GetContext | `@HeaderValidation` (librería `chnn-cop-lib-errors-handling`), `UpdateOfferController`, `UpdateOfferHeaders` (el contexto llega en headers HTTP) |
| Log service request / Log service response (`/BW/Logging/LogRequest`) | `AuditLogService` |
| Esquemas XSD (obligatorio / opcional / lista) | DTOs (Bean Validation en el controller) |
| JMS Queue Requestor (rama "XSD Format") | `UpdateOfferRequestXmlMapper`, `OfferEventMapper`, `UserTextParser`, `XmlUtil`, `EmsSender` |
| Parse de la respuesta del JMS | `UpdateOfferResponseXmlMapper` |
| Map Data + End | `UpdateOfferResponseFactory` |
| `KafkaSenderDashboard` | `KafkaSenderDashboard`, `OfferInput`, `OfferKeyBuilder` |
| `FulFillKafkaSender` | `OfferFulfillmentEmsSender`, `OfferPublisher`, `JmsOfferPublisher`, `EventDestinations` |
| `/BW/Kafka/DataFetch` (CitiDataStore) | `OfferDataClient` + librería (`CopOfferFulfillment*`) |
| Variables globales | `application.yml` + clases `*Props` / `@Value` |
| JMS Connection compartida | `JmsConfig` + librería `mafim-u-messaging-connector` |

---

## 2. Entrada y log

### 2.1 `UpdateOfferController`
- **Qué hace:** recibe el POST, junta los headers en `UpdateOfferHeaders` (los 4 que usa la lógica y `all`, con todos los recibidos sin distinguir mayúsculas), valida el body (`@Valid` por oferta) y llama al service. No valida headers: eso es de la librería (§2.2). Siempre responde 200 con la lista de respuestas.
- **Por qué existe:** es la puerta REST que reemplaza el Start del proceso. Se conserva la ruta `/sd-campaing-management/v1/update-offer`.
- **TIBCO:** Start + GetContext. El GetContext ya no se consulta: sus datos vienen en los headers.
- **Método `allHeaders`:** copia todos los headers para que `[REQUEST]` los muestre completos.

### 2.2 `@HeaderValidation` (librería `chnn-cop-lib-errors-handling`)
- **Qué hace:** el controller lleva la anotación (solo una marca, sin parámetros) y el `HeaderValidationInterceptor` de la librería valida los headers antes de llegar al método. Las listas están fijas en su código: `KNOW` (los 11 headers del swagger) y `REQUIRED` (`Accept`, `uuid`, `Content-Type`, `ChannelId`, `sid`, `countryCode` y `businessCode`). Por cada header de `KNOW`: si no llega y es obligatorio, error; si llega, debe ser único y no vacío. Valores: `Accept` debe ser `application/json` (si no, 406), `uuid` debe tener formato UUID de 36 caracteres, `countryCode` 2 letras, `Content-Type` solo se revisa que exista. Después cada valor pasa por el catálogo `catalogs.properties` de la librería, que hoy solo limita dos headers: `Accept-Language` (`es-MX` o `en-US`) y `countryCode` (`MX` o `US`), y distingue mayúsculas. Los demás (`ChannelId`, `businessCode`, `host`, etc.) aceptan cualquier valor. Opcionales: `client_id`, `Authorization`, `Accept-Language` y `host` (si llegan, deben ser únicos y no vacíos). El nombre del header no distingue mayúsculas (`getHeaders` del servlet).
- **Si falla:** responde 400 (406 para `Accept`) con el `ErrorResponse` de la librería (`type`, `code`, `details`, `location`, `moreInfo`, `uuid`, `timestamp`).
- **Errores del body:** el `GlobalExceptionHandler` de la librería convierte JSON mal formado, `@Valid` y `ConstraintViolationException` en 400 con el mismo formato.
- **Propiedades:** el interceptor no lee `messages.header.*` del yml (los nombres y los mensajes, en inglés, están fijos en su código); `HeaderProperties` las carga para la librería.
- **Por qué existe:** el contrato del swagger exige esos headers y BW los necesitaba para el contexto. Reemplaza a la clase propia `HeaderValidation` y a `ErrorResponse`/`ErrorType`, que se borraron.
- **TIBCO:** validación implícita del GetContext.

### 2.3 DTOs de la API
| Clase | Para qué sirve |
|---|---|
| `UpdateOfferRequest` | Cuerpo de cada oferta (obligatorios: `channelCode`, `campaignId`, `waveId`, `customerId`). `userText` trae los UserFields como JSON |
| `UpdateOfferResponse` | Respuesta por oferta (`code`, `description` obligatorios) |
| `UpdateOfferHeaders` | `uuid`, `ChannelId`, `countryCode`, `sid` + `all` con todos los recibidos |
| `ControlFieldDto`, `KeyProcessEnum` | `contextType` y las versiones V1/V2/V3 (la rama XSD es fija, `keyProcess` no se usa) |

**TIBCO:** los esquemas del proceso. Regla de BW que se respeta en todos los DTOs: sin símbolo = obligatorio, `?` = opcional, `*` = lista (nunca nula).

### 2.4 `AuditLogService`
- **Métodos:** `logRequest(headers, requests)` y `logResponse(headers, responses)`.
- **Qué hace:** escribe `[REQUEST]` (todos los headers + body en JSON con la tarjeta enmascarada a los últimos 4 dígitos) y `[RESPONSE]` (JSON de la respuesta final).
- **Por qué existe:** decidiste que el log muestre solo lo que entra y lo que sale.
- **TIBCO:** `/BW/Logging/LogRequest` (Check Audit Enabled → Map Data → Write To Log). La global `AuditPointsEnabled` es una cadena de banderas (posición 1 = request, posición 4 = respuesta). El micro no la lee: siempre escribe los dos, porque son los únicos logs que se van a usar.

---

## 3. Orquestación: `UpdateOfferService`

Equivale a todo `OpUpdateOffer`: cada `if` de `ejecutar` es una transición del diagrama.

| Método | Qué hace | Por qué existe / TIBCO |
|---|---|---|
| `updateOffer` | Log request → procesa cada oferta → log response | Start → End |
| `procesarOferta` | Atrapa cualquier falla de una oferta y devuelve su respuesta `ERROR` | Catch de BW. Una oferta con error no tumba a las demás |
| `paso(nombre, acción)` | Ejecuta un paso y, si falla, lanza `StepFailedException` con el nombre del paso | Sin equivalente: BW mostraba la actividad en el diagrama; el micro lo escribe en la respuesta ("Falló en {step}: {detail}") |
| `ejecutar` | XML y propiedades → EMS → evento → respuesta | Las transiciones de `OpUpdateOffer` por el camino real |
| `consultarAlEms` | Envía al EMS y lee `Code`, `Description` y `ControlField` del reply (`UpdateOfferResponseXmlMapper.fromReply`); si el reply no llega o no se puede leer, falla el paso "Lectura de la respuesta del EMS" | Parse del JMS. Es la respuesta de la oferta; además viaja en el evento |
| `sendToKafka` | Si hay destino activo arma el `OfferInput` y encola el envío; nunca lanza excepción | Transición condicional `isKafkaOn_1` |

Reglas de `ejecutar`:
- **Sin zona horaria ni supresión:** la fecha y las horas de la cita, y el `CustomerNO`, van al EMS tal como llegan (con las horas sin segundos).
- **`AbInitioTest = Y`:** el camino de AbInitio no se migró; la oferta siempre sigue por el JMS.
- **Falla del EMS (envío o lectura del reply):** igual se manda el evento (con `ResponseCode/Text` nulos) y la oferta responde `ERROR` en el paso "Envío al EMS" o "Lectura de la respuesta del EMS".
- **Respuesta de la oferta:** lo que contestó el EMS, sin cambios (`Code`, `Description` y `ControlField` en los campos del swagger), con cualquier `OfferStatus`.

---

## 4. Mensaje al EMS principal (BW: JMS Queue Requestor, rama "XSD Format")

| Clase | Método | Qué hace / por qué / TIBCO |
|---|---|---|
| `UpdateOfferRequestXmlMapper` | `toEmsXml` | XML del evento: `<UpdateOffer>` con sus campos (`body-element`, `event-namespace`, `envelope`, `xml-namespace` del yml). `_nm_` y `_ns_` de BW |
| | `toEmsProperties` | Propiedades JMS (`OtherProperties`) con `_nm_`, `_ns_` y los campos |
| `OfferEventMapper` | `map` | El mapeo de la pestaña Input, tal como llega la oferta: `RequestingChannel`, `CampaignID`, `WaveID`, `AccountNO`, `CardNO`, `ApptDate`, `ApptStartTime`, `ApptEndTime`, `CustomerNO`, `UserField1..100`, `UpdatedBy`, `UpdateTime` (hora de inicio del proceso, sin offset), etc. Campo obligatorio = siempre va (vacío si no hay dato); opcional = solo si trae valor |
| | `withoutSeconds` | `if (count(tokenize(t, ':')) = 3) then substring-before-last(t, ':') else t` |
| `UserTextParser` | `parse` | Convierte el JSON de `userText` (`{"parameterName":"userField1","parameterValue":"..."}`) en `UserField1..100`. Reemplaza los ~100 campos del mapeo |
| `utils.XmlUtil` | `esc`, `tag` | Escribe el XML a mano. Equivale al `render-xml` |
| `EmsSender` | `send(xml, props)` | Ver abajo |
| `UpdateOfferResponseXmlMapper` | `fromReply` | Lee `Code` y `Description` de la respuesta (XML o JSON). El micro manda un mensaje por oferta, así que lee una respuesta por mensaje |

### `EmsSender`
- **Qué hace:** abre sesión con el `JmsTemplate updateOfferJmsTemplate`, crea una cola temporal de respuesta, envía el mensaje a `update-offer.ems.queue` (no persistente) y espera la respuesta hasta `timeout-seconds` (0 = no espera). Lee la respuesta sea TextMessage, BytesMessage, MapMessage u otro.
- **Formato del mensaje** (`update-offer.ems.message-format`): `properties` (cuerpo vacío y todo en propiedades), `xml` (solo cuerpo XML) o `both` (las dos cosas; valor actual).
- **Por qué:** es el JMS Queue Requestor. Mismo patrón: enviar y esperar el reply.
- **Variables de BW:** `RequestTimeout_Category1 = 7` → `timeout-seconds`; `JMSExpiration` → `time-to-live-ms` (queda en 0 porque con 30 ms el reloj de una PC de desarrollo hace que el EMS descarte el mensaje).
- **Cola:** una sola, fija (el resultado del `concat` de globales de BW): `citi.gcg.la.cop_163621.mx_card.offer.update`.
- **Log:** `[EMS] Envía a queue=… (N propiedades)` con la tarjeta enmascarada, y `[EMS] Responde`. `dry-run: true` solo escribe el log.
- **Errores:** `rootCause` (una línea "Clase: mensaje" para la respuesta) y `causeChain` (toda la cadena para el log, útil para "Not allowed to create destination").

---

## 5. Respuesta REST (BW: Map Data + End)

### `UpdateOfferResponseFactory`
| Método | Qué arma |
|---|---|
| `error(step, cause)` | `ERROR` — "Error update offer {dateTime}. Falló en {step}: {detail}" |
| `kafkaSuccessText(destino)`, `kafkaDryRunText(destino)`, `kafkaDisabledText()`, `kafkaErrorText(destino, paso, detalle \| causa)` | Los textos del **resultado del envío del evento**; solo van al log |

- **Por qué existe:** la respuesta de éxito no se arma aquí: es la del EMS tal cual. La fábrica solo arma la de error y los textos del evento. El caso `U` de BW (llave de la oferta) y la REST (`RsUpdateOffer`) no se migraron. Con el EMS caído, o con un reply vacío o ilegible, la oferta responde `ERROR`.
- **Fecha:** `{dateTime}` en `ECRMTimeZone` con formato `yyyy/MM/dd HH:mm:ss`.
- **Propiedades:** `UpdateOfferResponseProperties` (`update-offer.response.*`).

---

## 6. El evento (BW: `KafkaSenderDashboard` + `FulFillKafkaSender`)

### 6.1 Paso a paso

```
sendToKafka
  ├─ OfferFulfillmentEmsSender.isEnabled()   hay al menos un destino activo
  ├─ KafkaSenderDashboard.build(...)         arma el OfferInput
  └─ sendAsync(input)                        el hilo del REST sigue y responde
        └─ (hilo del ejecutor) process(input):
             1. valid         RefID, OfferKey, CampaignID, WaveID, CustomerNo, OfferStatus
             2. espera        offer.kafka.delay-ms (200)
             3. consulta BD   OfferDataClient.find(waveKey, offerKey)  [con reintentos]
             4. assemble      JSON { "event": { "header", "body" } }
             5. publica       en el destino activo (Kafka o EMS alterno), con reintentos
```

### 6.2 Clases

| Clase | Qué hace / por qué / TIBCO |
|---|---|
| `KafkaSenderDashboard.build` | Arma el `OfferInput` con el request, los headers y la respuesta del EMS. Toma el `esbUuid` del header `sid` y arma las horas `transactionTime` y `responseTime` (esta con `ECRMTimeZone`). Es la actividad del mismo nombre en BW |
| `OfferInput` | El "evento de entrada": uuid, esbUuid, channel, transactionTime, refId, offerKey, campaignId, waveId, customerNo, accountNo, cardNumber, offerStatus, actionId, responseTime, responseCode, responseText |
| `OfferKeyBuilder` | Arma las tres claves (ver 8.3) |
| `OfferDataClient.find` | Llama a la librería con `waveKey` y `offerKey`. Si trae varias filas usa la primera y avisa (`KAFKA-MULTI-ROWS`). Equivale a `/BW/Kafka/DataFetch` (antes CitiDataStore, ahora la BD de COPS) |
| `OfferFulfillmentEmsSender` | Es el `FulFillKafkaSender` completo. `sendAsync` encola en el ejecutor; si está lleno cuenta `KAFKA-REJECTED` y deja el resultado en el log. `process` hace los pasos 1 a 5. `assemble` arma el JSON. `retry` reintenta solo fallas de infraestructura. `publicar` publica en un destino y, si falla, solo ese destino queda con error |
| `OfferPublisher` | Contrato "publicar un JSON con su RefId" |
| `JmsOfferPublisher.publish` | Deja el JSON en la cola con `JMSCorrelationID = RefId` y la propiedad `RefId`, no persistente. Con `message-format: envelope` lo envuelve en `<root><RefId/><jsonString/></root>` (la forma `{RefId, jsonString}` de BW). El `JmsTemplate` se pide al publicar: la conexión solo se crea si el destino se usa |
| `EventDestinations` | Decide los destinos en cada envío, según el yml. Ver 8.4 |
| `OfferKafkaProps` | Propiedades `offer.kafka.*` |
| `AlternateEmsProps` | Propiedades `offer.alternate-ems.*` |
| `KafkaExecutorConfig` | Ejecutor `offerFulfillmentExecutor` (núcleo 2, máximo 4, cola 100). Si la cola se llena rechaza en vez de acumular |

### 6.3 Las claves

| Clave | Formato | Ejemplo | Dónde se usa |
|---|---|---|---|
| `RefID` | `CAMPAÑA_OLA_CLIENTE` y, solo si hay **cuenta y tarjeta**, `_CUENTA_TARJETA` | `DYNMCBIRTHWELC_DUNIUWPEMQ_023810810` | JSON (`RefID`), `JMSCorrelationID`, propiedad `RefId` |
| `offerKey` | `off:mx:CAMPAÑA:OLA:CLIENTE[:CUENTA]` | `off:mx:CAMP:OLA:12345:6789` | Consulta: `D_OFFERPALETTE.EXTID$` |
| `waveKey` | `wvch:OLA:CANAL` | `wvch:DUNIUWPEMQ:CAT` | Consulta: `D_WAVECHINFO.EXTID$` |

Los prefijos y el separador salen de `offer-prefix`, `wave-prefix` y `key-separator`. **Si la consulta no encuentra la oferta, casi siempre es una de estas dos claves** (prefijo, canal u ola distintos a los de la BD).

### 6.4 Destinos (`EventDestinations`)

| Interruptor | Destino | JmsTemplate | Cola |
|---|---|---|---|
| `offer.kafka.bridge-enabled: true` | Bridge de Kafka | `updateOfferJmsTemplate` (la conexión principal) | `offer.kafka.queue` |
| `offer.alternate-ems.enabled: true` | EMS alterno | `alternateEmsJmsTemplate` (conexión `banamex-cops-alterno`) | `offer.alternate-ems.queue` |

- **Por qué existe:** la conexión a Kafka va a tardar; el envío queda listo pero apagable, y mientras tanto el JSON va a otra cola de un EMS.
- **Solo se usa uno** (es la condicional del `KafkaSender`): si `bridge-enabled` es `true`, el EMS alterno no se usa aunque su `enabled` también sea `true`; si `bridge-enabled` es `false` y `alternate-ems.enabled` es `true`, va al EMS alterno.
- `offer.kafka.mode: dry-run` usa un publicador que no envía y solo escribe el JSON en el log. Para apagar el evento se apagan los destinos (`bridge-enabled: false` y `alternate-ems.enabled: false`).
- La decisión se toma en cada envío, así un cambio de configuración se respeta.
- Queue actual de los dos (es la misma): `citi.gcg.la.cop_163621.mx_dm.raw.cops-offer-fulfillment-req` (en minúsculas: el EMS distingue mayúsculas).

### 6.5 De dónde sale cada campo del JSON

**`header`**

| Campo | Origen |
|---|---|
| `name`, `version`, `producerCSI`, `countryCode`, `businessCode` | Constantes de `KafkaSenderDashboard` en BW → `offer.kafka.event-name` (`Updateofferrequest`), `event-version` (`1.0`), `producer-csi` (`163621`), `country-code` (`MX`), `business-code` (`DM`) |
| `Channel` | `channelCode` del request |
| `UUID` | Header `uuid` |
| `sid` | `esbUuid` (el header `sid` de la petición); si viene vacío, el `uuid` |
| `transactionTime` | Hora de inicio de la oferta, `yyyy-MM-dd'T'HH:mm:ss.SSS` |
| `timeStamp` | Hora del armado en `ECRMTimeZone`, con offset |

**`body`**

| Campo | Origen |
|---|---|
| `RefID`, `CampaignID`, `WaveID`, `AccountNo`, `OfferStatus` | Request |
| `CustomerNo` | `customerId` rellenado con ceros a la izquierda a 9 |
| `CardNumber` | Request; con `mask-card-number: true` solo los últimos 4 |
| `Action_ID` | `offerActionCode` del request |
| `ResponseTime` | Hora de la respuesta en `ECRMTimeZone` con offset |
| `ResponseCode`, `ResponseText` | Respuesta del EMS (nulos si no hubo) |
| `ID_ProductType` | BD: `D_CAMPAIGN.PRDTYPE` |
| `CRP_Category_ID` | BD: `D_WAVECHINFO.CRPCATEGORYID` |
| `Product_Description` | BD: `D_PRODUCT.DESCRIPTION` |
| `Reason_Code`, `Reason_Description` | BD: `D_OFFERPALETTE.REASONCODE`, `REASONDESC` |
| `FulfillmentID` | BD: `D_CAMPAIGN.FULFILLMENTPROCID` |
| `UserField1..100` | BD: `D_OFFERPALETTE.USERFIELD_1..100` |
| `AppointmentDate` | BD: `APPTSTARTDATE_TM` |
| `AppointmentMinDur` | Minutos entre `APPTSTARTDATE_TM` y `APPTENDDATE_TM` (si no es positivo, nulo) |
| `OfferExpiryDate`, `OfferStartDate` | BD: `EXPIRYDATE_TM`, `OFFERCREATIONDATE_TM` |
| `PrdCode`, `PrdFamily` | BD: `D_PRODUCT.PRDCODE`, `PRDFAMILY` |
| `Availability` | BD: `D_OFFERPALETTE.AVAILABILITY` |

Con `omit-nulls: true` los campos nulos no se escriben. Con `send-without-db-rows: true` y sin fila en la BD, todos los campos de la BD salen nulos (y se omiten) pero el evento se envía.

### 6.6 Reintentos, errores y resultado

- **Reintentos:** `max-attempts: 3`, espera `retry-backoff-ms: 500` y se duplica. Aplican a la consulta a la BD y a cada publicación. "Sin filas" no es excepción y no se reintenta.
- **Sin filas (`KAFKA-NO-ROWS`):** con `send-without-db-rows: true` avisa y envía; con `false` registra error y no envía.
- **Un destino falla:** solo ese queda con error; el otro se publica igual.
- **Resultado:** `[KAFKA]`, `[EMS-ALTERNO]` o `[KAFKA+EMS-ALTERNO]` `Resultado: …` con éxito, dry-run, desactivado o error y el paso donde falló.
- **La respuesta REST no cambia nunca** por lo que pase con el evento.

---

## 7. Configuración y pegamento

| Clase | Qué hace / por qué |
|---|---|
| `UpdateOfferApplication` | Arranque. Escanea solo `com.banamex.app` |
| `JmsConfig` | Beans de la conexión al EMS con la librería mafim: `jsonMapper`, `jmsProperties`, identidad, `emsConnectionFactoryBean`, `emsJmsTemplateBean`, `updateOfferConnectionFactory` y `updateOfferJmsTemplate` (el de `EmsSender` y el del bridge). Para el EMS alterno: `alternateEmsConnectionFactory` y `alternateEmsJmsTemplate`, con `@Lazy` y `@ConditionalOnProperty offer.alternate-ems.enabled`. En BW era la JMS Connection compartida |
| `SecurityConfig` | `permitAll` y CSRF apagado, e importa `EmsConfig` de la librería. BW no tenía este concepto |
| `LibraryDbConfig` | Une en una clase lo que antes eran cuatro: `@EntityScan` de las entidades JPA de la librería (evita "Not a managed type"), `@Import` de `CopOfferFulfillmentServiceImpl` y un `@ComponentScan` filtrado a las implementaciones `*Repository(Custom)Impl` de la librería, que Spring Data busca por nombre. En BW la conexión era BSDB |
| `UpdateOfferResponseProperties` | `update-offer.response.*` (códigos y textos) |

---

## 8. Librería `chnn-cop-lib-operation-db`

La consulta de DataFetch va en la librería (como el lookup de zona horaria) y la lógica en el micro.

| Clase | Qué hace |
|---|---|
| `CopOperationQuery` | El SQL: une `D_OFFERPALETTE`, `D_CAMPAIGN`, `D_PRODUCT` y `D_WAVECHINFO` (por `CAMPAIGNID = CMPID` y `PRDCODE`) con `W.EXTID$ = :waveKey` y `O.EXTID$ = :offerKey` |
| `CopFulfillmentSuppressionRepository` (`repository`) | `JpaRepository` con el query nativo |
| `CopOfferFulfillmentService` + `…Impl` | `findByWaveKeyAndOfferKey(waveKey, offerKey)` delega en el repositorio |
| `CopOfferFulfillment` (record) | Los 14 datos de la oferta (`crpCategoryId`, `prdType`, `reasonCode`, `reasonDesc`, `prdDescription`, `fulfillmentProcId`, `userFields`, `apptStartDate`, `apptEndDate`, `expiryDate`, `offerCreationDate`, `prdCode`, `prdFamily`, `availability`) |

---

## 9. Variables globales de BW ↔ yml

| Global de BW | Propiedad | Valor actual | Usada en |
|---|---|---|---|
| `RequestTimeout_Category1` | `update-offer.ems.timeout-seconds` | `7` | `EmsSender` |
| `JMSExpiration` | `update-offer.ems.time-to-live-ms` | `0` (BW: 30 ms) | `EmsSender`, `JmsOfferPublisher` |
| `ECRMTimeZone` | `update-offer.timezone.ecrm-time-zone` | `US/Central` | Fechas de los textos de respuesta y del evento |
| `EHKafkaUpdate_Delay` | `offer.kafka.delay-ms` | `200` | `OfferFulfillmentEmsSender` |
| `isKafkaOn_1` | (sin propiedad: siempre `true`; se apaga con los destinos) | `true` | `OfferFulfillmentEmsSender.isEnabled` |
| `updateoffer` (`COP/Connections/JSON`) | (sin propiedad: siempre `Y`) | `Y` | No se usa: el caso `U` de BW no se migró |
| `concat` de sector/Business/Región/…/`UpdateOffer` | `update-offer.ems.queue` | cola fija | `EmsSender` |

`ApplicationName`, `Application_CSI_ID` y `ComponentName` ya no se usan.

**Constantes que ya no son propiedades** (el valor fijo de BW es el camino del micro): `CheckForSuppression = N`, `CustomerPadding = false`, `isKafkaOn_1 = true`. `TranslateTimeZone = false` tampoco: si cambia, hay que agregar la zona horaria (la versión completa la tiene).

---

## 10. Lo que existe solo en el micro (sin equivalente en TIBCO)

| Pieza | Por qué |
|---|---|
| `paso()` / `StepFailedException` | Decir en qué paso falló la oferta |
| `retry` con backoff | BW dependía de su manejo de fallas |
| Ejecutor acotado | Que el evento no frene ni sature el REST |
| `EventDestinations` y `AlternateEmsProps` | Kafka tardará: dos caminos y se usa uno (Kafka si está activo; si no, el EMS alterno) |
| Modos dry-run (`update-offer.ems.dry-run`, `offer.kafka.mode`) | Ver el mensaje sin enviarlo |
| `send-without-db-rows` | Mandar el evento aunque la BD no traiga la oferta |
| `LibraryDbConfig` | Pegamento de Spring con `cops-bd` |

---

## 11. Qué pasa cuando algo falla

| Falla | Qué hace el micro | Respuesta REST |
|---|---|---|
| Falta o es inválido un header obligatorio | Rechaza la librería | 400 (406 si `Accept` no es JSON) con su `ErrorResponse` |
| Body inválido (`@Valid`) | Rechaza con el manejador global | 400 |
| Falla al armar XML o propiedades | Registra | `ERROR` — paso del armado |
| Falla el EMS (conexión, permiso de la cola) | Manda el evento con `ResponseCode/Text` nulos | `ERROR` — "Envío al EMS" |
| El EMS no contesta o no se puede leer su respuesta | El evento sale sin `ResponseCode/Text` | `ERROR` — "Lectura de la respuesta del EMS" |
| Falta un dato obligatorio del evento | `KAFKA-INVALID`, no envía | Sin cambio |
| La oferta no está en la BD | Envía igual (`send-without-db-rows: true`) o `KAFKA-NO-ROWS` | Sin cambio |
| Falla la BD o la cola del destino | Reintenta 3 veces; luego `KAFKA-ERROR` y resultado con el paso | Sin cambio |
| Ejecutor lleno | `KAFKA-REJECTED` | Sin cambio |

---

## 12. Pruebas

Reglas: Given / When / Then, Javadoc en español y cobertura mínima de JaCoCo de 90 %.

| Grupo | Clases de prueba |
|---|---|
| Entrada y log | `UpdateOfferControllerTest`, `AuditLogServiceTest`, `UpdateOfferRequestValidationTest`, `KeyProcessEnumTest` |
| Orquestación y respuesta | `UpdateOfferServiceTest`, `UpdateOfferResponseFactoryTest` |
| Mensaje al EMS | `UpdateOfferRequestXmlMapperTest`, `UpdateOfferResponseXmlMapperTest`, `OfferEventMapperTest`, `UserTextParserTest`, `EmsSenderTest` |
| Evento | `OfferFulfillmentEmsSenderTest`, `KafkaSenderDashboardTest`, `OfferKeyBuilderTest`, `OfferDataClientTest`, `OfferKafkaPropsTest`, `EventDestinationsTest`, `JmsOfferPublisherTest` |
| Configuración | `UpdateOfferApplicationTest`, `LibraryDbConfigTest` |
| Apoyo | `TestData`, `XmlTestUtil` |

Las pruebas del endpoint se hacen con SoapUI (no hay peticiones de prueba en el repositorio).

---

## 13. Lo que sigue abierto

- **Varias ofertas en un solo mensaje al EMS:** BW las manda juntas; el micro manda un mensaje por oferta y lee una respuesta por mensaje.
- **Ramas no migradas:** Counter Offer, Json Format y AbInitio (solo va la rama XSD); tampoco zona horaria ni supresión, porque BW no pasa por ahí con sus globales fijas.
- **Origen de `Org`, `OrgUnit`, `TerminalID`, `UserID`** y de parte de los datos de ClientDetails (equipo / Apigee).
- **Cola del evento:** que exista en el EMS y que el usuario tenga permiso de envío. Es independiente del código.
