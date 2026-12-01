# Fase 05 — Órdenes de reparación y cotización

## Objetivo y alcance

Esta fase completa el flujo operativo desde la recepción del vehículo hasta la cotización descargable. Reutiliza clientes, vehículos, talleres, usuarios, roles y almacenamiento de imágenes ya existentes. No se creó el rol **ASESOR**: `RECEPCIONISTA` y `SECRETARIO` realizan esas actividades; `GERENTE` además puede cancelar.

## Módulos y estado

| Módulo | Estado | Descripción |
|---|---|---|
| Órdenes | Terminado | Alta, consulta paginada, búsqueda por folio/cliente/placas, corrección previa al diagnóstico y folio `OR-año-id` único. |
| Recepción | Terminado | Registra kilometraje, gasolina, condición, pertenencias, fotos, solicitud, tipo de servicio, prioridad, trabajos, piezas y fecha estimada. |
| Diagnóstico | Terminado | Asignación a mecánico activo, requisito de foto antes de iniciar y captura de fallas por el mecánico asignado. |
| Cotización | Terminado | Versiones inmutables con conceptos, subtotal, IVA fijo del 16 %, total y PDF generado bajo demanda. |
| Auditoría | Terminado | Conserva apertura, corrección, fotos, asignación, transición, diagnóstico, cotización y cancelación con usuario, fecha y detalle. |
| Portal cliente | Terminado | El cliente consulta únicamente sus órdenes y descarga sus comprobantes/cotizaciones. |
| Cancelación | Terminado | Solo `GERENTE`, con motivo obligatorio y sin borrar datos. |

## Flujo y reglas

`RECIBIDA → ASIGNADA → EN_DIAGNOSTICO → DIAGNOSTICADA → COTIZADA`; un `GERENTE` puede llevar cualquier orden a `CANCELADA`. Un vehículo no puede tener dos órdenes no canceladas. El folio se genera después de obtener el identificador de base de datos, por lo que sigue siendo único ante altas simultáneas. La corrección solo se permite en `RECIBIDA` o `ASIGNADA` y el VIN/cliente/vehículo original no se altera.

Decisiones: los PDF se generan en memoria y no se guardan; las fotos siguen el proveedor configurado (Cloudinary o disco local). Las órdenes anteriores se migran así: `ABIERTA→RECIBIDA`, `EN_REPARACION→DIAGNOSTICADA`, `LISTA→COTIZADA`, `CERRADA→CANCELADA`.

## Endpoints

| Método y ruta | Roles |
|---|---|
| `POST/GET /api/secretaria/ordenes`, `GET /{id}`, `PUT /{id}` | GERENTE, SECRETARIO, RECEPCIONISTA |
| `PATCH /{id}/asignar`, `PATCH /{id}/diagnostico`, `POST /{id}/fotos`, `POST /{id}/cotizaciones` | GERENTE, SECRETARIO, RECEPCIONISTA |
| `GET /{id}/historial`, comprobante y cotización PDF | GERENTE, SECRETARIO, RECEPCIONISTA |
| `PATCH /{id}/cancelar` | GERENTE |
| `/api/tecnico/ordenes/**` | MECANICO, limitado a órdenes asignadas |
| `/api/cliente/ordenes/**` | CLIENTE, limitado a sus propios datos |

## Base de datos y evidencias

En una instalación existente ejecutar una vez `database/migrate_phase05_orders.sql`, después de respaldar la base. Las instalaciones nuevas ya incluyen las tablas en `database/schema.sql` y `database/tidb-cloud-schema.sql`. El diagrama navegable está en `.archify/phase05-ordenes/ordenes-cotizacion.html`; los ejemplos están en `output/pdf/`.

## Validación

Se ejecutaron `mvn test` (21 pruebas correctas) y `yarn build` (correcto). El build de Vite conserva únicamente su aviso informativo de tamaño de bundle.
