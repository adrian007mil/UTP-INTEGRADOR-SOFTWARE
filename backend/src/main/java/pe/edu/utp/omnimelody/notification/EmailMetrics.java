package pe.edu.utp.omnimelody.notification;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.springframework.stereotype.Component;

/** Cuenta los correos enviados y fallidos por tipo; los fallos disparan la alerta CorreosFallando. */
@Component
public class EmailMetrics {

    public static final String PASSWORD_RESET = "recuperacion";
    public static final String ORDER_CONFIRMATION = "confirmacion_compra";
    private static final List<String> TYPES = List.of(PASSWORD_RESET, ORDER_CONFIRMATION);
    private static final String SENT = "enviado";
    private static final String FAILED = "fallido";

    private final MeterRegistry registry;

    public EmailMetrics(MeterRegistry registry) {
        this.registry = registry;
        // Nacen en 0 para que Prometheus vea el primer envío como un incremento.
        TYPES.forEach(type -> List.of(SENT, FAILED).forEach(result -> counter(type, result)));
    }

    public void sent(String type) {
        counter(type, SENT).increment();
    }

    public void failed(String type) {
        counter(type, FAILED).increment();
    }

    private Counter counter(String type, String result) {
        return Counter.builder("omnimelody.correos").description("Correos del sistema por tipo y resultado")
                .tag("tipo", type).tag("resultado", result).register(registry);
    }
}
