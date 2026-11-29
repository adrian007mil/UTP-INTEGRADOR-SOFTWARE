package pe.edu.utp.omnimelody.maintenance;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Ejecuta una tarea de mantenimiento y deja constancia en el log, en la bitácora y en las métricas.
 * Un fallo se registra y no se propaga: el programador debe seguir corriendo las demás tareas y la siguiente ejecución.
 */
@Component
public class MaintenanceRunner {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceRunner.class);
    private static final int MAX_DETAIL = 255;

    private final MaintenanceLogRepository bitacora;
    private final MeterRegistry registry;
    private final Clock clock;
    private final Map<String, AtomicLong> lastSuccess = new ConcurrentHashMap<>();

    public MaintenanceRunner(MaintenanceLogRepository bitacora, MeterRegistry registry, Clock clock) {
        this.bitacora = bitacora;
        this.registry = registry;
        this.clock = clock;
    }

    /** Registra en 0 los contadores de una tarea: Prometheus necesita la serie antes del primer fallo para verlo. */
    public void declare(String tarea) {
        for (MaintenanceRun.Result result : MaintenanceRun.Result.values()) {
            counter(tarea, result);
        }
    }

    public int run(String tarea, IntSupplier task) {
        Instant start = clock.instant();
        long startNanos = System.nanoTime();
        try {
            int affected = task.getAsInt();
            finish(new MaintenanceRun(tarea, MaintenanceRun.Origin.APP, MaintenanceRun.Result.OK, affected, elapsed(startNanos), null, start));
            lastSuccessOf(tarea).set(clock.instant().getEpochSecond());
            log.info("Mantenimiento completado tarea={} filasAfectadas={}", tarea, affected);
            return affected;
        } catch (RuntimeException e) {
            log.error("Mantenimiento fallido tarea={}", tarea, e);
            finish(new MaintenanceRun(tarea, MaintenanceRun.Origin.APP, MaintenanceRun.Result.ERROR, 0, elapsed(startNanos),
                    truncate(e.getClass().getSimpleName() + ": " + e.getMessage()), start));
            return 0;
        }
    }

    private void finish(MaintenanceRun run) {
        counter(run.tarea(), run.resultado()).increment();
        try {
            bitacora.record(run);
        } catch (RuntimeException e) {
            // Si la base está caída tampoco se puede escribir la bitácora; queda el log y la métrica para la alerta.
            log.error("No se pudo escribir la bitácora de mantenimiento tarea={}", run.tarea(), e);
        }
    }

    private Counter counter(String tarea, MaintenanceRun.Result result) {
        return Counter.builder("omnimelody.mantenimiento.ejecuciones").description("Ejecuciones de tareas de mantenimiento por resultado")
                .tag("tarea", tarea).tag("resultado", result.name()).register(registry);
    }

    private AtomicLong lastSuccessOf(String tarea) {
        return lastSuccess.computeIfAbsent(tarea, name -> {
            AtomicLong holder = new AtomicLong();
            Gauge.builder("omnimelody.mantenimiento.ultima.ejecucion", holder, AtomicLong::get)
                    .description("Hora (epoch, segundos) de la última ejecución exitosa").baseUnit("seconds")
                    .tag("tarea", name).register(registry);
            return holder;
        });
    }

    private static long elapsed(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    private static String truncate(String detail) {
        return detail.length() <= MAX_DETAIL ? detail : detail.substring(0, MAX_DETAIL);
    }
}
