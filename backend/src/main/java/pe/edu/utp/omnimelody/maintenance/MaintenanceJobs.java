package pe.edu.utp.omnimelody.maintenance;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tareas programadas de la aplicación (hora de Lima). Las limpiezas que son puro SQL viven como eventos de MySQL
 * y los respaldos como cron del contenedor de backups (ver docs/mantenimiento.md).
 */
@Component
public class MaintenanceJobs {

    public static final String PURGE_SESSIONS = "limpiar-sesiones";
    public static final String CANCEL_TRANSFERS = "cancelar-transferencias-vencidas";
    private static final String ZONE = "America/Lima";

    private final MaintenanceRunner runner;
    private final SessionPurgeService sessions;
    private final TransferExpirationService transfers;

    public MaintenanceJobs(MaintenanceRunner runner, SessionPurgeService sessions, TransferExpirationService transfers) {
        this.runner = runner;
        this.sessions = sessions;
        this.transfers = transfers;
        runner.declare(PURGE_SESSIONS);
        runner.declare(CANCEL_TRANSFERS);
    }

    @Scheduled(cron = "${omnimelody.mantenimiento.cron.limpiar-sesiones}", zone = ZONE)
    public void purgeExpiredSessions() {
        runner.run(PURGE_SESSIONS, sessions::purge);
    }

    @Scheduled(cron = "${omnimelody.mantenimiento.cron.cancelar-transferencias}", zone = ZONE)
    public void cancelUnpaidTransfers() {
        runner.run(CANCEL_TRANSFERS, transfers::cancelExpired);
    }
}
