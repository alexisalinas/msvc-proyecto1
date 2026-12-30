# Pendientes · chnn-cop-o-fulfillment-codestatus

Proceso migrado: `/BW/ParametricConfiguration/SubProcess/Fulfillment/GetCodesAndStatuses`
(los datos que BW cargaba al arrancar en `/BW/StartUp/startUpFulfillmentCodes`).

## Antes del primer `mvn clean verify`

- [ ] Este código no se compiló fuera de tu ambiente (no hubo acceso a los artefactos
      corporativos). Correr `mvn clean verify` y corregir lo que salga.
- [ ] Revisar con `mvn dependency:tree` que `spring-boot-starter-jdbc` y `ojdbc11` tomen la
      versión del parent SWE (no llevan `<version>` en el pom).
- [ ] `mvn dependency:tree | grep -i security`: si sale `spring-security`, agregar
      `SecurityConfig` con `permitAll` (Guía 10, sección Seguridad).
- [ ] Definir `DB_PASSWORD` como variable de entorno en STS (Run Configurations → Environment).

## Lo que se asumió

| Tema | Qué se hizo | Por qué / qué confirmar |
| --- | --- | --- |
| Acceso a la BD | Las consultas están en el micro (`repository/`) con `JdbcTemplate`; no se usa `chnn-cop-lib-operation-db` | Decisión del equipo; difiere de la Guía 10, que pide consultar con la librería |
| Nombres JSON | Cada columna va al campo del swagger según su descripción (`record_type` → `recordId`, `cpsm_auth_by` → `authorizationCode`…) | El `End` de BW hace `Copy-Of` con los nombres de columna; la conversión a JSON no está en este subproceso |
| Nombres que no coinciden | `firstNameFlag` ← `prevalidationflag`, `periodStartDate` ← `coolingperiodtime`, `createdChannel` ← `created_by` | Se dejaron como dice el swagger; confirmar con el consumidor |
| Listas vacías | `codeStatus` y `serviceMapping` no se envían si están vacías (`NON_EMPTY`) | En BW no aparece el nodo si no hay filas; si el consumidor espera `[]`, quitar la anotación |
| Campos nulos | Los campos de `CodeStatus` y `ServiceMapping` con columna `NULL` no se envían (`NON_NULL`) | En BW son opcionales (`?`) y el `Copy-Of` no pone el elemento; si el consumidor espera `null`, quitar la anotación |
| Código no válido | Responde las filas con `CPFM_HOST_CODE = '-99'` y sin `serviceMapping` | Igual que `SetFulfillmentCodesAndStatuses_InvalidFulfillmentProcessID` y el `Otherwise` vacío del `End` |
| Mayúsculas | `cardact` es código no válido | BW compara con `=` exacto |
| Columnas de fecha | Se pasan como texto | Confirmado: `CPSM_OPERATIONSTART/ENDTIMESTAMP` y `CPSM_COOLINGPERIODTIME` son `VARCHAR2` |
| Plantillas | `CPFM_REQUEST_TEMPLATE` y `CPFM_RESPONSE_TEMPLATE` se leen con `getString` | Son `CLOB`; el driver de Oracle regresa el texto completo. Probar con una plantilla real |
| Timeout de la consulta | 10 s (`spring.jdbc.template.query-timeout`) | Confirmado: `%%COP/QueryRecords/TimeoutDefault%%` = 10 |
| Descripción del swagger | No se envía ningún mensaje | La descripción habla de "send message of update offer"; parece copiada de otro micro |

## Diferencias de diseño con BW

| BW | Java | Motivo |
| --- | --- | --- |
| Consulta todo al arrancar y guarda 25 Shared Variables; solo se recarga al reiniciar | Consulta todo en el **primer request**, lo guarda en memoria por código (`FulfillmentMappingCache`) y lo **refresca todos los días a las 02:00 de Ciudad de México** (`FulfillmentMappingRefreshJob`, `refresh-cron` y `refresh-zone`) | Pedido del equipo: tomar cambios de las tablas sin reiniciar, a una hora fija; el micro arranca sin Oracle (Guía 10) |
| Si la BD falla al arrancar, reintenta con `Sleep` y detiene el motor (`Engine Command`) | Primera carga fallida: ese request responde error y el siguiente reintenta. Refresco fallido: se siguen usando los datos anteriores y el primer request después de 5 min (`retry-interval`) lo reintenta | No hace falta detener el micro ni quedarse sin datos |
| 24 ramas `[When]` + `Otherwise` | Lista `fulfillment-codestatus.valid-codes` en el yml + un `if` | Las 24 ramas hacen lo mismo con distinto código |

- [ ] Confirmar la hora del refresco con el equipo (por defecto 02:00 de Ciudad de México).
- [ ] Si el micro corre con varias réplicas, cada una refresca su propia memoria a esa hora.
- [ ] Un cambio en `valid-codes` requiere reiniciar el micro (el refresco recarga las tablas, no
      el yml).

## Documentos del micro (Guía 1)

- [ ] Árbol de flujo
- [ ] Relación con TIBCO
- [ ] Guía de condicionales
- [ ] Flujo detallado
