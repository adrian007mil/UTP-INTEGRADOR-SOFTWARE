# Plan de monitoreo — OmniMelody

**Autor:** Adrian Cuevas Capistrano · **Versión:** 1.0 · **Fecha:** 28/11/2026

## 1. Objetivo y alcance

Detectar a tiempo caídas, lentitud y errores de la tienda, y medir los indicadores de negocio que importan
(pedidos, pagos, correos, stock), tanto en el entorno local como en producción (Railway).

El plan cubre:

- **Salud:** si la aplicación y la base de datos están disponibles.
- **Rendimiento:** tiempos de respuesta, uso de CPU, memoria y conexiones a MySQL.
- **Errores:** respuestas 5xx y líneas `ERROR` en el log.
- **Negocio:** pedidos, tasa de pagos aprobados, correos fallidos, alertas de stock y transferencias por confirmar.
- **Experiencia del usuario:** rendimiento del frontend medido con PageSpeed / Lighthouse.

## 2. Herramientas

| Herramienta | Papel | Dónde |
|---|---|---|
| Spring Boot Actuator | Sondas de salud (`/actuator/health/liveness`, `/readiness`), versión (`/actuator/info`) | backend |
| Micrometer + registro Prometheus | Métricas técnicas y de negocio en `/actuator/prometheus` | backend |
| Prometheus 3.5 | Recolecta las métricas cada 15 s, guarda 15 días y evalúa las reglas de alerta | `monitoring/prometheus/` |
| Grafana 12.1 | Tablero "OmniMelody · Salud y rendimiento", ya provisionado | `monitoring/grafana/` |
| Logback + Logstash encoder | Logs estructurados JSON en producción; legibles en desarrollo | `logback-spring.xml` |
| Railway | Healthcheck de despliegue, reinicio automático, logs y métricas del contenedor | `railway.json` |
| PageSpeed Insights / Lighthouse | Rendimiento, accesibilidad y buenas prácticas del frontend | sección 8 |

```
 Navegador ──HTTP──▶ OmniMelody (Spring Boot) ──JDBC──▶ MySQL 8.4
                        │  /actuator/health  ◀── Railway / Docker (sin token)
                        │  /actuator/prometheus ◀── Prometheus (Bearer MONITORING_TOKEN, cada 15 s)
                        │  logs JSON ─▶ consola (Railway) + logs/omnimelody.json (rotación diaria)
                        ▼
                    Prometheus ──reglas──▶ alertas activas
                        │
                        ▼
                     Grafana (tablero + alertas activas)
```

### Seguridad de las métricas

Las métricas revelan rutas, volumen de ventas y datos de la JVM, así que no pueden quedar públicas:

- `/actuator/metrics` y `/actuator/prometheus` exigen `Authorization: Bearer <MONITORING_TOKEN>`. Sin el token responden 401 (`ActuatorAccessFilter`).
- En producción, si falta `MONITORING_TOKEN`, la aplicación **no arranca** (fail fast). El token debe tener al menos 16 caracteres; se genera con `openssl rand -hex 24`.
- Salud e info quedan abiertas porque el balanceador de Railway las consulta sin credenciales. En producción `health` no muestra detalles.

## 3. Métricas clave e indicadores (SLI / SLO)

| Indicador | Métrica Prometheus | Objetivo (SLO) | Alerta |
|---|---|---|---|
| Disponibilidad | `up{job=~"omnimelody-.*"}` | ≥ 99 % mensual | caída > 1 min |
| Latencia p95 (sin `/actuator`) | `http_server_requests_seconds_bucket` | < 1 s (RNF-01) | > 1 s advertencia, > 2.5 s crítica |
| Respuestas rápidas | bucket `le="0.5"` / total | ≥ 95 % en < 500 ms | — |
| Tasa de errores 5xx | `http_server_requests_seconds_count{status=~"5.."}` | < 1 % | > 5 % por 5 min |
| Errores en log | `logback_events_total{level="error"}` | 0 | cualquier error |
| Duración del checkout p95 | `omnimelody_checkout_duracion_seconds` | < 1 s | — |
| Pagos aprobados | `omnimelody_pagos_total{metodo,resultado}` | ≥ 70 % | rechazos > 30 % (mín. 5 intentos) |
| Pedidos creados | `omnimelody_pedidos_creados_total{tipo}` | tendencia | — |
| Correos fallidos | `omnimelody_correos_total{resultado="fallido"}` | 0 | cualquier fallo en 15 min |
| Alertas de stock sin atender | `omnimelody_inventario_alertas_pendientes` | 0 | > 0 durante 24 h |
| Transferencias por confirmar | `omnimelody_pedidos_pendientes_pago` | ≤ 5 | > 5 durante 1 h |
| Antigüedad del último respaldo | `omnimelody_mantenimiento_respaldo_antiguedad_seconds` | < 24 h | > 26 h |
| Tareas de mantenimiento fallidas | `omnimelody_mantenimiento_ejecuciones_total{resultado="ERROR"}` | 0 | cualquier fallo en 1 h |
| Memoria heap | `jvm_memory_used_bytes` / `jvm_memory_max_bytes` | < 75 % | > 90 % por 10 min |
| Pool de conexiones | `hikaricp_connections_pending` | 0 | > 0 por 2 min |
| CPU | `process_cpu_usage` | < 70 % | — |

Las métricas `omnimelody_*` son propias del sistema:

- Los **contadores** (pagos, pedidos y correos) se registran en 0 al arrancar. Así `increase()` también cuenta el primer evento.
- Los **indicadores** (alertas de stock, transferencias y antigüedad del respaldo) se leen de MySQL en cada lectura de Prometheus. Así reflejan el estado real aunque la aplicación se reinicie.

## 4. Alertas

Las reglas están en [`monitoring/prometheus/alertas.yml`](../monitoring/prometheus/alertas.yml). Se ven en Prometheus (<http://localhost:9090/alerts>) y en el tablero, en el panel "Alertas activas".

| Alerta | Severidad | Qué hacer |
|---|---|---|
| `AplicacionCaida` | crítica | Revisar los logs del despliegue y `/actuator/health/readiness`; comprobar MySQL y reiniciar. |
| `ErroresDeServidorAltos` | crítica | Buscar en el log las líneas `level=ERROR` y seguir el `requestId` de cada una. |
| `LatenciaCritica` | crítica | Ver en Grafana qué ruta es la más lenta; revisar CPU, el pool y MySQL; escalar en Railway. |
| `LatenciaAlta` | advertencia | Igual que la anterior, revisándolo en el día. |
| `PoolDeConexionesSaturado` | advertencia | Buscar consultas lentas o subir `spring.datasource.hikari.maximum-pool-size`. |
| `MemoriaHeapAlta` | advertencia | Revisar fugas o dar más memoria al contenedor (`JAVA_OPTS`). |
| `ErroresEnLogs` | advertencia | Leer el error y su traza en `logs/omnimelody.json` o en los logs de Railway. |
| `PagosRechazadosAltos` | advertencia | Revisar la pasarela y los motivos de rechazo en el log. |
| `CorreosFallando` | advertencia | Revisar las credenciales SMTP de Brevo y la cuota diaria. |
| `StockBajoSinAtender` | info | Reponer stock y marcar la alerta como atendida en el panel. |
| `TransferenciasSinConfirmar` | info | Validar los depósitos y confirmar los pedidos en Administración › Pedidos. |
| `RespaldoAtrasado` | crítica | Revisar `docker compose logs backup` y la bitácora; ejecutar el respaldo a mano ([mantenimiento.md](mantenimiento.md), P1). |
| `TareaDeMantenimientoFallida` | advertencia | Buscar `Mantenimiento fallido` en el log; la tarea se reintenta en su próximo horario. |

## 5. Logs estructurados

**Niveles.**

| Nivel | Cuándo se usa |
|---|---|
| `ERROR` | Fallos inesperados: excepciones no controladas, peticiones 5xx, correos que no salen. |
| `WARN` | Peticiones lentas (más de 2.5 s), logins fallidos, descargas denegadas, alertas de stock bajo y accesos rechazados a métricas. |
| `INFO` | Cada petición HTTP, login, pedidos registrados, pagos y correos enviados. |
| `DEBUG` | Solo en desarrollo: detalle de la aplicación y peticiones a `/actuator`. |

**Formato.** En desarrollo el log es una línea legible: `hora nivel [requestId] logger - mensaje`. En producción cada línea es un objeto JSON. Ejemplo real del contenedor:

```json
{"@timestamp":"2026-11-28T23:37:21.458Z","message":"Petición HTTP method=GET path=/api/productos/999 status=404 durationMs=34",
 "logger_name":"http","level":"INFO","requestId":"c8589a80-060b-44a6-b659-853a217d903e",
 "method":"GET","path":"/api/productos/999","status":404,"durationMs":34,"app":"omnimelody"}
```

**Correlación.**
- Cada petición recibe un `requestId`, o reutiliza el de la cabecera `X-Request-Id` si es seguro. El servidor lo devuelve en la respuesta y lo agrega a todas las líneas de esa petición.
- Las peticiones autenticadas también llevan `userId`.

**Datos sensibles.** Los logs nunca registran contraseñas, tokens, números de tarjeta ni el cuerpo de las peticiones.

**Retención.**
- Archivo `logs/omnimelody.json`, con rotación diaria o al llegar a 20 MB.
- Se guardan 14 días, con un máximo de 500 MB.
- Los archivos viejos se comprimen en `.gz`.

**Consultas útiles con `jq`:**

```bash
# Errores de hoy
jq -c 'select(.level=="ERROR")' logs/omnimelody.json
# Las 10 peticiones más lentas
jq -s -c 'map(select(.durationMs)) | sort_by(-.durationMs) | .[:10][] | {path,status,durationMs}' logs/omnimelody.json
# Todo lo que pasó en una petición
jq -c 'select(.requestId=="c8589a80-060b-44a6-b659-853a217d903e")' logs/omnimelody.json
# Respuestas 5xx por ruta
jq -r 'select(.status>=500) | .path' logs/omnimelody.json | sort | uniq -c | sort -rn
```

## 6. Puesta en marcha

### Local

1. En `.env`, definir `MONITORING_TOKEN` (`openssl rand -hex 24`) y `GRAFANA_ADMIN_PASSWORD`.
2. Levantar el stack:

   ```bash
   docker compose --profile monitoreo up -d                 # MySQL + Prometheus + Grafana
   java -jar backend/target/omnimelody-1.0.0.jar            # o: docker compose --profile app --profile monitoreo up -d
   ```

3. Abrir:
   - Grafana: <http://localhost:3000>, usuario `admin`. El tablero se abre como página de inicio.
   - Prometheus: <http://localhost:9090>. En *Status › Targets*, `omnimelody-local` debe aparecer `UP`.

### Producción (Railway)

1. En el servicio de Railway, definir `MONITORING_TOKEN`. Sin esa variable la aplicación no arranca.
2. Copiar `monitoring/prometheus/objetivos/ejemplo-produccion.json` como `produccion.json` y poner el dominio de Railway. Ese archivo está ignorado por Git.
3. En el `.env` local, usar el mismo `MONITORING_TOKEN`. Prometheus agrega el target `omnimelody-produccion` en menos de un minuto, sin reiniciar.
4. En Grafana, el selector **Entorno** cambia entre `local` y `produccion`.
5. Railway también vigila por su cuenta:
   - Hace el healthcheck de `/actuator/health/readiness` en cada despliegue.
   - Reinicia el servicio ante fallos, hasta 5 veces.
   - Ofrece gráficas de CPU, memoria y red del contenedor.

## 7. Tablero de Grafana

Archivo: [`monitoring/grafana/dashboards/omnimelody.json`](../monitoring/grafana/dashboards/omnimelody.json). Tiene 28 paneles en 5 filas:

1. **Salud del servicio:**
   - Estado, tiempo activo y alertas activas.
   - Peticiones por segundo, % de errores 5xx y latencia p95.
   - % de respuestas en menos de 500 ms y errores en el log de la última hora.
2. **Tráfico y rendimiento:**
   - Peticiones por resultado.
   - Latencia p50, p95 y p99.
   - Las 5 rutas más lentas y los errores por ruta.
3. **Negocio:**
   - Indicadores de pedidos (24 h), % de pagos aprobados, checkout p95, correos fallidos, alertas de stock y transferencias por confirmar.
   - Gráficas por hora de pedidos por tipo, pagos por método y resultado, y correos.
4. **JVM y base de datos:** heap, CPU, pool de conexiones MySQL y eventos de log por nivel.
5. **Mantenimiento:** antigüedad del último respaldo, tareas fallidas en 24 h y ejecuciones de cada tarea programada.

El tablero se versiona con el código y se carga solo al arrancar Grafana (*provisioning*). Para cambiarlo hay que editar el JSON, no la interfaz, porque Grafana bloquea los cambios hechos desde ahí.

## 8. Rendimiento del frontend (PageSpeed / Lighthouse)

PageSpeed Insights usa el motor Lighthouse.

**Medición en producción.** Con la aplicación publicada en Railway, se analiza la URL pública en <https://pagespeed.web.dev/> en móvil y escritorio.

**Medición local.** Antes del despliegue se corre Lighthouse con Chrome:

```bash
npx lighthouse http://localhost:8080/ --output=html --output-path=docs/evidencias/lighthouse/inicio-movil.html
npx lighthouse http://localhost:8080/ --preset=desktop --output=html --output-path=docs/evidencias/lighthouse/inicio-escritorio.html
```

Objetivos:

| Categoría | Rendimiento | Accesibilidad | Buenas prácticas | SEO |
|---|---|---|---|---|
| Meta | ≥ 80 | ≥ 90 | ≥ 90 | ≥ 90 |

**Optimizaciones ya aplicadas:**
- Compresión HTTP (`server.compression.enabled`).
- Módulos ES sin framework pesado.
- Imágenes locales.
- Sin dependencias de terceros en el arranque.

## 9. Revisión periódica

| Frecuencia | Actividad |
|---|---|
| Diaria | Mirar el tablero: alertas activas, errores 5xx, correos fallidos, stock y transferencias pendientes. |
| Semanal | Revisar la tendencia de latencia p95 y las rutas más lentas; leer los `WARN` del log. |
| Mensual | Calcular la disponibilidad del mes; repetir PageSpeed; ajustar los umbrales si generan falsas alarmas. |
| En cada despliegue | Verificar el healthcheck en Railway, `/actuator/info` (versión y fecha de compilación) y que el target esté `UP`. |
