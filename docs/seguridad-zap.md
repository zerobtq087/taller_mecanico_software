# Correcciones OWASP ZAP — despliegue Vercel/Render

Reporte revisado: `2026-11-27-ZAP-Report-.pdf`, sobre la URL pública del taller. La clasificación se basa en el código y configuración del repositorio; el análisis no reproduce ataques contra producción.

| Alerta ZAP | Riesgo | Conclusión y evidencia | Acción |
| --- | --- | --- | --- |
| Inyección SQL en `POST /api/auth/login` | Alto | Falso positivo. `LoginRequest` valida el correo y `AuthService` usa `AuthenticationManager`; las búsquedas de `UserRepository` son métodos Spring Data parametrizados. No hay concatenación de SQL. `LoginAttemptService` limita cinco fallos por 15 min. | No se cambió la consulta. Se documenta la evidencia. |
| CSP ausente en estáticos | Medio | Real en el despliegue previo de Vercel. | `frontend/vercel.json` entrega CSP para documentos y assets, compatible con Vuetify, MDI, previsualización `blob:` y Cloudinary. |
| Anti-clickjacking ausente | Medio | Real en estáticos del despliegue previo. | CSP `frame-ancestors 'none'` y `X-Frame-Options: DENY`. |
| Configuración Cross-Domain | Medio | No es una debilidad de la API: el origen `*` observado corresponde a archivos estáticos públicos que entrega Vercel. La API mantiene una lista explícita de orígenes y credenciales. | Sin cambiar CORS de Vercel; los assets públicos son deliberadamente accesibles. |
| `XSRF-TOKEN` sin HttpOnly | Bajo | Por diseño. Vue debe leer la cookie con `document.cookie` para enviar `X-XSRF-TOKEN`; hacerla HttpOnly rompería CSRF. La cookie de sesión sí es HttpOnly. | Se conserva sin HttpOnly; se añaden `SameSite=Strict`, `Path=/` y `Secure` cuando `AUTH_COOKIE_SECURE=true`. |
| `XSRF-TOKEN` sin SameSite | Bajo | Real. | Corregido en `SecurityConfig` con `SameSite=Strict`; no se usa `Path=/api` porque Vue vive en `/`. |
| `X-Content-Type-Options` ausente | Bajo | Real en estáticos del despliegue previo. | `nosniff` configurado en Vercel. |
| Directivas de caché | Informativo | Los documentos HTML no deben quedar inmutables; los assets de Vite incluyen hash. | `index.html` y rutas SPA usan `no-cache`; `/assets/*` usa `public, max-age=31536000, immutable`. |
| Aplicación web moderna / información de caché | Informativo | Hallazgos descriptivos, no vulnerabilidades por sí mismos. | Sin cambio adicional. |
| Respuestas 5xx por solicitud malformada | Bajo | Real: una solicitud sin cuerpo o con tipo inválido podía caer en manejo genérico según la ruta. | `RestExceptionHandler` devuelve 400 para JSON/cuerpo ilegible y 415 para `Content-Type` no soportado. Las pruebas cubren ambos casos en login. |

## Cabeceras entregadas por Vercel

`Content-Security-Policy` restringe por defecto al mismo origen, permite estilos inline exigidos por Vuetify, imágenes locales, `data:`, `blob:` y `https://res.cloudinary.com`, además de fuentes locales/`data:`. También se entregan `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` y `Referrer-Policy: no-referrer`.

## Verificación pendiente en la nube

Después del despliegue se debe abrir inicio de sesión, navegación y previsualización/carga de fotografía en el dominio Vercel; luego repetir ZAP. La compilación local valida la sintaxis, pero no puede confirmar cabeceras ya publicadas hasta que Vercel despliegue el commit.
