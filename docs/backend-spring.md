# Backend Spring Boot

## 1. Resumen

La API REST administra sesiones cifradas, usuarios, clientes, talleres, vehículos, órdenes de servicio y fallas. Usa el flujo `controller → facade → service → repository`; el módulo de vehículos registra titularidad, edición y cambios de estatus con auditoría.

**Fuentes:** `backend/src/main/java/com/taller/security/`.

## 2. Tecnologías

| Tecnología | Versión |
| --- | --- |
| Java | 21 |
| Spring Boot | 3.5.16 |
| Spring Security | Gestionada por Spring Boot |
| MySQL Connector/J | Gestionado por Spring Boot |
| JJWT | 0.12.6 |
| Cloudinary Java SDK (`cloudinary-http5`) | 2.6.0 |

**Fuente:** `backend/pom.xml`.

## 3. Cómo ejecutar

1. Iniciar MySQL: `docker compose --env-file .env up -d`.
2. Ejecutar la API: `cd backend && mvn spring-boot:run`.
3. Ejecutar pruebas: `mvn test`.

La API queda disponible en `http://localhost:8080`. La configuración se obtiene desde variables o archivos locales; no incluir secretos en el repositorio.

En despliegues, `PORT` reemplaza el puerto por defecto. `DB_URL` permite definir una URL JDBC completa con TLS para TiDB; cuando no está presente se conservan `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` y `DB_PASSWORD` locales. Ver [despliegue.md](despliegue.md).

## 4. Estructura del proyecto

| Paquete | Responsabilidad |
| --- | --- |
| `controller` | Rutas HTTP y contratos de transporte. |
| `facade` | Coordinación de clientes y talleres. |
| `service` | Reglas de negocio, transacciones y validaciones. |
| `repository` | Acceso JPA a MySQL. |
| `model` | Entidades persistentes. |
| `dto` | Contratos de entrada y salida. |
| `security` / `config` | JWT, roles, CORS y cadena de seguridad. |

## 5. Flujo de capas

Flujo: `controller → facade → service → repository → MySQL`. La edición, activación y desactivación de vehículos se ejecutan en transacciones y persisten su auditoría en la misma operación.

## 6. Módulos

| Módulo | Archivos principales | Regla relevante |
| --- | --- | --- |
| Clientes | `CustomerController`, `CustomerFacade`, `CustomerService` | Identidad única por CURP, RFC o email; alta y edición con talleres asociados. |
| Vehículos | `VehicleController`, `VehicleLookupController`, `VehicleFacade`, `VehicleService` | VIN y placas únicos; el VIN no es editable; un propietario vigente; transferencia conserva historial; edición y cambios de estatus quedan auditados; la consulta por VIN o placas solo expone nombre completo y estatus del propietario. |
| Talleres | `WorkshopController`, `WorkshopService` | RFC único; creación y edición solo GERENTE. |
| Usuarios | `UserRegistrationController`, `UserController`, `AuthService` | GERENTE administra todas las cuentas; SECRETARIO solo cuentas no gerenciales; los restablecimientos invalidan sesiones anteriores. |
| Órdenes y fallas | `ServiceOrderController`, `TechnicianOrderController`, `ClientPortalController`, `ServiceOrderService` | GERENTE/SECRETARIO abren y asignan órdenes; MECANICO solo modifica sus órdenes abiertas; CLIENTE solo consulta las vinculadas a su cuenta. |
| Catálogos | Controladores postal, estatus y vehicular | CP, marcas, modelos, versiones y estatus. |
| Fotos | `FileStorageService` | Valida imágenes de máximo 10 MB; con `CLOUDINARY_URL` guarda una URL HTTPS de Cloudinary, sin esa variable usa `UPLOAD_DIR` local. |

## 7. Endpoints

| Método | Ruta | Rol | Descripción |
| --- | --- | --- | --- |
| POST | `/api/auth/login` | Público | Inicia sesión y entrega una sesión JWE en cookie `HttpOnly`; la respuesta no expone el token. |
| GET | `/api/auth/csrf` | Público | Emite el token CSRF que el SPA envía en mutaciones autenticadas. |
| POST | `/api/auth/logout` | Autenticado | Expira la cookie de sesión. |
| POST | `/api/auth/forgot-password`, `/reset-password`, `/change-password` | Según ruta | Recuperación y cambio de contraseña; los tokens de recuperación se almacenan hasheados. |
| GET/POST/PATCH | `/api/secretaria/users/**` | GERENTE, SECRETARIO | Lista, crea, edita y restablece contraseñas de cuentas no gerenciales. |
| GET/PATCH | `/api/admin/users/**` | GERENTE | Administración total de cuentas y contraseñas. |
| GET/POST/PUT | `/api/talleres`, `/api/talleres/{id}` | Autenticado / GERENTE en escritura | Consulta y administra talleres. |
| GET/POST/PUT | `/api/secretaria/clientes`, `/api/secretaria/clientes/{id}` | GERENTE, SECRETARIO | Lista, registra y edita clientes. |
| PATCH | `/api/secretaria/clientes/{id}/suspender`, `/habilitar` | GERENTE | Cambia el estatus lógico del cliente. |
| PATCH | `/api/secretaria/clientes/{id}/portal-user` | GERENTE, SECRETARIO | Vincula una cuenta con rol CLIENTE al expediente del cliente. |
| POST | `/api/secretaria/ordenes` | GERENTE, SECRETARIO | Abre una orden para un vehículo del cliente y asigna un técnico activo. |
| GET/PATCH/POST | `/api/tecnico/ordenes/**` | MECANICO | Consulta sus órdenes, cambia su estatus y registra o actualiza fallas mientras sigan abiertas. |
| GET | `/api/cliente/ordenes` | CLIENTE | Consulta las órdenes, vehículos y fallas del expediente vinculado. |
| GET/POST/PUT | `/api/secretaria/clientes/{customerId}/vehiculos[/{vehicleId}]` | GERENTE, SECRETARIO | Lista, registra y edita la ficha del propietario actual. El `PUT` no admite VIN. |
| PATCH | `/api/secretaria/clientes/{customerId}/vehiculos/{vehicleId}/desactivar` | GERENTE, SECRETARIO | Desactiva un vehículo activo con motivo obligatorio y auditoría. |
| PATCH | `/api/secretaria/clientes/{customerId}/vehiculos/{vehicleId}/activar` | GERENTE, SECRETARIO | Activa un vehículo suspendido con motivo obligatorio y auditoría. |
| PATCH | `/api/secretaria/clientes/{customerId}/vehiculos/{vehicleId}/transferir` | GERENTE, SECRETARIO | Transfiere vehículo e historial de dueño. |
| GET | `/api/secretaria/clientes/{customerId}/vehiculos/{vehicleId}/historial-propietarios` | GERENTE, SECRETARIO | Devuelve historial de titularidad. |
| GET | `/api/secretaria/clientes/{customerId}/vehiculos/{vehicleId}/historial-auditoria` | GERENTE, SECRETARIO | Devuelve quién, cuándo, motivo y estados antes/después de edición o cambio de estatus. |
| GET | `/api/secretaria/vehiculos/consulta?vin=…` o `?plate=…` | GERENTE, SECRETARIO | Consulta exacta; devuelve vehículo, nombre y estatus del propietario actual y talleres asociados. Responde 400 ante parámetros inválidos o ambiguos y 404 si el vehículo no existe. |
| GET | `/api/catalogos/**` | Autenticado | Consulta catálogos postales y vehiculares. |
| GET/POST/PUT/DELETE | `/api/admin/estatus/**`, `/api/admin/users/**` | GERENTE | Administra estatus y usuarios; las cuentas se listan por página (`page`, `size` máximo 100, `sortBy`, `direction`). |
| GET | `/health` | Público | Liveness mínimo para el balanceador; responde `{"status":"UP"}` sin consultar secretos ni datos internos. |

**Fuentes:** controladores en `backend/src/main/java/com/taller/security/controller/`.

## 8. Modelo de datos

| Tabla | Datos principales | Relaciones y restricciones |
| --- | --- | --- |
| `customers` | Identidad, contacto, dirección, foto, estatus | CURP, RFC y email únicos; creado por `users`. |
| `users` | Cuenta, roles, hash BCrypt, versión de sesión | `session_version` invalida sesiones previas y `password_changed_at` registra el cambio. |
| `workshops` | Sucursal, RFC, contacto y dirección | RFC único. |
| `customer_workshop` | Visitas por cliente y taller | Par único cliente/taller. |
| `vehicles` | VIN, placas, datos técnicos y estatus | VIN y placas únicos; propietario actual en `customer_id`. |
| `vehicle_ownership_history` | Altas, bajas, motivo y ejecutor | Conserva cada titularidad. |
| `vehicle_audits` | Acción, motivo, instantáneas antes/después y ejecutor | Rastro inmutable de actualización, desactivación y activación; no referencia ni altera órdenes de servicio. |
| `service_orders` | Cliente, vehículo, taller, técnico, estatus y fechas | Conserva la orden asignada; referencias restrictivas para preservar historial. |
| `service_order_faults` | Falla, diagnóstico, estatus y técnico reportante | Pertenece a una orden y solo se modifica mientras esta no esté cerrada. |
| `service_order_inspections` | Checklist de diagnóstico, resultado, comentario y evidencia | Una fila inmutable por punto de inspección y orden; el técnico solo puede guardarlo en diagnóstico. |
| `service_quotes` y `service_quote_lines` | Versión, vigencia, importes y renglones | Una versión por orden; el folio usa `OR-…-Vn`. Los renglones de pieza guardan quién la proporciona. |
| `status_catalog` | Valor y descripción de estatus | Referenciado por clientes y vehículos. |

**Fuente:** `database/schema.sql`.

## 9. Seguridad

La sesión es un JWE AES-GCM derivado de `JWT_SECRET`, almacenado en una cookie `HttpOnly` con `SameSite=Strict`; no se entrega al JavaScript. Las mutaciones usan token CSRF emitido por cookie y encabezado. La cookie `XSRF-TOKEN` no es HttpOnly porque Vue debe leerla; se emite con `Path=/`, `SameSite=Strict` y `Secure` cuando `AUTH_COOKIE_SECURE=true`. `/api/auth/**` y `/health` son públicas; el resto requiere autenticación. `SecurityConfig` aplica GERENTE/SECRETARIO a `/api/secretaria/**`, GERENTE a `/api/admin/**`, MECANICO a `/api/tecnico/**` y CLIENTE a `/api/cliente/**`. Las respuestas incluyen CSP restrictiva, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y HSTS. `server.forward-headers-strategy=framework` reconoce los encabezados del proxy HTTPS.

En cada solicitud, `JwtAuthenticationFilter` descifra la sesión, carga al usuario y compara su versión de sesión. Un usuario deshabilitado o con una sesión antigua después de cambio de contraseña, edición o baja no obtiene autenticación para rutas protegidas.

El administrador inicial está deshabilitado por defecto. Solo se crea cuando `ADMIN_INITIAL_ENABLED=true` y se proporcionan `ADMIN_INITIAL_NAME`, `ADMIN_INITIAL_EMAIL` y `ADMIN_INITIAL_PASSWORD` de al menos 12 caracteres; no existen contraseñas predeterminadas en el código.

`LoginAttemptService` bloquea una cuenta durante 15 minutos después de cinco accesos fallidos. Su registro LRU está acotado a 10,000 entradas para evitar crecimiento de memoria por intentos contra correos inexistentes.

No se registran tokens ni contraseñas.

## 10. Manejo de errores

| Situación | Respuesta | Mensaje al usuario |
| --- | --- | --- |
| Validación HTTP | 400 | Mensaje por campo o dato inválido. |
| Credenciales inválidas | 401 | Correo o contraseña inválidos, sin revelar qué dato falló. |
| Límite de accesos | 429 | Demasiados intentos; se debe esperar 15 minutos. |
| VIN o placas duplicados | 409 | Indica si pertenece al cliente seleccionado u otro. |
| Vehículo inexistente | 404 | No se encontró un vehículo con el VIN o las placas proporcionadas. |
| Restricción de base de datos | 400 o 409 | No se pudo guardar o registro duplicado. |
| Error no controlado | 500 | Ocurrió un error interno del servidor. |
| Imagen mayor a 10 MB | 400 | La foto no debe superar 10 MB. |
| JSON ausente o inválido | 400 | La petición contiene JSON inválido o datos no soportados. |
| Tipo de contenido no admitido | 415 | El tipo de contenido no es compatible con este endpoint. |

**Fuente:** `RestExceptionHandler.java`.

## 11. Pruebas

`VehicleServiceTest` cubre duplicidad, transferencia, consulta normalizada por VIN y placas, VIN inexistente, edición que conserva el VIN y auditoría de desactivación/activación. `JwtServiceTest` comprueba que la sesión se emite como JWE, no acepta secretos inválidos y rechaza una clave distinta. `LoginAttemptServiceTest` comprueba el bloqueo tras cinco fallos. `AuthControllerRequestValidationTest` verifica que login sin cuerpo responde 400 y con tipo no permitido responde 415, sin detalles internos. Ejecutar `mvn test`.

## 12. Pendientes y limitaciones

La consulta muestra los talleres asociados al propietario actual. El modelo `vehicles` no tiene una relación directa con una sucursal específica. Este repositorio no contiene un módulo ni tablas de órdenes cerradas; las operaciones vehiculares no escriben ni modifican información de órdenes.

## 13. Historial de cambios

| Fecha | Cambio | Archivos |
| --- | --- | --- |
| 2026-11-26 | Alineado el tipo de código postal del esquema nuevo de TiDB con las entidades JPA: `VARCHAR(5)` en talleres, clientes y catálogo SEPOMEX. | `database/tidb-cloud-schema.sql`, `Workshop`, `Customer`, `PostalSettlement`. |
| 2026-11-26 | Preparado para Render y TiDB: puerto externo, cabeceras de proxy, liveness, JDBC configurable, límites de pool y fotos Cloudinary opcionales con límite de 10 MB. | `application.yml`, `Dockerfile`, `HealthController`, `SecurityConfig`, `FileStorageService`, `pom.xml`. |
| 2026-11-27 | Ajustados BCrypt 10, CSRF de lectura Vue, errores HTTP 400/415, cachés Caffeine acotadas, virtual threads y pool conservador para Render. | `SecurityConfig`, `RestExceptionHandler`, `CatalogCacheConfig`, servicios de catálogos, repositorios/servicio de clientes, `application.yml`, pruebas. |
| 2026-11-24 | Sesión JWE en cookie HttpOnly, CSRF, revocación por versión, recuperación con token hasheado, administración de usuarios por rol y órdenes/fallas con portales técnico y cliente. | `SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, `AuthService`, controladores, facades, entidades y `schema.sql`. |
| 2026-11-08 | Añadidas cabeceras de seguridad para respuestas de API y mensaje público genérico ante errores no controlados. | `SecurityConfig`, `RestExceptionHandler`, `VehicleLookupControllerSecurityTest`. |
| 2026-11-05 | Documentado el flujo de edición sin VIN, activación/desactivación con motivo y auditoría inmutable de vehículos. | `VehicleController`, `VehicleFacade`, `VehicleService`, `VehicleDtos`, `VehicleAudit`, `VehicleAuditRepository`, `VehicleServiceTest`. |
| 2026-11-05 | Verificación de usuarios deshabilitados en JWT, respuesta 404 para consulta vehicular inexistente, reducción del DTO del propietario y pruebas de VIN/placas/autorización. | `JwtAuthenticationFilter`, `VehicleNotFoundException`, `RestExceptionHandler`, `VehicleService`, `VehicleDtos`, pruebas de vehículos, JWT y controlador. |
| 2026-11-05 | Se verificó el contrato de consulta por VIN/placa para su consumo desde la vista; no se modificó la API. | `VehicleLookupController`, `VehicleService`, `VehicleDtos`. |
| 2026-11-03 | Documentación inicial y consulta de vehículo por VIN/placa. | `VehicleLookupController`, `VehicleService`, `VehicleDtos`. |
# Backend Spring Boot

## Fase 05: órdenes y cotizaciones

`ServiceOrderController` expone la administración de órdenes bajo `/api/secretaria/ordenes`; delega a `ServiceOrderFacade`, que mantiene el patrón controller → facade → service → repository. `ServiceOrderService` valida propiedad cliente/vehículo, evita órdenes abiertas duplicadas, asigna mecánicos activos, registra auditoría y crea versiones de cotización. Cada versión usa el folio de la orden (`OR-…-Vn`); en las piezas, la mano de obra se calcula en el backend al 15 % del precio o valor de referencia. Una pieza proporcionada por `CLIENTE` conserva precio de pieza en cero, pero cobra ese 15 % de instalación. `OrderPdfService` genera el documento unificado de recepción y cotización en memoria con OpenPDF.

Las entidades nuevas `ServiceOrderWork`, `ServiceOrderPart`, `ServiceOrderPhoto`, `ServiceOrderHistory`, `ServiceQuote` y `ServiceQuoteLine` conservan el detalle operativo sin borrar versiones ni historial. Las fotografías se escriben mediante `FileStorageService` y las rutas se almacenan en `service_order_photos`. `GET /api/secretaria/ordenes/{ordenId}/fotos/{fotoId}` comprueba que la evidencia pertenezca a la orden antes de entregarla; sirve la copia local o redirige a la URL HTTPS de Cloudinary cuando aplique.

Roles: GERENTE, SECRETARIO y RECEPCIONISTA administran órdenes; MECANICO accede a `/api/tecnico/ordenes` y el servicio verifica que sea el mecánico asignado; CLIENTE obtiene solo sus recursos por `/api/cliente/ordenes`.

La recepción multipart de `POST /api/secretaria/ordenes` recibe el DTO `request` y una o más partes `photos`; exige técnico activo, kilometraje, gasolina, fecha estimada y evidencia fotográfica. Se pueden añadir más evidencias posteriormente y cada una queda auditada. Un mecánico asignado inicia y termina su propio diagnóstico; solo después se puede crear una cotización. `PATCH /api/secretaria/ordenes/{id}/cotizaciones/aprobar` y `/rechazar` permiten a GERENTE, SECRETARIO o RECEPCIONISTA registrar la decisión; las rutas equivalentes bajo `/api/cliente/ordenes/{id}` verifican la pertenencia de la orden al CLIENTE autenticado. El rechazo exige motivo, queda auditado y habilita una nueva versión. `PATCH /api/secretaria/ordenes/{id}/entregar` registra la entrega física, su hora real y la auditoría únicamente cuando la orden está `APROBADA`. El comprobante PDF muestra la última cotización vigente o la leyenda **Cotización pendiente**; incorpora miniaturas de evidencias locales o de Cloudinary, recepción, servicio, diagnóstico, tabla de cotización, notas de piezas, importes, estado y firmas. La descarga por versión conserva el mismo diseño usando la versión solicitada.

La fase 06 incorpora `PUT /api/tecnico/ordenes/{id}/checklist` y `POST /api/tecnico/ordenes/{id}/checklist/{code}/foto`, ambos limitados al mecánico asignado. `AuthService` no emite JWT al validar contraseña: guarda un hash BCrypt de un código de seis dígitos, lo expira a los diez minutos y solo `POST /api/auth/login/verify` completa el inicio de sesión. `MailNotificationService` usa SMTP configurable y absorbe errores de envío para no afectar transacciones del taller.

| Fecha | Cambio | Archivos |
| --- | --- | --- |
| 2026-12-03 | Añadidas aprobación/rechazo auditados de cotización, versiones posteriores al rechazo, mano de obra por pieza y entrega condicionada a aprobación. | `ServiceOrderController`, `ClientPortalController`, `ServiceOrderFacade`, `ServiceOrderService`, DTOs, entidades de cotización, esquemas y `OrderPdfService`. |
| 2026-12-03 | Mano de obra calculada de forma autoritativa al 15 % del precio o valor de referencia por pieza. | `ServiceOrderService`, `OrderPdfServiceTest`. |
