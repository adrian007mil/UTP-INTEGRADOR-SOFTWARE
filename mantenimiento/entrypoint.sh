#!/usr/bin/env bash
# Arranque del contenedor de mantenimiento: guarda las variables para cron y deja crond en primer plano.
set -Eeuo pipefail

: "${DB_HOST:?Falta DB_HOST}" "${DB_NAME:?Falta DB_NAME}" "${DB_USER:?Falta DB_USER}" "${DB_PASSWORD:?Falta DB_PASSWORD}"

mkdir -p /run/omnimelody
# cron ejecuta los trabajos sin el entorno del contenedor; export -p deja cada valor correctamente entrecomillado.
export -p | grep -E ' (DB_[A-Z]+|BACKUP_DIR|RETENCION_[A-Z]+|MYSQL_ROOT_PASSWORD|TZ)=' > /run/omnimelody/entorno
chmod 600 /run/omnimelody/entorno

ESPERA_BD_INTENTOS=30
ESPERA_BD_SEGUNDOS=2

log() {
  printf '%s level=%s script=entrypoint %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$1" "$2"
}

# En Railway la red privada (*.railway.internal) tarda unos segundos en resolver tras el arranque.
esperar_bd() {
  local intento
  for ((intento = 1; intento <= ESPERA_BD_INTENTOS; intento++)); do
    if MYSQL_PWD="$DB_PASSWORD" mysqladmin ping --host="$DB_HOST" --port="${DB_PORT:-3306}" --user="$DB_USER" --silent 2>/dev/null; then
      return 0
    fi
    sleep "$ESPERA_BD_SEGUNDOS"
  done
  return 1
}

if [[ "${RESPALDO_AL_INICIAR:-no}" == "si" ]]; then
  # Un fallo aquí no debe tumbar el contenedor: cron tiene que seguir corriendo para el respaldo de las 02:00, y
  # backup.sh ya deja el error en el log y en la bitácora.
  if esperar_bd; then
    /opt/omnimelody/backup.sh || log ERROR "evento=respaldo_inicial_fallido"
  else
    log ERROR "evento=bd_inalcanzable host=$DB_HOST intentos=$ESPERA_BD_INTENTOS"
  fi
fi

log INFO "evento=cron_iniciado zona=${TZ:-UTC}"
exec crond -n
