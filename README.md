# Monte Café: tienda con Placetopay WebCheckout

Tienda de café hecha con Java 17, Spring Boot y Swagger, integrada con
Placetopay WebCheckout (ambiente de pruebas).

## Cómo correrla
1. Importar en Eclipse: File > Import > Maven > Existing Maven Projects.
2. Copiar `config.properties.example` como `config.properties` y poner el login y el secretKey.
3. Ejecutar `Application.java` (Run As > Java Application).
4. Tienda: http://localhost:8080 | Swagger: http://localhost:8080/swagger-ui.html

## Estructura
- `model`: productos, pedido y `PlacetopayClient` (autenticación y llamadas a la API)
- `service`: reglas del pago (`PagoService`)
- `controller`: la web (`TiendaController`) y la API REST (`PagoApiController`)
- `view`: HTML (`Vista`) y estilos

## Flujo de pago
1. El usuario escoge cafés y llena sus datos.
2. El comercio llama `POST /api/session` y recibe `requestId` y `processUrl`.
3. Se redirige al usuario a `processUrl`, donde paga.
4. Al volver, el comercio llama `POST /api/session/{requestId}` y muestra el estado real.

Autenticación: `tranKey = Base64(SHA-256(nonce + seed + secretKey))`.
Las peticiones y respuestas se guardan en `peticiones.log`.

## API del comercio
- `POST /api/pagos`: crea el pago y devuelve `referencia`, `requestId` y `processUrl`.
- `GET /api/pagos/{referencia}`: consulta el estado.

## Tarjetas de prueba (fecha vigente, cualquier CVV)
| Resultado | Tarjeta |
|---|---|
| Aprobado | 5367680000000005 |
| Rechazado | 5367680000000013 |
| Pendiente | 376651707554974 |

## Limitaciones
Los pedidos se guardan en memoria. No hay notificación ni tarea que actualice
los pagos pendientes: el estado se consulta al abrir el pedido.