package pe.edu.utp.omnimelody.maintenance;

import java.time.Instant;

/** Una ejecución de una tarea de mantenimiento, tal como queda en registro_mantenimiento. */
public record MaintenanceRun(String tarea, Origin origen, Result resultado, int filasAfectadas, long duracionMs,
                             String detalle, Instant fecha) {

    /** APP = tareas @Scheduled de Spring; MYSQL = eventos de la base; CRON = scripts del contenedor de backups. */
    public enum Origin { APP, MYSQL, CRON }

    public enum Result { OK, ERROR }
}
