#!/usr/bin/env bash
# Restaura un respaldo sobre la base indicada. Es destructivo: reemplaza las tablas existentes.
# Antes de tocar la base de producción toma un respaldo de seguridad, para poder deshacer la restauración.
#
# Uso: restore.sh <archivo.sql.gz | ultimo> --confirmar [--base NOMBRE]
#   ultimo       usa el respaldo diario más reciente
#   --confirmar  obligatorio: sin él solo muestra lo que haría
#   --base       restaura en otra base (por defecto DB_NAME); debe existir y el usuario necesita permisos sobre ella
. "$(dirname "$0")/comun.sh"

uso() {
  sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'
  exit 2
}

[[ $# -ge 1 ]] || uso
origen="$1"; shift
confirmado=no
destino="$DB_NAME"
while [[ $# -gt 0 ]]; do
  case "$1" in
    --confirmar) confirmado=si ;;
    --base) destino="${2:?Falta el nombre de la base}"; shift ;;
    *) uso ;;
  esac
  shift
done

[[ "$origen" == "ultimo" ]] && origen="$(ultimo_respaldo)"
[[ -f "$origen" ]] || { log ERROR "evento=respaldo_no_encontrado archivo=${origen:-ninguno}"; exit 1; }

if [[ -f "$origen.sha256" ]]; then
  (cd "$(dirname "$origen")" && sha256sum -c --quiet "$(basename "$origen").sha256") \
    || { log ERROR "evento=checksum_invalido archivo=$origen"; exit 1; }
else
  log WARN "evento=sin_checksum archivo=$origen"
fi
gzip -t "$origen"

if [[ "$confirmado" != "si" ]]; then
  log INFO "evento=simulacion archivo=$origen base=$destino mensaje=\"Agrega --confirmar para restaurar\""
  exit 0
fi

inicio=$(ahora_ms)
if [[ "$destino" == "$DB_NAME" ]]; then
  log WARN "evento=respaldo_previo mensaje=\"Se respalda el estado actual antes de restaurar\""
  "$(dirname "$0")/backup.sh"
fi

log WARN "evento=restauracion_iniciada archivo=$origen base=$destino"
gunzip -c "$origen" | mysql_app "$destino"
tablas=$(mysql_app -N "$destino" -e "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()")
duracion=$(( $(ahora_ms) - inicio ))
log INFO "evento=restauracion_completada base=$destino tablas=$tablas duracionMs=$duracion"
if [[ "$destino" == "$DB_NAME" ]]; then
  registrar restaurar-bd OK "$tablas" "$duracion" "Restaurado desde $(basename "$origen")"
fi
