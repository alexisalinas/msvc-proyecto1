# Estructura del proyecto `chnn-cop-o-update-offer`: qué hace cada clase y por qué está hecha así

Micro `com.banamex.app` (Java 21, Spring Boot 4) que reemplaza el proceso de TIBCO BW `OpUpdateOffer`. **Esta versión solo migra el camino que BW recorre de verdad con sus variables globales fijas** (ver `relacion-con-tibco.md`, sección 0): armar el mensaje, mandarlo al EMS con el `JMS Queue Requestor`, mandar el evento con `KafkaSender` y responder solo lo que devolvió el JMS, capturado en los campos del swagger. Usa la librería `chnn-cop-lib-operation-db` (`com.banamex.cops.app`) para consultar la BD del evento y `chnn-cop-lib-errors-handling` para validar headers.

Documentos hermanos: `arbol-de-flujo-tibco.md` (entradas, salidas y condiciones por proceso), `guia-condicionales-tibco.md` (cómo leer un XPath) y `relacion-con-tibco.md` (cada pieza frente a BW).

## Convenciones del código

- Estilo Google, 2 espacios, 100 columnas. Javadoc en español en clases y métodos, sin mencionar BW.
- Pruebas con `// Given`, `// When`, `// Then` (o `// When / Then` si la acción va dentro de la verificación).
- JaCoCo: cobertura mínima de 90 %.
- Logs: solo `[REQUEST]`, `[RESPONSE]` y los de errores y del evento. No hay banderas que enciendan o apaguen logs.

---

## 1. Árbol del proyecto (32 clases en `src/main`, 20 de prueba + 2 de apoyo)

```
com.banamex.app
├─ UpdateOfferApplication
├─ controller/   UpdateOfferController
├─ dto/          UpdateOfferRequest · UpdateOfferResponse · UpdateOfferHeaders · ControlFieldDto · KeyProcessEnum
├─ audit/        AuditLogService
├─ service/      UpdateOfferService · UpdateOfferResponseFactory
├─ mapper/       UpdateOfferRequestXmlMapper · OfferEventMapper · UserTextParser
│                UpdateOfferResponseXmlMapper
├─ sender/       EmsSender · OfferFulfillmentEmsSender
├─ utils/        TextUtils · XmlUtil          (sin pruebas; excluido de JaCoCo)
├─ kafka/        KafkaSenderDashboard · OfferInput · OfferKeyBuilder · OfferDataClient · OfferKafkaProps
│                AlternateEmsProps · EventDestinations · OfferPublisher · JmsOfferPublisher · KafkaExecutorConfig
└─ config/       JmsConfig · SecurityConfig · LibraryDbConfig
                 UpdateOfferResponseProperties
```

---

## 2. Por qué está hecho así (las decisiones de diseño)

| # | Decisión | Por qué |
|---|---|---|
| 1 | **Una clase orquesta** (`UpdateOfferService`) y cada actividad grande de BW es una clase aparte | Cada paso de `ejecutar` es una actividad del diagrama; cada clase se prueba sola. Si BW cambia una actividad, solo cambia su clase |
| 2 | **Cada oferta responde por sí sola** (`procesarOferta` atrapa las fallas) | El body es una lista. Una oferta con error no debe tumbar a las demás. La respuesta lleva el paso que falló (`paso(nombre, acción)`) |
| 3 | **Las variables globales de BW pasan al yml** y se leen con `@Value` o `@ConfigurationProperties` | En BW eran `$_globalVariables`. En Spring la configuración vive en el yml y se cambia por ambiente sin recompilar |
| 4 | **Los headers los valida la librería de errores**, no el micro | Todos los micros del banco deben contestar igual ante un header faltante. Por eso el controller solo los junta |
| 5 | **La BD se consulta con la librería** `chnn-cop-lib-operation-db`, sin entidades propias en el micro | La tabla del evento (`D_OFFERPALETTE`…) la comparten varios micros |
| 6 | **Conexiones perezosas** (`@Lazy`, `ObjectProvider`) | El micro arranca sin Oracle ni EMS; la conexión se crea al primer uso. Por eso Hikari tiene `initialization-fail-timeout: -1` |
| 7 | **El evento va en otro hilo con cola acotada** | En BW era un subproceso aparte. Aquí un envío lento no retrasa la respuesta; si la cola se llena, rechaza en vez de acumular memoria |
| 8 | **El XML se escribe a mano** (`utils.XmlUtil`) | El esquema es plano (un elemento por campo). Evita JAXB y deja el orden de los campos igual al de BW |
| 9 | **Solo hay dos logs de negocio: `[REQUEST]` y `[RESPONSE]`** | Decisión tuya: el log muestra lo que entra y lo que sale. Sin banderas, sin `Check Audit Enabled` |
| 10 | **Solo está el camino que BW recorre con sus variables globales fijas** | Las globales de TIBCO no cambian (`CheckForSuppression=N`, `isKafkaOn_1=true`, `CustomerPadding=false`) y `TranslateTimeZone` está en `false`: esas ramas no corren, así que no se migraron. El evento sí se puede apagar, pero con los destinos (`offer.kafka.bridge-enabled`, `offer.alternate-ems.enabled`), no con una bandera aparte |
| 11 | **Las utilerías cortas viven en `utils` y no se prueban; la lógica con reglas se queda en su clase y sí se prueba** | `hasText`, `isBlank`, `nz`, `padLeft`, `mask` y `XmlUtil` eran copias de 1 a 10 líneas repartidas en varias clases. Se juntaron en un solo lugar. `maskCardInJson`, `iso`, `appointmentMinutes`, `rootCause` y `causeChain` tienen reglas de negocio o ciclos y límites: se quedan donde se usan y conservan sus pruebas |

---

## 3. ¿Esta clase se usa o no? Respuesta por clase

Una clase puede no tener llamadas visibles en el código y aun así ser necesaria: Spring la crea, o la pide por interfaz o por nombre. La columna **Si la borras** dice qué se rompe.

### 3.1 Las crea Spring (no hay `new` ni llamadas directas)

| Clase | Se usa | Por qué existe | Si la borras |
|---|---|---|---|
| `UpdateOfferApplication` | Sí | `@SpringBootApplication`, arranque del micro | No arranca |
| `config.SecurityConfig` | Sí | Define `SecurityFilterChain` sin CSRF y con rutas abiertas, y hace `@Import(EmsConfig.class)` (la configuración del conector EMS) | Spring Security aplicaría su configuración por defecto y el POST no pasaría; el conector EMS quedaría sin su configuración |
| `config.JmsConfig` | Sí | Crea `jsonMapper`, `jmsProperties`, la identidad y las dos conexiones JMS (EMS principal y alterno) | `EmsSender` y `EventDestinations` no encuentran `updateOfferJmsTemplate` |
| `config.LibraryDbConfig` | Sí | Tres anotaciones en una sola clase: `@EntityScan` de `com.banamex.cops.app` (las entidades de la librería), `@Import` de `CopOfferFulfillmentServiceImpl` (la consulta del evento) y `@ComponentScan` filtrado a los `*RepositoryImpl` / `*RepositoryCustomImpl` de la librería | Error `Not a managed type`; `OfferDataClient` no halla su servicio; los repositorios con consultas nativas no se arman |
| `kafka.KafkaExecutorConfig` | Sí | Crea `offerFulfillmentExecutor`, que `OfferFulfillmentEmsSender` pide con `@Qualifier` | El sender no encuentra su ejecutor |

### 3.2 Se usan por inyección o por interfaz

| Clase | Se usa | Por qué existe | Si la borras |
|---|---|---|---|
| `kafka.OfferPublisher` | Sí | Contrato de un destino del evento: `JmsOfferPublisher` y el modo `dry-run` | No hay forma de cambiar de destino sin tocar al sender |
| `kafka.EventDestinations` | Sí | Decide en cada envío el destino del evento: el puente a Kafka si está activo; si no, el EMS alterno. Nunca los dos | El sender no sabe a dónde publicar |
| `kafka.OfferInput` | Sí | Lo que sabe el micro de la oferta antes de consultar la BD; pasa de `KafkaSenderDashboard` al sender | El sender y el dashboard tendrían que pasarse todos los datos como parámetros sueltos |

### 3.3 Propiedades del yml

| Clase | Se usa | Quién la lee |
|---|---|---|
| `config.UpdateOfferResponseProperties` | Sí | `UpdateOfferResponseFactory` (códigos y textos, formato de fecha) |
| `kafka.OfferKafkaProps` | Sí | `OfferFulfillmentEmsSender`, `EventDestinations`, `KafkaExecutorConfig`, `OfferKeyBuilder` |
| `kafka.AlternateEmsProps` | Sí | `EventDestinations` (el destino EMS alterno que ya usas en tu yml) |

### 3.4 DTOs que el flujo de `OpUpdateOffer` no llena completos

| Clase | Se usa | Detalle |
|---|---|---|
| `dto.KeyProcessEnum` | Sí | Es el tipo del campo `keyProcess` de `UpdateOfferRequest`: Jackson rechaza lo que no sea V1, V2 o V3. `fromValue` es el `@JsonCreator` |

### 3.5 Lo que **no** se migró en esta versión

| No está | Por qué |
|---|---|
| Zona horaria completa (`TimeZoneValidationService`, `TimeZoneLookupClient`, `TimeZoneMapRequest`, 9 DTOs) y las propiedades `update-offer.timezone.translate-time-zone`, `sys-mode`, `invalid-code` y los formatos | `TranslateTimeZone = false`: BW se salta la actividad. La fecha y las horas de la cita salen tal como llegan. Si algún día cambia, se agrega de nuevo (la versión completa la conserva) |
| Supresión (`suppressed.*`, 5 DTOs, `cop.suppression.*`, `application-suppression.yml`) | `CheckForSuppression = N`: la condición nunca deja pasar la rama |
| `DtoValidator` y los DTO internos | Solo validaban los DTO de zona horaria y supresión |
| Relleno de `CustomerNO` (`OfferJmsProperties`, `update-offer.jms-requestor.*`) | `CustomerPadding = false`: el número de cliente sale igual que llega. El `CustomerNo` del **evento** sí se rellena a 9 (eso es del `Render JSON`) |
| La REST (`RenderJSON`, `Invoke-REST-API`, `Parse-JSON`, `RsUpdateOffer`), el caso `U` de la respuesta (la llave de la oferta), el éxito genérico y `update-offer.response.source`, `success-*`, `status-u-*` | La respuesta es siempre la del JMS. La REST no se llama |
| `offer.kafka.enabled` | `isKafkaOn_1 = true`. El evento se apaga con los destinos; `OfferFulfillmentEmsSender.isEnabled()` ya es "hay algún destino activo" |
| `kafka.KafkaMetrics` | Cinco contadores que nadie leía en producción; cada caso ya deja su `WARN` o `ERROR` en el log |
| `XmlUtil.tagOrEmpty` y `UpdateOfferResponseXmlMapper.fromReplies` | Nadie los llamaba |
| `audit.points-enabled` y `update-offer.ab-initio-test` | Eran banderas del log y de una rama que no está migrada; los dos logs se escriben siempre |
| `config.EntityScanConfig`, `OfferFulfillmentConfig`, `LibraryRepositoryFragmentsConfig`, `LibraryBeanDeduplicator` | Se fusionaron en `LibraryDbConfig` (tres anotaciones, una clase) |
| Interfaces de una sola implementación y las clases `UpdateOfferMapper`, `UpdateOfferFlowConditions`, `InitTz` | Ahora son métodos de la clase que los usa |

---

## 4. Qué hace cada clase y por qué existe

### 4.1 Entrada y log

| Clase | Qué hace | Equivale en BW | Por qué así |
|---|---|---|---|
| `UpdateOfferController` | `POST /sd-campaing-management/v1/update-offer`. Junta headers y body y llama al service; siempre responde 200 | `Start` + `GetContext` | La validación de headers ya la hizo la librería; el controller no debe repetirla |
| `UpdateOfferHeaders` | Guarda `uuid`, `channelId`, `countryCode`, `sid` y el mapa `all` con todos los headers | Datos del `GetContext` | Solo esos cuatro se usan como campo; el resto se lee de `all` por nombre (`get("client_id")`) |
| `UpdateOfferRequest` / `UpdateOfferResponse` / `ControlFieldDto` | Contrato del swagger (45 campos del request, en el mismo orden) | `UpdateOfferRq` / `UpdateOfferRs` | `keyProcess` va primero para respetar el swagger |
| `AuditLogService` | Escribe `[REQUEST]` y `[RESPONSE]` en JSON, con headers sensibles y tarjeta enmascarados | `/BW/Logging/LogRequest` y `LogResponse` | Siempre se escriben; si el log falla, avisa con `WARN` y no rompe la petición |

### 4.2 Orquestación

| Clase | Qué hace | Equivale en BW | Por qué así |
|---|---|---|---|
| `UpdateOfferService` | Por cada oferta: XML y propiedades → EMS → leer reply → evento → respuesta | `OpUpdateOffer` | Es el único lugar donde está el orden del proceso |
| `UpdateOfferResponseFactory` | Arma la respuesta de error y los textos del evento; la de éxito no se arma aquí: es la del EMS tal cual | `Map-Data` + `End` | Los códigos y textos salen del yml (`update-offer.response.*`) |

### 4.3 Mensaje al EMS (`JMS-Queue-Requestor`)

| Clase | Qué hace | Por qué así |
|---|---|---|
| `UpdateOfferRequestXmlMapper` | Escribe el XML (con o sin `Envelope`/`xmlns`) y las propiedades JMS | Los dos formatos salen del mismo mapa de campos |
| `OfferEventMapper` | Convierte la oferta en los campos del mensaje (pestaña *Input* del JMS), tal como llegan: fecha de la cita y `CustomerNO` sin cambios, horas sin segundos; obligatorios siempre, opcionales solo con valor | Una sola lista de campos para el XML y las propiedades |
| `UserTextParser` | Convierte el JSON de `userText` en `UserField1..100` | Un JSON inválido se ignora con `WARN`; no tumba la oferta |
| `UpdateOfferResponseXmlMapper` | Lee el reply del EMS (XML o JSON) con varios nombres de campo | El EMS puede contestar con nombres distintos; sin código usa `ERROR` |
| `EmsSender` | Manda el mensaje a la cola, con cola temporal de respuesta y espera | `dry-run` permite probar sin EMS; la tarjeta sale enmascarada |

### 4.4 Evento de cumplimiento (`KafkaSenderDashboard` + `FulFillKafkaSender` + `DataFetch`)

| Clase | Qué hace | Por qué así |
|---|---|---|
| `KafkaSenderDashboard` | Arma el `OfferInput` con lo que ya se sabe de la oferta (el `esbUuid` es el header `sid`) | Es la actividad `KafkaSenderDashboard` de BW |
| `OfferKeyBuilder` | Arma `refId`, `offerKey` y `waveKey` | Las tres llaves tienen reglas distintas; juntas se prueban mejor |
| `OfferDataClient` | Consulta la oferta en la BD con la librería; con varias filas usa la primera y avisa | BW tomaba `Record[1]` |
| `OfferFulfillmentEmsSender` | Valida → espera → consulta → arma el JSON → publica en el destino activo con reintentos | Es todo `FulFillKafkaSender`; nunca propaga errores |
| `EventDestinations`, `OfferPublisher`, `JmsOfferPublisher` | Escoge el destino (Kafka o EMS alterno) y quién publica en él | Se cambia de destino por yml, sin cambiar el sender |
| `OfferKafkaProps`, `AlternateEmsProps` | `offer.kafka.*` y `offer.alternate-ems.*` | — |
| `KafkaExecutorConfig` | Ejecutor con cola acotada | Rechaza en vez de acumular tareas |

### 4.5 Utilerías (`utils`)

| Clase | Qué hace | Por qué así |
|---|---|---|
| `TextUtils` | `hasText`, `isBlank`, `nz`, `padLeft`, `mask` | Eran copias de 1 a 10 líneas en varias clases. Una sola versión se lee y se cambia en un lugar. Sin estado y sin Spring |
| `XmlUtil` | `esc` y `tag` | Escribir XML a mano (decisión 8). Antes estaba en `mapper`; lo usan `mapper` y `kafka`, así que no pertenecía a ninguno |

**No se prueban** (el paquete sale de JaCoCo): son funciones de una a diez líneas, sin ramas de negocio, y cada una se ejercita ya desde las pruebas de quien la llama (`CustomerNo` del evento a 9 dígitos, tarjeta enmascarada, `&amp;` en `Comments`…). Una prueba propia solo repetiría el cuerpo del método. Si una función de `utils` llega a tener una regla de negocio, sale de ahí y vuelve a su clase con sus pruebas.

---

## 5. Por qué existe cada método

Los getters, setters y builders que genera Lombok no se listan. Los `private` sí, porque ahí está la lógica.

### 5.1 `UpdateOfferController`

| Método | Por qué existe |
|---|---|
| `updateOffer(httpHeaders, requests)` | Punto de entrada; recibe `HttpHeaders` completo porque los nombres de header son fijos y los valida la librería |
| `toHeaders(HttpHeaders)` | Convierte los headers en el DTO que entiende el service |
| `allHeaders(HttpHeaders)` | El log y `client_id` necesitan todos los headers, sin distinguir mayúsculas |

### 5.2 `UpdateOfferService`

| Método | Por qué existe |
|---|---|
| `updateOffer(requests, headers)` | Envuelve todas las ofertas entre el `[REQUEST]` y el `[RESPONSE]` |
| `procesarOferta` | Una oferta con falla se vuelve su respuesta de error y las demás siguen |
| `paso(nombre, acción)` | Marca la falla con el nombre del paso para el texto "Falló en {step}" |
| `ejecutar` | El orden de `OpUpdateOffer`: XML → propiedades → EMS → evento → respuesta (si el EMS falla, el evento sale igual sin su respuesta). La respuesta es la del EMS |
| `consultarAlEms` | Envía al EMS y lee el reply en los campos del swagger; un reply vacío o ilegible falla el paso "Lectura de la respuesta del EMS" |
| `sendToKafka` | Encola el evento sin que un error afecte la respuesta |
| `TextUtils.hasText` | Solo se valida lo que trae valor |

### 5.3 `AuditLogService`

| Método | Por qué existe |
|---|---|
| `logRequest` / `logResponse` | Los dos logs de negocio |
| `pretty`, `uuid`, `receivedHeaders`, `put`, `maskedBody` | Dar formato JSON, enmascarar headers sensibles y tarjeta, usar el mapa completo o los headers conocidos |
| `TextUtils.mask` | Dejar solo los últimos 4 dígitos de la tarjeta |

### 5.4 Mappers y envío al EMS

| Método | Por qué existe |
|---|---|
| `UpdateOfferRequestXmlMapper.toEmsXml`, `toEmsProperties` | El mismo mapa de campos escrito como XML o como propiedades JMS |
| `OfferEventMapper.map` | La pestaña *Input* del JMS, campo por campo |
| `withoutSeconds`, `contextTypeAt`, `req`, `opt` (con `TextUtils.hasText`) | Reglas de formato de los campos obligatorios y opcionales |
| `UserTextParser.parse`, `collect`, `add` | Leer `userText` en sus dos formas y quedarse con los campos 1 a 100 |
| `XmlUtil.esc`, `tag` (en `utils`) | Escapar y escribir elementos |
| `UpdateOfferResponseXmlMapper.fromReply`, `fromXml`, `fromJson`, `fromNode`, `build`, `parse`, `xmlFirst`, `elements`, `jsonFirst`, `search` | Leer el reply del EMS sin depender del prefijo, la profundidad ni el formato |
| `EmsSender.send(xml)` / `send(xml, props)` | Enviar y esperar el reply; `dry-run` solo escribe el mensaje |
| `readReply`, `rootCause`, `causeChain` | Leer el reply de cualquier tipo y escribir la causa de una falla en una línea |

### 5.5 Evento

| Método | Por qué existe |
|---|---|
| `KafkaSenderDashboard.build` | Armar el `OfferInput` |
| `OfferKeyBuilder.refId`, `offerKey`, `waveKey`, `join` | Las llaves del evento y de las dos consultas |
| `OfferFulfillmentEmsSender.isEnabled`, `sendAsync` | Saber si hay destino y encolar el envío sin bloquear |
| `process` | Validar → esperar → consultar → armar → publicar; todo error va al log |
| `valid`, `assemble`, `publicar`, `retry`, `resultado`, `tag`, `names` | Reglas del evento, JSON, publicación por destino con reintentos y textos de resultado |
| `appointmentMinutes`, `iso`, `maskCardInJson` | Reglas del `Render JSON` de BW: duración de la cita, fechas con offset, tarjeta enmascarada dentro del JSON (llevan prueba propia) |
| `TextUtils.padLeft(…, 9, '0')`, `TextUtils.mask`, `TextUtils.isBlank` | `CustomerNo` a 9, tarjeta enmascarada y campos obligatorios |
| `OfferDataClient.find` | Consultar la BD con la primera fila |
| `EventDestinations.enabled`, `template` | Destino activo (Kafka antes que EMS alterno) y plantilla JMS pedida hasta publicar |
| `JmsOfferPublisher.publish` | Enviar el JSON (o con `envelope`) con `RefId` como correlación |

### 5.6 Respuesta y configuración

| Método | Por qué existe |
|---|---|
| `error(step, cause)` | La respuesta de error con el paso y la causa más profunda |
| `kafkaSuccessText`, `kafkaDisabledText`, `kafkaDryRunText`, `kafkaErrorText` | Textos de resultado del evento (solo van al log) |
| `build`, `format`, `dateTime`, `detail` (con `TextUtils.nz`) | Completar `{dateTime}`, `{step}`, `{detail}` y `{destination}` en los textos |
| `JmsConfig.*` | Las conexiones JMS del yml (`digital-integration.messaging.jms`) |
| `LibraryDbConfig` (solo anotaciones, sin métodos) | Declarar de dónde salen las entidades, el servicio y los repositorios de la librería; se prueba revisando las anotaciones |

### 5.7 `TextUtils` y `XmlUtil`

| Método | Por qué existe | Quién lo usa |
|---|---|---|
| `hasText(s)` | "Trae valor" = no es nulo ni solo espacios | `OfferKeyBuilder`, `OfferEventMapper`, `UpdateOfferResponseXmlMapper` |
| `isBlank(s)` | Lo contrario de `hasText`; se lee mejor en los `if` de "falta un obligatorio" | `OfferFulfillmentEmsSender` |
| `nz(s)` | `NULL` de la BD o campo ausente → `""` | `UpdateOfferResponseFactory` (el destino en los textos) |
| `padLeft(s, largo, c)` | Equivale a `tib:pad-front`; nulo se queda nulo y un texto que ya llega al largo no se toca | `OfferFulfillmentEmsSender` (`CustomerNo` a 9 con `'0'`) |
| `mask(s)` | Deja los últimos 4 caracteres; con 4 o menos no oculta nada | `AuditLogService`, `OfferFulfillmentEmsSender` |
| `XmlUtil.esc(s)` | Escapa `& < > " '`; nulo → `""` | `UpdateOfferRequestXmlMapper`, `JmsOfferPublisher` |
| `XmlUtil.tag(x, sangría, nombre, valor)` | Escribe `<nombre>valor</nombre>`; con valor nulo no escribe nada | `UpdateOfferRequestXmlMapper` |

---

## 6. Qué más se podría simplificar (necesita tu decisión)

| # | Candidato | Qué se ganaría | Qué se perdería |
|---|---|---|---|
| 1 | `EventDestinations.of(...)` | Hoy solo la usan las pruebas (y crea la instancia con `null`) | Cambiarla obliga a ajustar cuatro clases de prueba |
| 2 | `update-offer.ems.message-format`, `envelope`, `xml-namespace` y `dry-run` | Cuatro opciones menos del yml: BW siempre manda XSD | Poder probar otros formatos sin tocar código (son opciones del micro, no de BW) |
| 3 | Que `EventDestinations.enabled()` devuelva un solo destino (hoy una lista de 0 o 1) y que el sender deje de recorrer destinos | Quitar el ciclo y el "si un destino falla, los otros siguen" | Ajustar `OfferFulfillmentEmsSender` y sus pruebas con dos destinos |

---

## 7. Quién llama a quién

```
UpdateOfferController.updateOffer
 └─ UpdateOfferService.updateOffer
     ├─ AuditLogService.logRequest / logResponse
     └─ procesarOferta → ejecutar
         ├─ UpdateOfferRequestXmlMapper.toEmsXml / toEmsProperties
         │    └─ OfferEventMapper.map ─► UserTextParser, XmlUtil
         ├─ EmsSender.send ──► cola update-offer.ems.queue (espera el reply)
         ├─ consultarAlEms ─► UpdateOfferResponseXmlMapper.fromReply
         ├─ sendToKafka
         │    ├─ KafkaSenderDashboard.build ─► OfferKeyBuilder
         │    └─ OfferFulfillmentEmsSender.sendAsync   (otro hilo)
         │         └─ process ─► OfferDataClient.find ─► CopOfferFulfillmentService (librería)
         │                      └─ publicar ─► EventDestinations.enabled ─► JmsOfferPublisher.publish
         └─ return emsResponse   (la respuesta es la del EMS)
```

---

## 8. Pruebas

| Paquete | Clases de prueba |
|---|---|
| raíz y `config` | `UpdateOfferApplicationTest`, `LibraryDbConfigTest` |
| `controller`, `dto` | `UpdateOfferControllerTest`, `UpdateOfferRequestValidationTest`, `KeyProcessEnumTest` |
| `audit` | `AuditLogServiceTest` |
| `service` | `UpdateOfferServiceTest`, `UpdateOfferResponseFactoryTest` |
| `mapper` | `OfferEventMapperTest`, `UpdateOfferRequestXmlMapperTest`, `UpdateOfferResponseXmlMapperTest`, `UserTextParserTest` |
| `sender` | `EmsSenderTest`, `OfferFulfillmentEmsSenderTest` |
| `kafka` | `OfferKeyBuilderTest`, `KafkaSenderDashboardTest`, `OfferDataClientTest`, `OfferKafkaPropsTest`, `EventDestinationsTest`, `JmsOfferPublisherTest` |
| `utils` | Sin pruebas propias (ver 4.5); sale de JaCoCo con `<exclude>com/banamex/app/utils/**</exclude>` |
| `testutil` (apoyo) | `TestData`, `XmlTestUtil` |

Las pruebas son unitarias. Falta una de integración con el contexto de Spring completo, el EMS y la BD reales. En esta entrega no pude compilar ni correr las pruebas (el repositorio de Maven está bloqueado en mi entorno): corre `mvn clean verify` antes de subir los cambios.
