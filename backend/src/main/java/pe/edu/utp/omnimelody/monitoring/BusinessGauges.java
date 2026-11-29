package pe.edu.utp.omnimelody.monitoring;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Component;

/**
 * Indicadores de negocio que se leen de la base en el momento del scrape: así el tablero muestra el estado real
 * aunque haya varias instancias o la aplicación se reinicie.
 */
@Component
public class BusinessGauges implements MeterBinder {

    /** Nombre con el que backup.sh registra cada respaldo en la bitácora. */
    static final String BACKUP_TASK = "respaldo-bd";

    private final MonitoringRepository repository;
    private final Clock clock;

    public BusinessGauges(MonitoringRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("omnimelody.inventario.alertas.pendientes", repository, MonitoringRepository::pendingStockAlerts)
                .description("Alertas de stock bajo que el administrador aún no atiende (RF-26)")
                .register(registry);
        Gauge.builder("omnimelody.pedidos.pendientes.pago", repository, MonitoringRepository::ordersAwaitingPayment)
                .description("Pedidos por transferencia que esperan la confirmación del pago")
                .register(registry);
        Gauge.builder("omnimelody.mantenimiento.respaldo.antiguedad", this, BusinessGauges::backupAgeSeconds)
                .description("Segundos desde el último respaldo exitoso de la base (NaN si aún no hay ninguno)")
                .baseUnit("seconds").register(registry);
    }

    private double backupAgeSeconds() {
        return repository.lastSuccess(BACKUP_TASK)
                .map(last -> (double) Duration.between(last, clock.instant()).toSeconds())
                .orElse(Double.NaN);
    }
}
