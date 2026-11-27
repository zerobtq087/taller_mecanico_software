# Rendimiento: Render Free, Vercel y TiDB Starter

## Objetivo y límite

La meta operativa es evaluar 50–60 usuarios concurrentes y explorar 100. No es una garantía: 0.1 CPU, 512 MB, la latencia de TiDB y los datos reales determinan el resultado. Se requiere medir p95, tasa de errores, CPU y memoria con el mismo usuario de prueba en cada corrida.

## Cambios aplicados

| Área | Cambio | Impacto esperado / límite |
| --- | --- | --- |
| Contraseñas | BCrypt pasa de costo 12 a 10. | Menor CPU por login; los hashes existentes conservan su costo 12. Tras desplegar, cambia la contraseña del administrador y usuarios de prueba para regenerarlos a costo 10. No hay rehash automático. |
| Hilos HTTP | `spring.threads.virtual.enabled=true`; conexiones Tomcat limitadas a 200, cola 50 y timeout de 10 s. | Las esperas por red/TiDB no ocupan hilos de plataforma; no aumenta la capacidad de TiDB ni de 0.1 CPU. |
| Hikari | Máximo 4 conexiones, mínimo 0, conexión 10 s, validación 3 s, idle 60 s y vida máxima 14 min. | Evita agotar TiDB y libera memoria/conexiones inactivas; puede crear cola bajo escrituras intensivas. |
| Catálogos | Caffeine local: SEPOMEX por CP (máx. 2,000, TTL 6 h); marcas/modelos/versiones y estatus con tamaños/TTL acotados. | Reduce consultas repetidas sin cargar la tabla SEPOMEX completa. El catálogo de estatus se invalida en alta, edición o cancelación. |
| Listado de clientes | Se agrupan visitas y conteos de vehículos por página. | Elimina consultas N+1 de la tabla paginada. |
| Respuestas | No se habilita compresión JSON. | Decisión explícita: con 0.1 CPU no se gastará CPU en comprimir respuestas pequeñas. |
| JVM | Se conserva G1 y los límites de memoria existentes. | SerialGC y CDS no se activan sin medición: podrían empeorar pausas o no reducir el arranque de ~145 s de forma útil. |
| Sesiones | No se cachea `session_version`. | Logout/deshabilitación/cambio de contraseña siguen revocando de inmediato; se evita una ventana de hasta 30 s. |
| Frontend | Assets con hash se sirven inmutables un año; HTML queda en `no-cache`. | Menos tráfico estático sin impedir despliegues nuevos. |

Los catálogos vehiculares ya limitan búsquedas (25 marcas y 40 modelos/versiones), y el selector de transferencia limita resultados a 20. No se cachean usuarios, clientes ni autorizaciones.

## JMeter

El plan [`tests/jmeter/carga-nube.jmx`](../tests/jmeter/carga-nube.jmx) hace primero `GET /health`, conserva cookies, inicia sesión una vez por hilo y repite clientes paginados, talleres y catálogos, con pausas aleatorias de 2–5 s. Requiere proporcionar credenciales temporales fuera del repositorio.

```bash
# Local: 50 usuarios, ramp-up de 60 s.
jmeter -n -t tests/jmeter/carga-nube.jmx -Jhost=localhost -Jport=8080 -Jprotocol=http \
  -Jusers=50 -Jrampup=60 -Jduration=300 -Jemail='prueba@ejemplo.test' -Jpassword='temporal' \
  -l /tmp/taller-50.jtl -e -o /tmp/taller-50-html

# Nube: 60 usuarios, ramp-up de 60 s.
jmeter -n -t tests/jmeter/carga-nube.jmx -Jhost=taller-ut.vercel.app -Jport=443 -Jprotocol=https \
  -Jusers=60 -Jrampup=60 -Jduration=300 -Jemail='prueba@ejemplo.test' -Jpassword='temporal' \
  -l /tmp/taller-60.jtl -e -o /tmp/taller-60-html

# Exploración: 100 usuarios. Si se omite -Jrampup, el plan calcula 120 s.
jmeter -n -t tests/jmeter/carga-nube.jmx -Jhost=taller-ut.vercel.app -Jport=443 -Jprotocol=https \
  -Jusers=100 -Jduration=300 -Jemail='prueba@ejemplo.test' -Jpassword='temporal' \
  -l /tmp/taller-100.jtl -e -o /tmp/taller-100-html
```

No ejecutar la prueba contra producción sin permiso y ventana de mantenimiento. Antes de comparar, anota el commit, tamaño de TiDB, región, usuarios, ramp-up, duración, p95, errores y uso de CPU/memoria de Render. Detén la prueba si hay errores sostenidos o saturación.
