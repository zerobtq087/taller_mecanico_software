# Correcciones del reporte OWASP ZAP

**Fuente analizada:** reporte local de OWASP ZAP del 8 de noviembre de 2026 contra `http://localhost:5173`.

El escaneo apuntó al servidor de desarrollo de Vite, no al backend Spring Boot ni a un servidor de producción. Por ello, los nueve tipos de alerta del reporte son artefactos de Vite o de la prueba local; no existe una respuesta de Spring Boot analizada directamente por ZAP. Aun así, se aplicaron controles preventivos a la API para que el despliegue de backend no repita esa clase de omisiones.

## Controles aplicados a código o configuración propia

| Control | Riesgo relacionado | Evidencia y tratamiento |
| --- | --- | --- |
| Cabeceras de seguridad en respuestas de API | Medio/Bajo | Se agregó una CSP restrictiva, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` y `Referrer-Policy: no-referrer` en `SecurityConfig`. Esta corrección protege las respuestas servidas por Spring Boot. |
| Mensaje 500 público | Bajo | El backend ahora devuelve `Ocurrió un error interno del servidor.` para excepciones no controladas; el detalle permanece solo en los logs. |

## Alertas atribuibles a Vite o al escaneo local

| Alerta | Riesgo ZAP | Motivo | Acción |
| --- | --- | --- | --- |
| Ruta transversal | Alto (confianza baja) | ZAP marcó una ruta interna preempaquetada de Vite con un parámetro de módulo codificado. No corresponde a una ruta del backend ni a acceso a archivos de la aplicación. | No aplica al código. Revalidar contra el artefacto de producción. |
| CSP no configurada | Medio | La respuesta analizada fue servida por Vite en el puerto 5173, no por Spring Boot. | No se modifica Vite; el servidor que publique los archivos estáticos debe enviar CSP. La API ya la incluye. |
| Falta de cabecera anti-clickjacking | Medio | Vite respondió el HTML de desarrollo sin esas cabeceras. | No se modifica Vite; configurar el servidor de producción. La API usa `X-Frame-Options: DENY`. |
| Falta `X-Content-Type-Options` | Bajo | Igual que las cabeceras anteriores: respuesta del servidor Vite. | No se modifica Vite; configurar el servidor de producción. La API usa `nosniff`. |
| Divulgación de error de aplicación | Bajo | El overlay de Vite incluyó rutas locales al fallar una importación anterior de Bootstrap. | La importación problemática no existe en el código actual y `npm run build` es correcto. No publicar Vite como servidor productivo. |
| Aplicación web moderna | Informativo | Detección de framework y módulos de Vite. | Informativo; no requiere cambio. |
| Cabecera `Content-Type` perdida | Informativo | Asociada a una respuesta de desarrollo/error de Vite. | Resuelto indirectamente al no reproducirse el error; verificar en un build publicado. |
| Información sensible en URL | Informativo | ZAP probó un parámetro llamado `token`; no representa un token generado por la aplicación. | No aplica; el frontend no incorpora credenciales en URLs de navegación. |
| Comentarios sospechosos en dependencias | Informativo | Comentarios del cliente de Vite y módulos de terceros entregados para HMR. | No aplica al código propio; no publicar Vite como servidor productivo. |

## Verificación

| Comprobación | Resultado |
| --- | --- |
| `npm run build` en `frontend/` | Correcto: 570 módulos transformados sin el error de Vite. |
| `mvn test` en `backend/` | No completó: la JVM no permite a Mockito adjuntar su agente Byte Buddy. Los fuentes y pruebas sí compilaron; se requiere una JVM que permita el agente para ejecutar la suite. |
| Cabeceras de API | Confirmadas en una instancia temporal: CSP, `X-Frame-Options`, `X-Content-Type-Options` y `Referrer-Policy` están presentes en la respuesta protegida. |

## Limitación

Las cabeceras del frontend se deben comprobar en el servidor real que distribuya el resultado de `npm run build`. Vite es únicamente una herramienta de desarrollo y sus respuestas no son representativas del despliegue final.
