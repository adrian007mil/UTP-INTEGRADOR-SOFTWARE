# Plan y procedimientos de mantenimiento — OmniMelody

**Autor:** Adrian Cuevas Capistrano · **Versión:** 1.0 · **Fecha:** 28/11/2026

## 1. Objetivo

Mantener la tienda disponible, con los datos protegidos y la base de datos limpia, con la menor intervención manual posible. Todo lo que se repite está automatizado. Cada ejecución deja constancia en tres lugares:

- el log;
- la tabla `registro_mantenimiento`;
- las métricas de Prometheus.

Lo que requiere una decisión humana, como restaurar, desplegar o rotar credenciales, tiene un procedimiento escrito (sección 5).

| Tipo de mantenimiento | Cómo se cubre en OmniMelody |
|---|---|
| **Preventivo** | Respaldos diarios verificados, limpieza de datos vencidos, alertas antes de que el problema llegue al cliente. |
| **Correctivo** | Restauración desde respaldo (P2), diagnóstico con `requestId` y alertas (ver [monitoreo.md](monitoreo.md)). |
| **Adaptativo** | Migraciones versionadas con Flyway (P6) y actualización de dependencias (P8). |
| **Perfectivo** | Revisión mensual de las rutas lentas y de los umbrales de alerta. |

## 2. Tareas automatizadas

Hay tres mecanismos. Cada uno se usa para lo que hace mejor:

| Tarea | Mecanismo | Horario (Lima) | Qué hace |
|---|---|---|---|
| `respaldo-bd` | cron del contenedor `backup` | diario 02:00 | `mysqldump` completo (datos, procedimientos, eventos), gzip, checksum SHA-256 y rotación. |
| `verificar-respaldo` | cron del contenedor `backup` | domingo 04:30 | Restaura el último respaldo en una base temporal, compara los conteos con la base real y la borra. |
| `limpiar-sesiones` | `@Scheduled` de Spring | cada hora, minuto 15 | Borra las sesiones vencidas y los enlaces de recuperación usados o vencidos. |
| `cancelar-transferencias-vencidas` | `@Scheduled` de Spring | cada 30 min | Cancela los pedidos por transferencia sin pagar después de 48 h, marca el pago como rechazado y avisa al cliente por el buzón. |
| `purgar-buzon-leido` | evento de MySQL | diario 03:00 | Borra los mensajes del buzón leídos con más de 180 días. |
| `purgar-alertas-atendidas` | evento de MySQL | diario 03:10 | Borra las alertas de stock atendidas con más de 90 días. |
| `purgar-registro-mantenimiento` | evento de MySQL | semanal 03:20 | Conserva solo los últimos 90 días de la bitácora. |

Por qué cada mecanismo:

- **Spring (`@Scheduled`)** se usa cuando la tarea tiene reglas de negocio, como cancelar un pedido y avisar al cliente. El código está probado con pruebas automáticas (`MaintenanceApiTest`) y corre en una transacción.
  - El pedido se cancela solo si sigue pendiente. Si el administrador confirmó el pago un instante antes, no se toca.
  - El código está en [`backend/.../maintenance/`](../backend/src/main/java/pe/edu/utp/omnimelody/maintenance).
- **Eventos de MySQL** se usan para borrar datos por antigüedad, una regla de retención en SQL puro. Siguen corriendo aunque la aplicación esté apagada.
  - Cada evento llama a un procedimiento (`sp_purgar_*`), que también se puede ejecutar a mano.
  - Están en [`db/vendor/mysql/V4__eventos_mantenimiento.sql`](../backend/src/main/resources/db/vendor/mysql/V4__eventos_mantenimiento.sql).
- **cron** se usa para los respaldos, que deben vivir fuera de la aplicación. Un respaldo tiene que poder hacerse aunque la app esté caída.
  - El contenedor usa la misma imagen `mysql:8.4`, así que `mysqldump` tiene la misma versión que el servidor.
  - Está en [`mantenimiento/`](../mantenimiento).

### Configuración

Los horarios y plazos se cambian sin tocar el código:

| Propiedad / variable | Valor por defecto | Para qué |
|---|---|---|
| `omnimelody.mantenimiento.cron.limpiar-sesiones` | `0 15 * * * *` | Horario de la limpieza de sesiones (cron de Spring: seg min hora día mes día-semana). |
| `omnimelody.mantenimiento.cron.cancelar-transferencias` | `0 */30 * * * *` | Horario de la cancelación de transferencias. |
| `omnimelody.mantenimiento.plazo-transferencia` | `48h` | Tiempo para pagar una transferencia. Si es menor a 1 h, la app no arranca. |
| `omnimelody.mantenimiento.programado` | `true` | `false` apaga el programador. Las pruebas lo usan para invocar las tareas a mano. |
| `RETENCION_DIARIA` / `RETENCION_SEMANAL` | `7` / `4` | Cuántos respaldos se conservan. |
| `mantenimiento/crontab` | — | Horario de los respaldos y de la verificación. |

## 3. Estrategia de respaldo

**Objetivos.**
- **RPO** (máximo de datos que se pueden perder): **24 h**, porque hay un respaldo diario.
- **RTO** (tiempo para volver a operar): **menos de 15 min**. La restauración local de la base completa tomó 5 s.

**Qué incluye.** El respaldo es lógico y completo (`mysqldump --single-transaction`):
- todas las tablas;
- los procedimientos, eventos y triggers;
- el historial de Flyway.

Se hace sin bloquear la tienda.

**Integridad.**
- Cada archivo `.sql.gz` tiene su `.sha256`.
- Se escribe primero como `.parcial` y solo se renombra cuando `gzip -t` confirma que está completo. Un respaldo cortado nunca reemplaza a uno bueno.

**Retención.**
- Se conservan los 7 respaldos diarios más recientes en `backups/diarios/`.
- Los domingos se guarda una copia en `backups/semanales/`, y se conservan 4.
- En total se cubre un mes.

**Verificación.** Todos los domingos se restaura el último respaldo en una base temporal y se comparan los conteos de 7 tablas clave. Un respaldo que no se puede restaurar no sirve.

**Ubicación.**
- **Local:** la carpeta `backups/` del proyecto, ignorada por Git.
- **Railway:** un volumen montado en `/backups` del servicio de respaldos (sección 6).
- **Regla 3-2-1:** una vez por semana se copia el último respaldo semanal a un almacenamiento externo, como Google Drive o un disco.

**Vigilancia.**
- La métrica `omnimelody_mantenimiento_respaldo_antiguedad_seconds` dispara la alerta **RespaldoAtrasado** si pasan más de 26 h sin un respaldo exitoso.
- El `HEALTHCHECK` del contenedor también lo marca como no sano.

## 4. Bitácora de mantenimiento

Cada ejecución, venga de Spring (`APP`), MySQL (`MYSQL`) o cron (`CRON`), queda en la tabla `registro_mantenimiento` con tarea, resultado (`OK`/`ERROR`), filas afectadas, duración y detalle.

```bash
# Como administrador (últimas 50 ejecuciones)
curl -H "Authorization: Bearer <token-admin>" http://localhost:8080/api/admin/mantenimiento
# Directo en MySQL
docker exec -it omnimelody-mysql mysql -u omnimelody -p tienda_musical \
  -e "SELECT tarea, origen, resultado, filas_afectadas, duracion_ms, detalle, fecha FROM registro_mantenimiento ORDER BY fecha DESC LIMIT 20"
```

En Grafana, la fila **Mantenimiento** muestra:
- la antigüedad del último respaldo;
- las tareas fallidas en las últimas 24 h;
- las ejecuciones por tarea.

## 5. Procedimientos

Todos los comandos se ejecutan desde la raíz del repositorio. Antes, el contenedor de respaldos tiene que estar levantado:

```bash
docker compose --profile mantenimiento up -d   # hace un respaldo al arrancar y deja cron corriendo
```

### P1. Respaldo manual (antes de un cambio riesgoso)

```bash
docker compose exec backup /opt/omnimelody/backup.sh
ls -l backups/diarios/
```

El resultado esperado es una línea `evento=respaldo_completado archivo=tienda_musical_AAAAMMDD_HHMMSS.sql.gz bytes=…`.

### P2. Restaurar la base desde un respaldo

1. **Simular primero.** Sin `--confirmar`, el script valida el archivo y el checksum y solo muestra lo que haría:

   ```bash
   docker compose exec backup /opt/omnimelody/restore.sh ultimo
   ```

2. **Detener la aplicación** para que no escriba durante la restauración:

   ```bash
   docker compose stop app      # o detener java -jar / el servicio en Railway
   ```

3. **Restaurar.** El script toma un respaldo de seguridad del estado actual antes de reemplazarlo, así que la restauración también se puede deshacer:

   ```bash
   docker compose exec backup /opt/omnimelody/restore.sh ultimo --confirmar
   # o un archivo concreto:
   docker compose exec backup /opt/omnimelody/restore.sh /backups/semanales/tienda_musical_20261122_020000.sql.gz --confirmar
   ```

4. **Levantar la app** y comprobar que está sana:

   ```bash
   docker compose start app
   curl http://localhost:8080/actuator/health/readiness   # {"status":"UP"}
   ```

5. Revisar en la bitácora la fila `restaurar-bd`. Las filas posteriores a la fecha del respaldo desaparecen, porque se restauró ese estado.

**Si el checksum no coincide**, el script se detiene con `evento=checksum_invalido` y no toca la base. En ese caso, usar el respaldo anterior.

### P3. Probar que un respaldo se puede restaurar

```bash
docker compose exec backup /opt/omnimelody/verificar-respaldo.sh
```

Cada tabla clave debe aparecer como `evento=tabla_verificada` y la última línea debe ser `evento=verificacion_completada`. Una fila `conteo_inconsistente` indica que el respaldo está incompleto: hay que repetir P1 e investigar.

### P4. Ejecutar a mano una limpieza de MySQL

```sql
CALL sp_purgar_buzon_leido(180);
CALL sp_purgar_alertas_atendidas(90);
CALL sp_purgar_registro_mantenimiento(90);
-- Ver los eventos y su próxima ejecución:
SELECT EVENT_NAME, STATUS, LAST_EXECUTED, STARTS FROM information_schema.EVENTS WHERE EVENT_SCHEMA = 'tienda_musical';
-- Si no corren, comprobar el programador (debe decir ON):
SHOW VARIABLES LIKE 'event_scheduler';
```

### P5. Revisar el estado del mantenimiento (rutina diaria, 2 minutos)

1. En Grafana, la fila Mantenimiento: el último respaldo debe tener menos de 24 h y no debe haber tareas fallidas.
2. En Prometheus (*Alerts*), no debe haber alertas `RespaldoAtrasado` ni `TareaDeMantenimientoFallida`.
3. Si hay un fallo, revisar el detalle en `GET /api/admin/mantenimiento` y en el log: `docker compose logs backup`, o buscar `Mantenimiento fallido` en el log de la app.

### P6. Desplegar una nueva versión

1. Comprobar que la rama pasa todas las pruebas: `cd backend && ./mvnw clean verify` y `npm test`.
2. Tomar un respaldo (P1).
3. Hacer merge a `main`. Railway construye el `Dockerfile` y solo cambia el tráfico a la nueva versión cuando `/actuator/health/readiness` responde UP.
4. Flyway aplica al arrancar las migraciones nuevas (`V5__…`). Nunca se edita una migración ya aplicada, porque Flyway detecta el cambio de checksum y la app no arranca. Todo cambio va en una migración nueva.
5. Verificar que `/actuator/info` muestra la versión y fecha de compilación nuevas, y que el target de Prometheus está `UP`.
6. **Revertir:** en Railway, volver al despliegue anterior con *Redeploy*. Si la migración nueva dañó datos, restaurar el respaldo del paso 2 (P2).

### P7. Rotar credenciales

| Credencial | Pasos |
|---|---|
| Contraseña de MySQL | `ALTER USER 'omnimelody'@'%' IDENTIFIED BY '<nueva>';` → actualizar `DB_PASSWORD` en `.env` / Railway → reiniciar `app` y `backup`. |
| `MONITORING_TOKEN` | `openssl rand -hex 24` → actualizar en Railway y en el `.env` del Prometheus local → reiniciar ambos. |
| SMTP de Brevo | Generar una nueva clave SMTP en Brevo → actualizar `MAIL_PASSWORD` → reiniciar `app` → comprobar que `omnimelody_correos_total{resultado="fallido"}` no sube. |
| Contraseña de Grafana | Cambiar `GRAFANA_ADMIN_PASSWORD` y recrear el contenedor, o cambiarla desde el perfil en Grafana. |

### P8. Actualizar dependencias (mensual)

```bash
cd backend
./mvnw versions:display-dependency-updates     # librerías con versión nueva
./mvnw versions:display-plugin-updates
```

Se actualiza una dependencia por commit (`chore: actualizar …`) y se corre `./mvnw clean verify` después de cada una. Las imágenes Docker (`mysql:8.4`, `prom/prometheus`, `grafana/grafana`) se actualizan cambiando la etiqueta en `docker-compose.yml`.

### P9. Cambiar el horario o el plazo de una tarea

- **Tareas de Spring:** cambiar la propiedad en `application.properties`, o definirla como variable de entorno en Railway. Por ejemplo, `OMNIMELODY_MANTENIMIENTO_PLAZOTRANSFERENCIA=72h`. Después, reiniciar la app.
- **Respaldos:** editar `mantenimiento/crontab` y reconstruir el contenedor con `docker compose --profile mantenimiento up -d --build backup`.
- **Eventos de MySQL:** crear una migración nueva con `ALTER EVENT ev_… ON SCHEDULE …`.

### P10. Recuperarse de una caída

1. Ver qué alerta disparó y cuál es el estado del target en Prometheus.
2. Revisar `/actuator/health/readiness` y los logs (`docker compose logs app`, o los logs del despliegue en Railway). Seguir el `requestId` de los errores.
3. Si MySQL no responde, revisar `docker compose ps mysql` y su `healthcheck`. La app vuelve a estar lista sola cuando la base vuelve.
4. Si hay datos dañados, seguir P2 con el último respaldo verificado.
5. Registrar el incidente: qué pasó, cuánto duró, causa y cómo se evita la próxima vez.

## 6. Mantenimiento en producción (Railway)

- **Tareas de Spring:** corren dentro del servicio de la aplicación; no hay que configurar nada. Con una sola instancia, cada tarea corre una vez. Además, son idempotentes: si corriera dos veces, la segunda no encontraría nada que hacer.
- **Eventos de MySQL:** Flyway los crea en la base de Railway al primer arranque. Hay que verificar con `SHOW VARIABLES LIKE 'event_scheduler'` que esté en `ON`; en MySQL 8 lo está por defecto.
- **Respaldos:** se crea un segundo servicio desde el mismo repositorio y la rama `main`.
  1. **Créalo dentro del proyecto de la tienda.** En el lienzo donde están la app y MySQL, usa **+ Create → GitHub Repo**.
     - No uses *New Project* desde el panel principal. Un servicio en otro proyecto no ve la red privada (`*.railway.internal`), y sus referencias `${{MySQL.…}}` quedan vacías.
     - En ese caso el log muestra `Falta DB_HOST` o `Unknown MySQL server host`.
  2. **Settings → Source → Root Directory:** `/mantenimiento`.
  3. **Settings → Config-as-code → Railway Config File:** `/mantenimiento/railway.json`.
     - Así el servicio no hereda el `railway.json` de la raíz, que exige el healthcheck HTTP de la app.
     - Ese archivo construye con el `Dockerfile` de la carpeta y solo redespliega cuando cambia `mantenimiento/`.
  4. **Volumen:** clic derecho en la caja del servicio → **Attach volume**, con *Mount path* `/backups`. El Dockerfile no declara `VOLUME`, porque Railway lo rechaza.
  5. **Variables:**
     - El host **no** se adivina: cada base de Railway tiene su propio nombre interno.
     - Cópialo de la variable `DB_URL` de la app, que ya se conecta: pulsa el ojo 👁 y toma lo que está entre `jdbc:mysql://` y `:3306`.
     - Usuario y clave van como valores fijos, porque en este proyecto las referencias `${{MySQL.…}}` de esos dos valores salieron vacías.

     ```
     DB_HOST=<host de la DB_URL de la app>
     DB_PORT=3306
     DB_NAME=railway
     DB_USER=root
     DB_PASSWORD=<MYSQL_ROOT_PASSWORD del servicio MySQL>
     MYSQL_ROOT_PASSWORD=<la misma clave>
     RESPALDO_AL_INICIAR=si
     ```

     En el **Raw Editor** las referencias siempre se ven como `${{…}}`. Su valor real se revisa en la tabla de variables, con el ojo 👁.
  6. **Verificación:**
     - En los logs deben aparecer `evento=respaldo_completado` y luego `evento=cron_iniciado`.
     - Si aparece `evento=bd_inalcanzable`, el host es incorrecto o el servicio está en otro proyecto. El contenedor no se cae: cron sigue activo para el respaldo de las 02:00.
     - En Grafana o Prometheus, `omnimelody_mantenimiento_respaldo_antiguedad_seconds{entorno="produccion"}` debe bajar a minutos.
  - Como complemento, activar los respaldos del volumen de MySQL desde el panel de Railway.

## 7. Calendario

| Frecuencia | Automático | Manual |
|---|---|---|
| Cada 30 min | Cancelar transferencias vencidas | — |
| Cada hora | Limpiar sesiones y enlaces de recuperación | — |
| Diario | Respaldo (02:00), purgas de buzón y alertas (03:00 y 03:10) | Rutina P5 (2 min) |
| Semanal | Verificación del respaldo (domingo 04:30), purga de la bitácora | Copiar el respaldo semanal fuera del servidor |
| Mensual | — | Actualizar dependencias (P8), revisar umbrales y rutas lentas, simulacro de restauración (P2 en local) |
| En cada despliegue | Healthcheck de Railway y migraciones de Flyway | P6 |

## 8. Evidencia de funcionamiento (28/11/2026, entorno local)

- **Programador de MySQL:** los 3 eventos están `ENABLED`, con `event_scheduler=ON`. Un evento de prueba de un solo disparo se ejecutó a los 3 s y quedó registrado con origen `MYSQL`.
- **Tareas de Spring:** con un horario de prueba cada 10 s, las dos tareas corrieron solas. `limpiar-sesiones` borró una sesión vencida real (`filasAfectadas=1`).
- **cron:** con una línea de prueba cada minuto, el respaldo se ejecutó a las 19:08:01 (`respaldo_completado … bytes=10777 duracionMs=279`).
- **Verificación:** se restauraron las 7 tablas clave y las 4 migraciones en la base temporal, en 4.5 s.
- **Simulacro de restauración:**
  1. Se insertó un mensaje marcador en el buzón.
  2. Se restauró con `--confirmar`. El script tomó antes un respaldo de seguridad y restauró 29 tablas en 5.1 s.
  3. El marcador desapareció y los eventos volvieron a existir. La app siguió `UP`.
- **Integridad:** un respaldo alterado a propósito se rechazó con `evento=checksum_invalido` y no tocó la base.
- **Pruebas automáticas:** `MaintenanceApiTest` cubre la cancelación con aviso al cliente, el bloqueo de confirmar una transferencia ya cancelada, la limpieza sin cerrar las sesiones vigentes y el acceso solo para el administrador. `MaintenanceRunnerTest` cubre el registro de éxitos y fallos, y que un fallo no detenga al programador.
