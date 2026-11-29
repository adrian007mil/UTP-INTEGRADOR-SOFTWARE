#!/usr/bin/env bash
# Prueba de restauración: un respaldo solo vale si se puede restaurar. Restaura el último respaldo en una base
# temporal, compara el conteo de filas de las tablas principales con la base real y borra la base temporal.
# Usa la cuenta root (MYSQL_ROOT_PASSWORD) porque crear y borrar bases está fuera de los permisos de la aplicación.
# Uso: verificar-respaldo.sh   (cron: domingos 04:30, hora de Lima)
. "$(dirname "$0")/comun.sh"

: "${MYSQL_ROOT_PASSWORD:?Falta MYSQL_ROOT_PASSWORD para crear la base temporal}"
TAREA=verificar-respaldo
TEMPORAL="${DB_NAME}_verificacion"
TABLAS_CLAVE=(usuario producto inventario pedido detalle_pedido pago comprobante)
inicio=$(ahora_ms)

mysql_root() {
  MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --host="$DB_HOST" --port="$DB_PORT" --user=root -N "$@"
}

limpiar() {
  mysql_root -e "DROP DATABASE IF EXISTS \`$TEMPORAL\`" || true
}

fallo() {
  local motivo="$1"
  log ERROR "evento=verificacion_fallida motivo=\"$motivo\""
  registrar "$TAREA" ERROR 0 $(( $(ahora_ms) - inicio )) "$motivo"
  limpiar
  exit 1
}
trap 'fallo "Error inesperado en la línea $LINENO"' ERR

respaldo="$(ultimo_respaldo)"
[[ -n "$respaldo" ]] || fallo "No hay respaldos en $DIARIOS"
(cd "$DIARIOS" && sha256sum -c --quiet "$(basename "$respaldo").sha256") || fallo "Checksum inválido: $(basename "$respaldo")"

log INFO "evento=verificacion_iniciada archivo=$(basename "$respaldo")"
limpiar
mysql_root -e "CREATE DATABASE \`$TEMPORAL\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"
gunzip -c "$respaldo" | MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --host="$DB_HOST" --port="$DB_PORT" --user=root "$TEMPORAL"

# El respaldo es de hace horas: la base real puede tener más filas, nunca menos.
diferencias=0
for tabla in "${TABLAS_CLAVE[@]}"; do
  en_respaldo=$(mysql_root -e "SELECT COUNT(*) FROM \`$TEMPORAL\`.$tabla")
  en_vivo=$(mysql_root -e "SELECT COUNT(*) FROM \`$DB_NAME\`.$tabla")
  if (( en_respaldo > en_vivo )) || (( en_respaldo == 0 && en_vivo > 0 )); then
    log WARN "evento=conteo_inconsistente tabla=$tabla respaldo=$en_respaldo vivo=$en_vivo"
    diferencias=$((diferencias + 1))
  else
    log INFO "evento=tabla_verificada tabla=$tabla respaldo=$en_respaldo vivo=$en_vivo"
  fi
done
migraciones=$(mysql_root -e "SELECT COUNT(*) FROM \`$TEMPORAL\`.flyway_schema_history WHERE success = 1")
limpiar
trap - ERR

(( diferencias == 0 )) || fallo "$diferencias tablas con conteos inconsistentes en $(basename "$respaldo")"
duracion=$(( $(ahora_ms) - inicio ))
log INFO "evento=verificacion_completada archivo=$(basename "$respaldo") tablas=${#TABLAS_CLAVE[@]} migraciones=$migraciones duracionMs=$duracion"
registrar "$TAREA" OK "${#TABLAS_CLAVE[@]}" "$duracion" "$(basename "$respaldo") restaurable; $migraciones migraciones"
