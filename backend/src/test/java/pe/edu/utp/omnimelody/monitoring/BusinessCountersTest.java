package pe.edu.utp.omnimelody.monitoring;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.notification.EmailMetrics;
import pe.edu.utp.omnimelody.order.CheckoutMetrics;
import pe.edu.utp.omnimelody.payment.PaymentMethod;
import pe.edu.utp.omnimelody.payment.PaymentStatus;

/**
 * Prometheus calcula increase() comparando dos muestras: si un contador aparece recién con su primer evento,
 * esa primera venta nunca se ve en el tablero. Por eso todos nacen en 0 al arrancar.
 */
class BusinessCountersTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    @Test
    void losContadoresDelCheckoutExistenEnCeroDesdeElArranque() {
        new CheckoutMetrics(registry);

        for (PaymentMethod method : PaymentMethod.values()) {
            for (PaymentStatus status : PaymentStatus.values()) {
                assertThat(registry.get("omnimelody.pagos").tag("metodo", method.name()).tag("resultado", status.name())
                        .counter().count()).isZero();
            }
        }
        for (String tipo : new String[] {"FISICO", "DIGITAL", "MIXTO"}) {
            assertThat(registry.get("omnimelody.pedidos.creados").tag("tipo", tipo).counter().count()).isZero();
        }
    }

    @Test
    void registrarUnPagoIncrementaSoloSuCombinacion() {
        CheckoutMetrics metrics = new CheckoutMetrics(registry);

        metrics.paymentResult(PaymentMethod.TARJETA, PaymentStatus.RECHAZADO);
        metrics.orderCreated("MIXTO");

        assertThat(registry.get("omnimelody.pagos").tag("metodo", "TARJETA").tag("resultado", "RECHAZADO").counter().count()).isEqualTo(1);
        assertThat(registry.get("omnimelody.pagos").tag("metodo", "TARJETA").tag("resultado", "APROBADO").counter().count()).isZero();
        assertThat(registry.get("omnimelody.pedidos.creados").tag("tipo", "MIXTO").counter().count()).isEqualTo(1);
    }

    @Test
    void losContadoresDeCorreoExistenEnCeroYCuentanEnviadosYFallidos() {
        EmailMetrics metrics = new EmailMetrics(registry);

        assertThat(registry.get("omnimelody.correos").tag("tipo", EmailMetrics.PASSWORD_RESET).tag("resultado", "fallido")
                .counter().count()).isZero();

        metrics.sent(EmailMetrics.ORDER_CONFIRMATION);
        metrics.failed(EmailMetrics.PASSWORD_RESET);

        assertThat(registry.get("omnimelody.correos").tag("tipo", EmailMetrics.ORDER_CONFIRMATION).tag("resultado", "enviado")
                .counter().count()).isEqualTo(1);
        assertThat(registry.get("omnimelody.correos").tag("tipo", EmailMetrics.PASSWORD_RESET).tag("resultado", "fallido")
                .counter().count()).isEqualTo(1);
    }
}
