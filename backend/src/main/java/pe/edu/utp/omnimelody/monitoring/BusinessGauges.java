package pe.edu.utp.omnimelody.monitoring;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.stereotype.Component;

/**
 * Indicadores de negocio que se leen de la base en el momento del scrape: así el tablero muestra el estado real
 * aunque haya varias instancias o la aplicación se reinicie.
 */
@Component
public class BusinessGauges implements MeterBinder {

    private final MonitoringRepository repository;

    public BusinessGauges(MonitoringRepository repository) {
        this.repository = repository;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("omnimelody.inventario.alertas.pendientes", repository, MonitoringRepository::pendingStockAlerts)
                .description("Alertas de stock bajo que el administrador aún no atiende (RF-26)")
                .register(registry);
        Gauge.builder("omnimelody.pedidos.pendientes.pago", repository, MonitoringRepository::ordersAwaitingPayment)
                .description("Pedidos por transferencia que esperan la confirmación del pago")
                .register(registry);
    }
}
