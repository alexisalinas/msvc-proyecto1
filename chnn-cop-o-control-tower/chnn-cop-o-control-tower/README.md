# chnn-cop-o-control-tower

Microservicio **Control Tower**: fulfillment de ofertas paramétricas. Java 21 · Spring Boot 3
(parent SWE `microservices-framework-parent` 1.0.64).

## Endpoint

`POST /sd-campaing-management/v1/control-tower`

Headers obligatorios (los valida `chnn-cop-lib-errors-handling`): `Accept`, `uuid`, `Content-Type`,
`ChannelId`, `sid`, `countryCode`, `businessCode`. Ejemplo de body para SoapUI: `docs/soapui-request.json`.

## Qué tiene

- `ControlTowerController`: `@HeaderValidation`, junta los headers y delega.
- DTOs del request (`FulfillParametricOfferRequest` y sus objetos) y del response
  (`FulfillParametricOfferResponse`), con Lombok y `jakarta.validation`.
- `ControlTowerService`: esqueleto; por ahora responde la respuesta exitosa del yml.
- `chnn-cop-lib-operation-db` y la conexión a Oracle en el yml (misma BD que update-offer).

Sin EMS ni Kafka.

## Pendientes

- [ ] Confirmar la ruta del endpoint.
- [ ] Agregar los pasos del proceso en `ControlTowerService`.
- [ ] 403 / 404 / 422 del swagger: confirmar qué excepción de la librería de errores genera cada uno.

## Comandos

```bash
mvn clean verify
mvn spring-boot:run
```
