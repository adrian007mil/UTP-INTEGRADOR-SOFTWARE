#!/usr/bin/env bash
# Funciones compartidas por los scripts de mantenimiento. Se carga con: . "$(dirname "$0")/comun.sh"
set -Eeuo pipefail

# cron arranca los trabajos con un entorno vacío: el entrypoint guarda aquí las variables del contenedor.
ENTORNO_CRON=/run/omnimelody/entorno
if [[ -f "$ENTORNO_CRON" ]]; then
  # shellcheck disable=SC1090
  . "$ENTORNO_CRON"
fi

: "${DB_HOST:?Falta DB_HOST}"
: "${DB_NAME:?Falta DB_NAME}"
: "${DB_USER:?Falta DB_USER}"
: "${DB_PASSWORD:?Falta DB_PASSWORD}"
DB_PORT="${DB_PORT:-3306}"
BACKUP_DIR="${BACKUP_DIR:-/backups}"
DIARIOS="$BACKUP_DIR/diarios"
SEMANALES="$BACKUP_DIR/semanales"
# La contraseña viaja por MYSQL_PWD y no por -p: así no aparece en la lista de procesos.
export MYSQL_PWD="$DB_PASSWORD"

# Log estructurado clave=valor, mismo criterio de niveles que la aplicación.
log() {
  local nivel="$1"; shift
  printf '%s level=%s script=%s %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$nivel" "$(basename "$0")" "$*"
}

mysql_app() {
  mysql --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" --default-character-set=utf8mb4 "$@"
}

ahora_ms() {
  date +%s%3N
}

# Deja constancia en registro_mantenimiento (origen CRON). Si la base no responde, queda al menos el log.
registrar() {
  local tarea="$1" resultado="$2" filas="$3" duracion="$4" detalle="${5:-}"
  detalle="$(printf '%s' "$detalle" | tr -d "'\\\\" | cut -c1-250)"
  mysql_app "$DB_NAME" -e "INSERT INTO registro_mantenimiento (tarea, origen, resultado, filas_afectadas, duracion_ms, detalle)
      VALUES ('$tarea', 'CRON', '$resultado', $filas, $duracion, NULLIF('$detalle', ''))" \
    || log ERROR "evento=bitacora_no_disponible tarea=$tarea"
}

ultimo_respaldo() {
  find "$DIARIOS" -maxdepth 1 -name '*.sql.gz' -printf '%T@ %p\n' 2>/dev/null | sort -rn | head -n1 | cut -d' ' -f2-
}
