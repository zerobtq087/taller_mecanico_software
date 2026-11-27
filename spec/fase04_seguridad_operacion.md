# SPEC: Fase 04 — Seguridad y operación por roles

Estado: en ejecución

## Objetivo

Endurecer la autenticación sin cambiar la apariencia del sistema y completar las
vistas operativas necesarias para gerencia, secretaría, técnicos y clientes.

## Incluido

- `REQ-001`: La sesión usa un JWE cifrado con AES-GCM, entregado en cookie
  `HttpOnly`; el navegador no conserva el token en `localStorage`.
- `REQ-002`: Las mutaciones con cookie requieren CSRF y un cambio de contraseña
  invalida las sesiones anteriores del usuario.
- `REQ-002A`: Cinco intentos fallidos de acceso por cuenta bloquean nuevos
  intentos durante 15 minutos, con memoria acotada y sin registrar contraseñas.
- `REQ-003`: GERENTE restablece contraseñas y administra todos los usuarios.
- `REQ-004`: SECRETARIO crea, consulta y modifica cuentas no gerenciales; no
  puede asignar, modificar ni restablecer cuentas con rol GERENTE.
- `REQ-005`: MECANICO consulta únicamente órdenes asignadas y registra o
  actualiza fallas mientras la orden no esté cerrada.
- `REQ-006`: CLIENTE consulta únicamente sus vehículos, órdenes y fallas mediante
  una relación explícita con su cuenta.
- `REQ-007`: GERENTE y SECRETARIO crean órdenes, asignan técnicos y vinculan una
  cuenta CLIENTE a un cliente existente.

## Reglas y decisiones

- `BR-001`: Nunca se generan usuarios, correos ni contraseñas de técnicos de
  ejemplo; se usan las altas protegidas existentes.
- `BR-002`: Una orden conserva cliente, vehículo y taller históricos incluso si
  después cambia el dueño del vehículo.
- `BR-003`: Las órdenes cerradas son inmutables para técnicos; el estado y las
  fallas se auditan por sus fechas y autor.
- `BR-004`: No existen credenciales administrativas predeterminadas. El alta
  inicial exige variables `ADMIN_INITIAL_*` completas y contraseña de al menos
  12 caracteres.
- `DEC-001`: Se conserva Spring Boot, Vue, Vuetify, MySQL, REST y la cadena
  controller → facade → service → repository.
- `DEC-002`: Se agrega JWE directo A256GCM con una clave derivada de
  `JWT_SECRET`, que debe tener al menos 32 caracteres. La cookie de sesión se
  configura segura mediante propiedad de entorno para producción.
- `DEC-003`: La interfaz conserva paleta, componentes y estructura; los módulos
  nuevos usan los mismos estilos y navegación lateral.

## Aceptación

- `AC-001`: Dado un login correcto, cuando el navegador inspecciona el
  almacenamiento local, entonces no encuentra token de sesión y recibe cookie
  `HttpOnly`.
- `AC-002`: Dado un cambio de contraseña, cuando se reutiliza una sesión previa,
  entonces la API la rechaza.
- `AC-003`: Dado un secretario, cuando administra usuarios, entonces no puede
  afectar una cuenta GERENTE ni otorgar ese rol.
- `AC-004`: Dado un técnico, cuando entra al sistema, entonces solo observa sus
  órdenes asignadas y puede registrar fallas de órdenes abiertas.
- `AC-005`: Dado un cliente autenticado, cuando consulta su portal, entonces solo
  recibe vehículos y fallas pertenecientes a su propio cliente.

## Fuera de alcance

- Correo SMTP real, pagos, inventario, refacciones, agenda y despliegues.
- Actualizaciones mayores de dependencias sin una vulnerabilidad confirmada.
- Migraciones destructivas o generación de cuentas con credenciales conocidas.
