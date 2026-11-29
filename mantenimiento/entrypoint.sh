#!/usr/bin/env bash
# Arranque del contenedor de mantenimiento: guarda las variables para cron y deja crond en primer plano.
set -Eeuo pipefail

: "${DB_HOST:?Falta DB_HOST}" "${DB_NAME:?Falta DB_NAME}" "${DB_USER:?Falta DB_USER}" "${DB_PASSWORD:?Falta DB_PASSWORD}"

mkdir -p /run/omnimelody
# cron ejecuta los trabajos sin el entorno del contenedor; export -p deja cada valor correctamente entrecomillado.
export -p | grep -E ' (DB_[A-Z]+|BACKUP_DIR|RETENCION_[A-Z]+|MYSQL_ROOT_PASSWORD|TZ)=' > /run/omnimelody/entorno
chmod 600 /run/omnimelody/entorno

if [[ "${RESPALDO_AL_INICIAR:-no}" == "si" ]]; then
  /opt/omnimelody/backup.sh
fi

printf '%s level=INFO script=entrypoint evento=cron_iniciado zona=%s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "${TZ:-UTC}"
exec crond -n
