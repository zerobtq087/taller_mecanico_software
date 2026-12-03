# Fase 05 — Órdenes de reparación y cotización

## Objetivo y alcance

Esta fase completa el flujo operativo desde la recepción del vehículo hasta la cotización descargable. Reutiliza clientes, vehículos, talleres, usuarios, roles y almacenamiento de imágenes ya existentes. No se creó el rol **ASESOR**: `RECEPCIONISTA` y `SECRETARIO` realizan esas actividades; `GERENTE` además puede cancelar.

## Módulos y estado

| Módulo | Estado | Descripción |
|---|---|---|
| Órdenes | Terminado | Alta, consulta paginada, búsqueda por folio/cliente/placas, corrección previa al diagnóstico y folio `OR-año-id` único. |
| Recepción | Terminado | Registra kilometraje, gasolina, condición, pertenencias, varias fotos de evidencia, solicitud, tipo de servicio, prioridad, trabajos, piezas y fecha estimada. |
| Diagnóstico | Terminado | Asignación a mecánico activo, requisito de foto antes de iniciar y captura de fallas por el mecánico asignado. |
| Cotización | Terminado | Versiones inmutables ligadas al folio de orden (`OR-…-Vn`), con renglones, pieza y mano de obra, subtotal, IVA fijo del 16 %, decisión del cliente y PDF generado bajo demanda. |
| Auditoría | Terminado | Conserva apertura, corrección, fotos, asignación, transición, diagnóstico, cotización y cancelación con usuario, fecha y detalle. |
| Portal cliente | Terminado | El cliente consulta únicamente sus órdenes, descarga sus comprobantes/cotizaciones y aprueba o rechaza la versión pendiente. |
| Cancelación | Terminado | Solo `GERENTE`, con motivo obligatorio y sin borrar datos. |

## Flujo y reglas

`RECIBIDA → ASIGNADA → EN_DIAGNOSTICO → DIAGNOSTICADA → COTIZADA → APROBADA`; desde `COTIZADA` el cliente puede rechazar, dejando la orden en `RECHAZADA` para generar una nueva versión. Un `GERENTE` puede cancelar con motivo. Un vehículo no puede tener dos órdenes no canceladas. El folio se genera después de obtener el identificador de base de datos, por lo que sigue siendo único ante altas simultáneas. La corrección solo se permite en `RECIBIDA` o `ASIGNADA` y el VIN/cliente/vehículo original no se altera.

Decisiones: los PDF se generan en memoria y no se guardan; las fotos siguen el proveedor configurado (Cloudinary o disco local). Las órdenes anteriores se migran así: `ABIERTA→RECIBIDA`, `EN_REPARACION→DIAGNOSTICADA`, `LISTA→COTIZADA`, `CERRADA→CANCELADA`.

### Ajuste de recepción y entrega

La alta exige técnico activo, kilometraje, nivel de gasolina, fecha estimada y al menos una fotografía. Se pueden seleccionar varias fotografías y añadir más después; quedan como evidencia consultable y se muestran como miniaturas en el PDF. Captura de forma independiente gato, llanta de refacción, cinco tipos de desperfecto y su detalle, además de la descripción del trabajo. Los trabajos adicionales se manejan mediante una lista de inclusión y las piezas mediante una lista con proveedor, cantidad y la marca de devolución de pieza retirada. El color y correo se muestran desde vehículo/cliente; la fecha de entrada se toma del sistema. Desde una orden `ASIGNADA`, GERENTE, SECRETARIO o RECEPCIONISTA usa **Enviar a diagnóstico**; el técnico asignado registra y termina el diagnóstico. La cotización usa el mismo folio de la orden y añade versión: `OR-...-V1`, `OR-...-V2`. La mano de obra de cada pieza se calcula automáticamente al 15 % del precio o valor de referencia; una pieza del cliente vale $0.00 como pieza, pero usa su valor de referencia para calcular ese 15 %. **Entregar vehículo** confirma la entrega física, registra la fecha real una sola vez y deja auditoría; no se muestra ni se permite por API hasta que el cliente apruebe la cotización (`APROBADA`).

El PDF unificado usa fondo blanco, un color principal, encabezado de taller, folio y versión, recuadros de cliente/vehículo, recepción con miniaturas, servicio, tabla de cotización, notas de piezas, condiciones, importes, firmas y pie paginado. Si no existe cotización muestra **Cotización pendiente**; al crear una, el mismo PDF incorpora la versión vigente. La captura de cotización precarga piezas y trabajos extra: una pieza aportada por el cliente se muestra pero se conserva en $0.00; la mano de obra y las piezas del taller se cobran.

## Endpoints

| Método y ruta | Roles |
|---|---|
| `POST/GET /api/secretaria/ordenes`, `GET /{id}`, `PUT /{id}` | GERENTE, SECRETARIO, RECEPCIONISTA |
| `PATCH /{id}/asignar`, `PATCH /{id}/diagnostico`, `POST /{id}/fotos`, `POST /{id}/cotizaciones`, `PATCH /{id}/cotizaciones/aprobar`, `PATCH /{id}/cotizaciones/rechazar` | GERENTE, SECRETARIO, RECEPCIONISTA |
| `GET /{id}/historial`, comprobante y cotización PDF | GERENTE, SECRETARIO, RECEPCIONISTA |
| `PATCH /{id}/cancelar` | GERENTE |
| `/api/tecnico/ordenes/**` | MECANICO, limitado a órdenes asignadas |
| `PATCH /api/cliente/ordenes/{id}/cotizaciones/aprobar` y `/rechazar` | CLIENTE, limitado a su propia orden y a una cotización pendiente |
| `/api/cliente/ordenes/**` | CLIENTE, limitado a sus propios datos |

## Base de datos y evidencias

En una instalación existente ejecutar una vez `database/migrate_phase05_orders.sql`, después de respaldar la base. Las instalaciones nuevas ya incluyen las tablas en `database/schema.sql` y `database/tidb-cloud-schema.sql`. El diagrama actualizado se guarda en `.archify/ordenes-diagnostico-15pct-20261203-033000/ordenes-diagnostico-15pct.html`; los ejemplos están en `output/pdf/`.

## Validación

Se ejecutaron `mvn test` (24 pruebas) y `yarn build` correctamente. El PDF de ejemplo en `output/pdf/ejemplo-comprobante-recepcion.pdf` contiene pieza de taller, pieza aportada por cliente, mano de obra y trabajo extra; se revisó visualmente.
