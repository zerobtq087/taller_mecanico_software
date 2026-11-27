#!/usr/bin/env bash
set -euo pipefail

: "${TIDB_HOST:?Define TIDB_HOST}"
: "${TIDB_USER:?Define TIDB_USER con el prefijo de TiDB}"
: "${TIDB_PASSWORD:?Define TIDB_PASSWORD}"
: "${TIDB_DB_NAME:?Define TIDB_DB_NAME}"

TIDB_PORT="${TIDB_PORT:-4000}"
TIDB_SSL_CA="${TIDB_SSL_CA:-/etc/ssl/cert.pem}"
export MYSQL_PWD="$TIDB_PASSWORD"

mysql_args=(
  --connect-timeout=15
  --ssl-mode=VERIFY_IDENTITY
  --ssl-ca="$TIDB_SSL_CA"
  --host="$TIDB_HOST"
  --port="$TIDB_PORT"
  --user="$TIDB_USER"
  --database="$TIDB_DB_NAME"
)

mysql "${mysql_args[@]}" < database/tidb-cloud-schema.sql
mysql "${mysql_args[@]}" < database/sepomex_data.sql
mysql "${mysql_args[@]}" < database/vehicle_catalog/vehicle_catalog_seed.sql

unset MYSQL_PWD
echo "Esquema, códigos postales y catálogo de vehículos cargados en TiDB Cloud."
