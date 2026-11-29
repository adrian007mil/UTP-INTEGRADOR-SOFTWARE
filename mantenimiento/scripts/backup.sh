#!/usr/bin/env bash
# Respaldo completo de la base: datos, procedimientos, eventos y triggers, comprimido y con checksum.
# Rotación: conserva los RETENCION_DIARIA más recientes y, los domingos, una copia semanal (RETENCION_SEMANAL).
# Uso: backup.sh            (lo ejecuta cron todos los días a las 02:00, hora de Lima)
. "$(dirname "$0")/comun.sh"

TAREA=respaldo-bd
RETENCION_DIARIA="${RETENCION_DIARIA:-7}"
RETENCION_SEMANAL="${RETENCION_SEMANAL:-4}"
DOMINGO=7
inicio=$(ahora_ms)
archivo="$DIARIOS/${DB_NAME}_$(date +%Y%m%d_%H%M%S).sql.gz"
parcial="$archivo.parcial"

fallo() {
  local codigo=$?
  rm -f "$parcial"
  log ERROR "evento=respaldo_fallido codigo=$codigo linea=${BASH_LINENO[0]}"
  registrar "$TAREA" ERROR 0 $(( $(ahora_ms) - inicio )) "Respaldo fallido (código $codigo)"
  exit "$codigo"
}
trap fallo ERR

rotar() {
  local carpeta="$1" conservar="$2"
  find "$carpeta" -maxdepth 1 -name '*.sql.gz' -printf '%T@ %p\n' | sort -rn | tail -n +"$((conservar + 1))" | cut -d' ' -f2- |
    while read -r viejo; do
      rm -f "$viejo" "$viejo.sha256"
      log INFO "evento=respaldo_eliminado archivo=$(basename "$viejo")"
    done
}

mkdir -p "$DIARIOS" "$SEMANALES"
log INFO "evento=respaldo_iniciado base=$DB_NAME destino=$archivo"

# --single-transaction: copia consistente sin bloquear la tienda (InnoDB).
# --no-tablespaces: evita exigir el privilegio PROCESS, que el usuario de la aplicación no tiene.
mysqldump --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" \
  --single-transaction --quick --routines --events --triggers --no-tablespaces --set-gtid-purged=OFF \
  --default-character-set=utf8mb4 "$DB_NAME" | gzip -9 > "$parcial"

gzip -t "$parcial"
mv "$parcial" "$archivo"
(cd "$DIARIOS" && sha256sum "$(basename "$archivo")" > "$(basename "$archivo").sha256")

if [[ "$(date +%u)" == "$DOMINGO" ]]; then
  cp "$archivo" "$archivo.sha256" "$SEMANALES/"
  log INFO "evento=copia_semanal archivo=$(basename "$archivo")"
fi
rotar "$DIARIOS" "$RETENCION_DIARIA"
rotar "$SEMANALES" "$RETENCION_SEMANAL"

tamano=$(stat -c %s "$archivo")
duracion=$(( $(ahora_ms) - inicio ))
log INFO "evento=respaldo_completado archivo=$(basename "$archivo") bytes=$tamano duracionMs=$duracion"
registrar "$TAREA" OK 0 "$duracion" "$(basename "$archivo") ($tamano bytes)"
