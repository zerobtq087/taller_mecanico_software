# Frontend Vue

## 1. Resumen

La aplicación Vue ofrece inicio de sesión, recuperación de acceso y un panel operativo para talleres, clientes, usuarios, vehículos, técnicos y clientes finales. Consume la API mediante una capa `facade`; la sesión permanece en una cookie `HttpOnly` y no se conserva un token en el navegador. Los formularios e historiales se presentan en diálogos con estilo visual uniforme y adaptable.

**Fuentes:** `frontend/src/`.

## 2. Tecnologías

| Tecnología | Versión |
| --- | --- |
| Vue | 3.5.43 |
| Vite | 8.3.0 |
| Vuetify | 3.13.4 |
| SweetAlert2 | ^11.26.25 |
| Material Design Icons | 7.4.47 |
| Bootstrap utilities | 5.3.8 |

**Fuente:** `frontend/package.json`.

## 3. Cómo ejecutar

1. Entrar en la carpeta: `cd frontend`.
2. Instalar dependencias: `yarn install`.
3. Iniciar desarrollo: `yarn dev`.
4. Compilar producción: `yarn build`.

La interfaz queda en `http://localhost:5173`; usar `yarn preview` para previsualizar la compilación de producción.

En Vercel, `vercel.ts` compila el mismo proyecto y reenvía `/api` a Render. Debe configurarse `VITE_API_URL=/api` y `RENDER_BACKEND_ORIGIN`; ver [despliegue.md](despliegue.md).

## 4. Estructura del proyecto

| Ruta | Contenido |
| --- | --- |
| `src/App.vue` | Sesión, navegación lateral, selector de tema y contenedor de módulos. |
| `src/components/` | Clientes, talleres, usuarios, consulta de vehículos, portal técnico y portal de cliente. |
| `src/facades/workshopFacade.js` | Operaciones consumidas por componentes. |
| `src/services/api.js` | Solicitudes HTTP, JWT y manejo centralizado de errores. |
| `src/plugins/vuetify.js` | Tema Vuetify. |
| `src/style.css` | Estilos globales. |
| `vercel.ts` | Rewrites de `/api` hacia Render y fallback SPA para recargas. |

## 5. Flujo de datos

Flujo: `componente → workshopFacade → api.js → backend`. `api.js` usa `credentials: 'include'`, obtiene el token CSRF enmascarado de `/api/auth/csrf` antes de cada mutación y lo envía como `X-XSRF-TOKEN`; el navegador transporta la cookie de sesión protegida.

## 6. Pantallas

| Componente | Propósito | Roles visibles |
| --- | --- | --- |
| `App.vue` | Login, recuperación, panel y navegación. | Según sesión. |
| `WorkshopsModule.vue` | Consulta y edición de talleres. | Todos autenticados; escritura GERENTE. |
| `CustomersModule.vue` | Administración de clientes, vehículos, transferencias, historiales y diálogos de formulario, detalle, tabla y advertencia. | GERENTE, SECRETARIO. |
| `UsersModule.vue` | Consulta y roles de usuarios. | GERENTE, SECRETARIO según navegación; backend limita administración. |
| `VehicleLookupModule.vue` | Consulta por VIN o placas. | GERENTE, SECRETARIO. |
| `TechnicianModule.vue` | Mis órdenes, cambio de estatus y registro/diagnóstico de fallas. | MECANICO. |
| `ClientPortalModule.vue` | Consulta de vehículos, órdenes y fallas de su propio expediente. | CLIENTE. |

## 7. Acciones y botones

| Pantalla | Botón o ícono | Descripción | Qué hace |
| --- | --- | --- | --- |
| Clientes | Acciones | Editar, vehículos, historial, suspender o habilitar. | Abre el flujo elegido para el cliente. |
| Vehículos | Lápiz, historial, desactivar, activar y transferencia | Edita la ficha sin cambiar el VIN, consulta la auditoría o el historial de dueños, desactiva/activa con motivo y confirma transferencias; los íconos permanecen en una sola fila, con desplazamiento horizontal de tabla si el espacio no alcanza. | Opera sobre el vehículo seleccionado. |
| Consulta vehículos | VIN, Placas, Consultar | Selecciona identificador e inicia búsqueda. | Muestra el resultado exacto. |
| Clientes | Buscar código postal | Ícono de mapa con tooltip y etiqueta accesible. | Consulta el código postal capturado. |
| Clientes, usuarios y talleres | Cancelar, guardar, crear, actualizar y transferir | Acciones dentro de diálogos uniformes. | Confirman o descartan la operación activa. |
| Barra superior | Modo claro / Modo oscuro | Muestra el tema actualmente activo y permite alternar entre negro/morado y azul/blanco; tiene etiqueta accesible. | Guarda la preferencia visual localmente. |
| Clientes / vehículos | Abrir orden de servicio | Selecciona taller, técnico activo y falla reportada. | Crea una orden desde el vehículo del cliente. |
| Clientes | Vincular acceso cliente | Selecciona una cuenta CLIENTE no vinculada. | Da acceso al portal del expediente seleccionado. |

## 8. Consumo de la API

`VehicleLookupModule.vue` permite seleccionar VIN o placas mediante un control etiquetado para tecnologías asistivas. Normaliza el texto a mayúsculas, muestra el error directamente en el campo y limpia el valor, resultado y mensaje anterior al cambiar el criterio. Una coincidencia muestra tarjetas responsivas con datos del vehículo, nombre y estatus del propietario, y talleres asociados al cliente.

| Función del facade | Endpoint | Uso |
| --- | --- | --- |
| `customers.lookupVehicle({ vin })` | `GET /secretaria/vehiculos/consulta?vin=…` | Consulta exacta por VIN. |
| `customers.lookupVehicle({ plate })` | `GET /secretaria/vehiculos/consulta?plate=…` | Consulta exacta por placas. |
| `customers.updateVehicle(...)` | `PUT /secretaria/clientes/{customerId}/vehiculos/{vehicleId}` | Guarda los campos editables; el VIN no se envía al editar. |
| `customers.deactivateVehicle(...)` | `PATCH /secretaria/clientes/{customerId}/vehiculos/{vehicleId}/desactivar` | Envía el motivo después de la confirmación. |
| `customers.activateVehicle(...)` | `PATCH /secretaria/clientes/{customerId}/vehiculos/{vehicleId}/activar` | Envía el motivo después de la confirmación. |
| `customers.vehicleAuditHistory(...)` | `GET /secretaria/clientes/{customerId}/vehiculos/{vehicleId}/historial-auditoria` | Abre el historial de acciones auditadas. |
| `orders.create(...)` | `POST /secretaria/ordenes` | Abre y asigna una orden de servicio. |
| `orders.listForTechnician()` | `GET /tecnico/ordenes` | Carga únicamente las órdenes del técnico autenticado. |
| `orders.listForClient()` | `GET /cliente/ordenes` | Carga el historial del cliente autenticado. |

## 9. Validaciones de formularios

| Formulario | Campo | Regla |
| --- | --- | --- |
| Consulta vehículo | VIN | 17 caracteres; no I, O ni Q. |
| Consulta vehículo | Placas | 5 a 10 caracteres: letras, números o guion. |
| Cliente | Datos personales, CURP, RFC, teléfono y CP | Validación previa en `CustomersModule.vue`. |
| Cliente y taller | Fotografía | Solo imágenes de máximo 10 MB; el mensaje previo evita enviar archivos mayores. |
| Vehículo | VIN, placas y datos técnicos | En alta valida VIN, placas y datos técnicos; en edición el VIN es de solo lectura y no forma parte del envío. |
| Cambio de estatus | Motivo | Obligatorio antes de confirmar desactivación o activación; el backend valida la transición. |

## 10. Alertas y mensajes

SweetAlert2 confirma altas, transferencias, cambios de estatus y errores de formularios. Antes de desactivar o activar un vehículo solicita un motivo; después informa que el cambio quedó auditado. La consulta vehicular presenta mensajes de validación, éxito, error o ausencia de resultados mediante `v-alert`; las validaciones de formato también se muestran junto al campo. Los íconos de clientes, vehículos, estatus y código postal tienen tooltip y `aria-label`.

## 11. Seguridad

La sesión se transporta en cookie `HttpOnly`; `localStorage` solo conserva la preferencia `taller-theme` y datos visuales mínimos del usuario, no el token. `api.js` conserva en memoria el token CSRF enmascarado que entrega `/api/auth/csrf` y lo envía para mutaciones; no usa como encabezado el valor sin enmascarar de la cookie. Si el backend responde `403`, renueva CSRF y reintenta una sola vez la misma solicitud. La cookie CSRF permanece legible por JavaScript de forma intencional y se limita con `SameSite=Strict`; la sesión no es legible por la vista. Las opciones se ocultan según el rol, pero la autorización real se valida en el backend. No hay contraseñas almacenadas en el frontend.

## 12. Pendientes y limitaciones

No existe un ejecutor de pruebas automatizadas para el frontend; la verificación mínima es `yarn build` y la prueba manual contra la API local.

Los diálogos se adaptan al ancho disponible en móvil y permiten desplazamiento interno para contenido extenso.

## 13. Diseño visual

`src/style.css` concentra el sistema visual: modo oscuro negro/morado con acentos de apoyo, y modo claro blanco/azul. `App.vue` muestra el nombre del tema activo y alterna los temas Vuetify `tallerDark` y `tallerLight`; la preferencia se conserva en el navegador. En modo claro, nombres y correos de las filas de clientes usan tonos azul oscuro para mantener contraste. La barra lateral conserva su expansión al pasar el cursor; las tarjetas y botones responden con transiciones breves, sin sustituir señales de foco ni etiquetas accesibles.

Las tablas ahora distinguen cabecera, filas alternadas y estado hover. Las acciones de vehículos no se dividen en dos renglones. Los diálogos tienen cabecera, contenido desplazable y acciones legibles en escritorio; en móvil ocupan el ancho disponible y apilan sus acciones para evitar recortes. En pantallas estrechas, la navegación conserva sus opciones en una cuadrícula compacta para priorizar el contenido activo. Los overlays y diálogos también reciben el tema seleccionado: oscuro negro/morado o claro azul/blanco.

## 14. Historial de cambios

| Fecha | Cambio | Archivos |
| --- | --- | --- |
| 2026-11-24 | Eliminado el token de `localStorage`; consumo por cookie HttpOnly y CSRF. Añadidas administración de cuentas por secretaria/gerencia, vínculo de cuenta cliente, orden de servicio y portales técnico/cliente. | `App.vue`, `api.js`, `workshopFacade.js`, `UsersModule.vue`, `CustomersModule.vue`, `TechnicianModule.vue`, `ClientPortalModule.vue`. |
| 2026-12-02 | Corregido el envío de CSRF: las mutaciones usan el token enmascarado emitido por `/api/auth/csrf`, con una renovación y un único reintento ante 403 para sesiones ya abiertas. | `api.js`. |
| 2026-12-02 | El formulario de órdenes convierte la entrega estimada local a ISO-8601 antes de enviarla al backend, compatible con el campo `Instant`. | `OrdersModule.vue`. |
| 2026-11-26 | Límite de fotos actualizado a 10 MB y preparación de Vercel con proxy `/api` y fallback SPA. | `CustomersModule.vue`, `WorkshopsModule.vue`, `vercel.ts`. |
| 2026-11-27 | Configuradas cabeceras de seguridad y caché para Vercel: CSP compatible con Vuetify/MDI/Cloudinary, anti-clickjacking, `nosniff`, referrer privado y cache inmutable solo para assets con hash. | `vercel.json`. |
| 2026-11-27 | La tabla de usuarios solicita páginas al backend; los selectores de cuentas solicitan como máximo 100 opciones ordenadas por nombre. | `UsersModule.vue`, `CustomersModule.vue`, `workshopFacade.js`, `api.js`. |
| 2026-11-05 | Corregido el contraste del nombre y correo de clientes dentro de la tabla en modo claro. | `style.css`. |
| 2026-11-05 | Corregida la nomenclatura del selector para indicar el tema activo y reforzado el contraste de texto e iconos azules del modo claro. | `App.vue`, `style.css`. |
| 2026-11-05 | Acciones de vehículos fijadas a una sola fila y corrección del tema de diálogos teletransportados por Vuetify: oscuro negro/morado y claro azul/blanco. | `CustomersModule.vue`, `App.vue`, `style.css`. |
| 2026-11-05 | Acciones de usuarios agrupadas en una sola fila y selector accesible de tema oscuro/claro, con paleta clara azul/blanca persistida localmente. | `UsersModule.vue`, `App.vue`, `vuetify.js`, `style.css`. |
| 2026-11-05 | Refinamiento transversal de la interfaz: jerarquía de paneles, tablas con mejor lectura, formularios con foco visible, diálogos adaptables y microinteracciones en navegación, tarjetas y botones. No modifica rutas, permisos ni consumo de API. | `style.css`. |
| 2026-11-05 | Documentado el flujo de ficha vehicular: editar y validar sin cambiar VIN, guardar y consultar auditoría; además, desactivar/activar con motivo y confirmación. | `CustomersModule.vue`, `workshopFacade.js`, `api.js`. |
| 2026-11-05 | Unificación visual y adaptable de diálogos; variantes de formulario, detalle, tabla y advertencia, además de etiquetas accesibles en la consulta. | `CustomersModule.vue`, `UsersModule.vue`, `WorkshopsModule.vue`, `VehicleLookupModule.vue`, `style.css`. |
| 2026-11-05 | Mejora visual de la consulta: introducción, controles compactos, tarjetas responsivas y breakpoint de navegación para laptop. | `VehicleLookupModule.vue`, `style.css`. |
| 2026-11-03 | Documentación inicial y pantalla de consulta vehicular. | `VehicleLookupModule.vue`, `App.vue`, `workshopFacade.js`, `api.js`. |
# Frontend Vue

## Fase 05: órdenes y cotizaciones

`src/components/OrdersModule.vue` concentra la operación de recepción: lista paginada, filtros, alta, corrección, fotos, asignación, cambio a diagnóstico, historial, cotizaciones y descarga de PDFs. Está disponible para GERENTE, SECRETARIO y RECEPCIONISTA desde la barra lateral; el botón de cancelación se muestra exclusivamente al GERENTE.

El componente consume `workshopFacade.orders`, que encapsula la API de `src/services/api.js`. Las descargas de PDF se realizan con `fetch`, cookies de sesión y la ruta relativa `/api`; Vite la reenvía a `http://localhost:8080` durante el desarrollo y Vercel conserva el mismo prefijo en producción. Esto evita que el navegador dependa de una conexión directa al puerto local del backend.

`TechnicianModule.vue` permite al mecánico asignado iniciar y terminar el diagnóstico de sus órdenes. `ClientPortalModule.vue` sigue limitado a sus propias órdenes y documentos, e incluye la decisión de aprobación o rechazo para una cotización pendiente.

La fase 06 añade al módulo técnico un checklist de nueve inspecciones con resultado, comentario y foto opcional; no puede terminar el diagnóstico sin guardarlo. El portal del cliente muestra esos resultados y hallazgos generales. `App.vue` convierte el inicio de sesión en dos pasos: primero correo/contraseña y después el código enviado al correo, con reenvío limitado. El formulario de clientes puede solicitar la creación de acceso CLIENTE al registrar una persona.

El formulario de `OrdersModule.vue` captura kilometraje, gasolina, accesorios, desperfectos por casilla, detalle, trabajo solicitado, técnico, entrega estimada y fotografías. Permite seleccionar varias fotografías de ingreso y añadir más desde el detalle; cada evidencia se abre en una vista previa protegida por la API y aparece como miniatura en el PDF. Los trabajos adicionales se capturan en una lista con casillas de inclusión y las piezas tienen campos separados para cantidad, proveedor y la casilla **Entregar pieza retirada al cliente**. El apartado de cotización usa una tabla de renglones con altas y bajas: precarga piezas y trabajos extra, valida cantidad/precio y calcula subtotal, IVA y total en vivo. Cada pieza muestra una mano de obra calculada automáticamente al 15 %; una pieza del cliente muestra $0.00 como pieza cobrada, pero solicita su valor de referencia para calcular la instalación. En una orden `ASIGNADA`, el personal puede usar **Enviar a diagnóstico**; el técnico asignado termina después el diagnóstico para habilitar la cotización. El encabezado identifica la orden con `OR-...` y cada cotización con `OR-...-Vn`. El personal y el cliente pueden aprobar o rechazar la versión pendiente; **Entregar vehículo** solo se muestra cuando la cotización fue aprobada y registra entonces la hora real mediante `workshopFacade.orders.deliver`.

| 2026-12-03 | Flujo visual de diagnóstico, cotización versionada, aprobación/rechazo y mano de obra por pieza. | `OrdersModule.vue`, `TechnicianModule.vue`, `ClientPortalModule.vue`, `workshopFacade.js`, `api.js`. |
| 2026-12-03 | Añadido envío administrativo a diagnóstico y visualización de mano de obra automática al 15 %. | `OrdersModule.vue`. |
| 2026-12-03 | La API local usa el proxy de Vite bajo `/api`, conservando la misma ruta relativa que producción. | `vite.config.js`, `api.js`. |
