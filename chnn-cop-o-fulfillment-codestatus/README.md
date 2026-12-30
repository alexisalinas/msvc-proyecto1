# chnn-cop-o-fulfillment-codestatus

Consulta los estatus, plantillas y servicios configurados para un código de fulfillment.

`POST /v1/channels/cop/fulfillment/codes/status`

```json
{ "fulfillmentCode": "CARDACT" }
```

## Flujo

La configuración se carga **una sola vez**, en el primer request: se consultan todas las
filas de `COP_PRMTC_FULFILLMENT_MAPPING` y `COP_PRMTC_SERVICE_MAPPING` y se guardan en
memoria separadas por código. Las siguientes peticiones no van a la BD. Todos los días a la
hora de `fulfillment-codestatus.refresh-cron` (02:00 de `refresh-zone`, Ciudad de México)
`FulfillmentMappingRefreshJob` vuelve a consultar la BD; si ese refresco falla, se siguen
usando los datos anteriores y el primer request después de 5 min (`retry-interval`) lo
reintenta.

```
fulfillmentCode en valid-codes → codeStatus     (filas del código, en memoria)
                               → serviceMapping (filas del código, en memoria)
cualquier otro código          → codeStatus     (filas con CPFM_HOST_CODE = '-99')
                               → sin serviceMapping
```

## Paquetes

```
com.banamex.app
├─ FulfillmentCodeStatusApplication
├─ controller/  FulfillmentCodeStatusController (@HeaderValidation)
├─ dto/         request, response, CodeStatus, ServiceMapping, RequestHeaders
├─ service/     FulfillmentCodeStatusService (orquesta)
├─ repository/  FulfillmentMappingQuery (SQL) · FulfillmentMappingRepository (JdbcTemplate)
├─ client/      FulfillmentMappingCache (configuración en memoria por código)
│               FulfillmentMappingRefreshJob (refresco diario)
├─ audit/       AuditLogService ([REQUEST] y [RESPONSE])
└─ config/      FulfillmentCodeStatusProperties · SchedulingConfig
```

## Correr

1. Define la variable de entorno `DB_PASSWORD`.
2. Ejecuta:

```bash
mvn clean verify
mvn spring-boot:run
```

Lo que falta confirmar está en `PENDIENTES.md`.
