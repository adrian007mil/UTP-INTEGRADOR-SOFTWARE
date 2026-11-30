# Contenedor de mantenimiento: cron + scripts de respaldo. Se basa en la misma imagen del servidor
# para que mysqldump y mysql tengan exactamente la versión de MySQL que respaldan (8.4).
FROM mysql:8.4

RUN microdnf install -y cronie gzip findutils procps-ng tzdata && microdnf clean all \
    && rm -f /etc/cron.d/* \
    && mkdir -p /opt/omnimelody /backups /var/spool/cron

COPY scripts/ /opt/omnimelody/
COPY crontab /etc/cron.d/omnimelody
COPY entrypoint.sh /opt/omnimelody/entrypoint.sh
RUN chmod 0644 /etc/cron.d/omnimelody && chmod 0755 /opt/omnimelody/*.sh

ENV TZ=America/Lima BACKUP_DIR=/backups RETENCION_DIARIA=7 RETENCION_SEMANAL=4
# /backups se monta desde fuera (docker compose: ./backups; Railway: un volumen). Sin VOLUME aquí: Railway rechaza
# los Dockerfiles que lo declaran y exige sus propios volúmenes.

# El contenedor está sano si crond corre y el último respaldo tiene menos de 26 h (o aún no tocó el primero).
HEALTHCHECK --interval=5m --timeout=10s \
    CMD pgrep crond > /dev/null && { [ -z "$(ls /backups/diarios 2>/dev/null)" ] || [ -n "$(find /backups/diarios -name '*.sql.gz' -mmin -1560)" ]; }

ENTRYPOINT ["/opt/omnimelody/entrypoint.sh"]
