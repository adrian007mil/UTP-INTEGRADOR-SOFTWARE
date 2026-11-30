#!/usr/bin/env bash
# Escaneo OWASP ZAP (spider, AJAX spider y escaneo activo) contra una instancia propia de OmniMelody.
# Uso: seguridad/zap/escanear.sh <nombre-reporte> [url-de-la-app]
#   seguridad/zap/escanear.sh despues                     -> http://localhost:8080
#   seguridad/zap/escanear.sh railway https://<app>.up.railway.app pasivo   -> sin ataques (producción)
# Los reportes quedan en seguridad/zap/reportes/<nombre-reporte>.{html,json}.
set -euo pipefail

REPORTE=${1:?Uso: escanear.sh <nombre-reporte> [url-de-la-app] [activo|pasivo]}
URL=${2:-http://localhost:8080}
MODO=${3:-activo}
[ "$MODO" = activo ] || [ "$MODO" = pasivo ] || { echo "Modo inválido: $MODO (usa activo o pasivo)" >&2; exit 1; }
ZAP_IMAGE=${ZAP_IMAGE:-ghcr.io/zaproxy/zaproxy:2.17.0}
DEMO_LOGIN='{"identificador":"cliente.demo","contrasena":"Demo2026!"}'

# Dentro del contenedor, "localhost" es el propio ZAP: la app del equipo se alcanza por host.docker.internal.
TARGET=${URL/localhost/host.docker.internal}
DIR=$(cd "$(dirname "$0")" && pwd)
# En Git Bash (Windows) Docker necesita la ruta con letra de unidad.
HOST_DIR=$(cd "$DIR" && (pwd -W 2>/dev/null || pwd))

TOKEN=$(curl -fsS -X POST "$URL/api/auth/login" -H 'Content-Type: application/json' -d "$DEMO_LOGIN" \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')
[ ${#TOKEN} -eq 64 ] || { echo "No se pudo iniciar sesión con el cliente demo en $URL" >&2; exit 1; }

# Modo pasivo (producción): sin ataques ni escrituras, para no dejar datos de prueba en la cuenta demo real.
# Quita del plan las peticiones POST/PUT (las de varias líneas), el AJAX spider, que pulsa botones, y el activeScan.
solo_lectura() {
  awk '/^      - url:/ { escritura = 1; next }
       escritura && /^        [a-z]/ { next }
       { escritura = 0 }
       /^  - type: (spiderAjax|activeScan)$/ { trabajo = 1; next }
       trabajo && /^    / { next }
       { trabajo = 0; print }'
}

mkdir -p "$DIR/reportes"
# ZAP no sustituye estas variables en todos los trabajos: el plan se resuelve aquí. Lleva el token, así que se
# escribe en un archivo temporal ignorado por Git y se borra al terminar.
PLAN="$DIR/.plan-resuelto.yaml"
trap 'rm -f "$PLAN"' EXIT
sed -e "s|\${TARGET}|$TARGET|g" -e "s|\${TOKEN}|$TOKEN|g" -e "s|\${REPORTE}|$REPORTE|g" "$DIR/plan.yaml" \
  | if [ "$MODO" = pasivo ]; then solo_lectura; else cat; fi > "$PLAN"

MSYS_NO_PATHCONV=1 docker run --rm --add-host=host.docker.internal:host-gateway \
  -v "$HOST_DIR:/zap/wrk:rw" "$ZAP_IMAGE" zap.sh -cmd -autorun /zap/wrk/.plan-resuelto.yaml

echo "Reporte: $DIR/reportes/$REPORTE.html"
