# Despliegue gratuito: Vercel, Render, TiDB y Cloudinary

Esta guía publica el frontend en Vercel, la API Docker en Render, los datos en TiDB Cloud Starter y las fotografías en Cloudinary. Mantiene el uso local de Docker y no requiere guardar secretos en Git.

## 1. Antes de comenzar

Necesitas una cuenta gratuita en [TiDB Cloud](https://tidbcloud.com/), [Render](https://render.com/), [Vercel](https://vercel.com/) y [Cloudinary](https://cloudinary.com/). Conecta cada plataforma con el repositorio de GitHub. Nunca subas archivos `.env` ni pegues claves en commits.

El orden correcto es: **TiDB → Cloudinary → Render → Vercel**.

## 2. Crear y cargar TiDB Cloud Starter

1. Crea un clúster **Starter** y, en **Connect**, selecciona conexión pública.
2. Copia el host, usuario completo con prefijo, contraseña y el puerto `4000`. Crea una base vacía, por ejemplo `taller_db`.
3. En tu computadora instala un cliente MySQL y ejecuta, desde la raíz del repositorio:

```bash
export TIDB_HOST='gateway01.region.prod.aws.tidbcloud.com'
export TIDB_USER='prefijo.root'
export TIDB_PASSWORD='<contraseña creada en TiDB>'
export TIDB_DB_NAME='taller_db'
export TIDB_SSL_CA='/etc/ssl/cert.pem'
chmod +x database/import-tidb-cloud.sh
./database/import-tidb-cloud.sh
```

El script carga `database/tidb-cloud-schema.sql`, `database/sepomex_data.sql` y `database/vehicle_catalog/vehicle_catalog_seed.sql`. Está destinado a una base **nueva**; no ejecuta procedimientos almacenados ni migraciones de instalaciones anteriores. TiDB Starter exige TLS y usuarios con prefijo; usa los valores exactos del diálogo **Connect** de TiDB.

## 3. Crear Cloudinary

1. Regístrate en el plan Free y abre **Settings → API Keys**.
2. Copia la variable de entorno con este formato: `cloudinary://API_KEY:API_SECRET@CLOUD_NAME`.
3. Guárdala únicamente en Render como `CLOUDINARY_URL`.

Cloudinary Free admite imágenes de hasta 10 MB. La API guarda `secure_url` en `customers.photo_path` o `workshops.photo_path`; no almacena binarios en TiDB. Si `CLOUDINARY_URL` no existe, el proyecto local usa `UPLOAD_DIR` como antes.

## 4. Publicar el backend Docker en Render

1. En Render elige **New → Blueprint** y selecciona el repositorio. Detectará `render.yaml`; confirma el servicio Docker.
2. En **Environment**, agrega estas variables. Usa valores reales solo en Render:

| Variable | Ejemplo seguro/ficticio |
| --- | --- |
| `DB_URL` | `jdbc:mysql://HOST_TIDB:4000/taller_db?sslMode=VERIFY_IDENTITY&tlsVersions=TLSv1.2,TLSv1.3&serverTimezone=UTC` |
| `DB_USERNAME` | `prefijo.root` |
| `DB_PASSWORD` | `valor-secreto-de-tidb` |
| `JWT_SECRET` | cadena aleatoria de al menos 32 bytes |
| `CORS_ALLOWED_ORIGINS` | `https://mi-taller.vercel.app` |
| `AUTH_COOKIE_SECURE` | `true` |
| `ADMIN_INITIAL_ENABLED` | `true` solo en el primer despliegue |
| `ADMIN_INITIAL_NAME`, `ADMIN_INITIAL_EMAIL`, `ADMIN_INITIAL_PASSWORD` | datos iniciales privados; contraseña fuerte de 12+ caracteres |
| `CLOUDINARY_URL` | `cloudinary://API_KEY:API_SECRET@CLOUD_NAME` |
| `JPA_DDL_AUTO` | `validate` |
| `DB_POOL_MAX_SIZE`, `DB_POOL_MIN_IDLE` | `4`, `0` |
| `DB_CONNECTION_TIMEOUT_MS`, `DB_VALIDATION_TIMEOUT_MS` | `10000`, `3000` |

3. Render suministra `PORT`; la aplicación usa `8080` solo cuando no existe. Configura Health Check Path como `/health` y espera `{"status":"UP"}`. No publiques `DB_URL`, `JWT_SECRET`, contraseñas ni `CLOUDINARY_URL` como variables visibles en Vercel.
4. Copia la URL HTTPS de Render, por ejemplo `https://taller-api.onrender.com`.

El Dockerfile limita el heap para dejar margen dentro de los 512 MB del plan Free. Render puede detener servicios gratuitos inactivos; el primer acceso posterior puede tardar.

## 5. Publicar el frontend en Vercel

1. En Vercel importa el repositorio y establece **Root Directory** en `frontend`.
2. Antes de desplegar, agrega estas variables de Production y Preview:

| Variable | Valor |
| --- | --- |
| `VITE_API_URL` | `/api` |

3. Despliega. `frontend/vercel.json` reenvía `/api/**` a Render sin cambiar la URL del navegador y envía cualquier ruta de Vue a `index.html` al recargar. Así la cookie `SameSite=Strict` y el token CSRF siguen asociados al dominio de Vercel. No se requiere exponer una URL de API en `VITE_API_URL`: el frontend usa `/api`.
4. Copia la URL de Vercel y vuelve a Render para actualizar `CORS_ALLOWED_ORIGINS` con esa URL exacta. Redepliega Render después.

## 6. Verificar fotos de 10 MB

Vercel documenta límites de 4.5 MB para cuerpos procesados por Functions, pero la configuración actual usa un **rewrite externo**, no una Function. Vercel no documenta una garantía de tamaño para este caso. Tras desplegar, inicia sesión y carga una foto de prueba de entre 9 y 10 MB desde las pantallas de cliente y taller.

Si Vercel devuelve `413` o no reenvía la foto, **no reduzcas el límite ni expongas `CLOUDINARY_URL` al navegador**. La alternativa propuesta es carga directa firmada a Cloudinary: el backend entrega una firma temporal y el navegador sube el archivo a Cloudinary, luego envía a `/api` solo la URL y el `public_id`. Esa alternativa requiere una autorización adicional porque cambia el trayecto de carga, aunque no cambia la interfaz.

## 7. Seguir trabajando localmente

No se modifica el flujo local:

```bash
cp .env.example .env
# Completa los secretos locales; deja CLOUDINARY_URL sin definir para usar disco.
docker compose --env-file .env up -d
cd backend && mvn spring-boot:run
cd frontend && yarn install && yarn dev
```

Para el conjunto Docker de producción local, conserva `docker compose -f docker-compose.prod.yml --env-file .env up -d --build`. Sus fotos usan el volumen `backend_uploads` mientras `CLOUDINARY_URL` esté ausente.
