package pe.edu.utp.omnimelody.order;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import pe.edu.utp.omnimelody.payment.PaymentMethod;
import pe.edu.utp.omnimelody.payment.PaymentStatus;

/** Métricas de negocio del checkout, publicadas en /actuator/prometheus para el tablero de monitoreo. */
@Component
public class CheckoutMetrics {

    private final MeterRegistry registry;
    private final Timer checkoutTimer;

    public CheckoutMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.checkoutTimer = Timer.builder("omnimelody.checkout.duracion")
                .description("Tiempo de procesamiento de un checkout, de la validación a la confirmación")
                .publishPercentileHistogram().register(registry);
        registerAtZero();
    }

    /** Prometheus mide increase() entre dos muestras: un contador que nace con su primer evento lo perdería. */
    private void registerAtZero() {
        for (PaymentMethod method : PaymentMethod.values()) {
            for (PaymentStatus status : PaymentStatus.values()) {
                paymentCounter(method, status);
            }
        }
        CheckoutChecks.PURCHASE_TYPES.forEach(this::orderCounter);
    }

    public <T> T time(Supplier<T> checkout) {
        return checkoutTimer.record(checkout);
    }

    public void paymentResult(PaymentMethod method, PaymentStatus status) {
        paymentCounter(method, status).increment();
    }

    public void orderCreated(String tipoCompra) {
        orderCounter(tipoCompra).increment();
    }

    private Counter paymentCounter(PaymentMethod method, PaymentStatus status) {
        return Counter.builder("omnimelody.pagos").description("Intentos de pago por método y resultado")
                .tag("metodo", method.name()).tag("resultado", status.name()).register(registry);
    }

    private Counter orderCounter(String tipoCompra) {
        return Counter.builder("omnimelody.pedidos.creados").description("Pedidos registrados por tipo de compra")
                .tag("tipo", tipoCompra).register(registry);
    }
}
