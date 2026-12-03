# Fase 06 — Diagnóstico, cotización y verificación

## Alcance entregado

El mecánico completa un checklist persistente por orden: frenos, bolsas de aire, aceite y líquidos, luces, llantas y rotación, filtro de aire, batería, suspensión y otros. Cada punto conserva resultado (`BIEN`, `REQUIERE_ATENCION` o `URGENTE`), comentario, fotografía opcional y fecha. El diagnóstico no puede terminar hasta guardar los nueve puntos y los hallazgos generales.

Los hallazgos que requieren atención se precargan como trabajos extra para la cotización. Las cotizaciones conservan el folio de la orden y una versión (`OR-aaaa-xxxxxx-Vn`), sin borrar versiones previas. Cada versión guarda estado, responsable, fecha, motivo de rechazo y canal de respuesta (`PORTAL` o `PRESENCIAL`). El cliente solo consulta sus propias órdenes, checklist y cotizaciones, y puede aprobar o rechazar la vigente.

## Cuenta y notificaciones

Al registrar un cliente se puede marcar **Crear acceso al portal**. Se crea una cuenta `CLIENTE` con contraseña temporal y se envía al correo registrado; si ya existe ese correo, se conserva el flujo seguro de vincular una cuenta existente. Todo acceso requiere verificación de seis dígitos enviada por correo, vigente por diez minutos, de un solo uso, con cinco intentos y tres reenvíos. Los errores cuentan para el bloqueo temporal de inicio de sesión.

Mailpit se levanta con `docker compose up -d` y expone su buzón en `http://localhost:8025`. La creación de orden, cada cotización, su respuesta y la creación de cuenta notifican al cliente. Un fallo SMTP se registra sin revertir la operación. Los adjuntos contienen el comprobante con checklist y la cotización cuando existe.

## Decisiones documentadas

- El canal de una respuesta registrada desde el taller se guarda como `PRESENCIAL`; la respuesta desde el portal es `PORTAL`. La captura telefónica se reserva para un endpoint administrativo posterior, sin inventar una pantalla no solicitada.
- Las fotos del checklist se preservan como evidencia y se exponen desde la orden; el PDF incluye los resultados del checklist y hallazgos generales para evitar ampliar innecesariamente el documento.
- La contraseña temporal se comunica solo por el SMTP configurado para desarrollo; antes de producción debe sustituirse por un proveedor real y una política de cambio obligatorio.

## Validación

1. Levantar MySQL y Mailpit: `docker compose --env-file .env up -d`.
2. Abrir Mailpit, registrar una orden con fotos y revisar el correo de recepción.
3. Como mecánico: iniciar diagnóstico, guardar los nueve renglones y terminarlo.
4. Generar V1, rechazarla, generar V2 y aprobarla con una cuenta CLIENTE.
5. Consultar Mailpit para confirmar los PDF adjuntos y entrar usando el código de seis dígitos.

El diagrama navegable de esta fase está en `.archify/fase06-diagnostico-cotizacion-2fa/`.
