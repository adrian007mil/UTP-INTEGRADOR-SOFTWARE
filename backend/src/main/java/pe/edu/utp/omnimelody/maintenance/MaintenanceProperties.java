package pe.edu.utp.omnimelody.maintenance;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Plazos del mantenimiento automático. El horario de cada tarea (cron) se define en application.properties.
 * Un plazo inválido detiene el arranque: cancelar pedidos con un plazo de 0 sería un error grave.
 */
@ConfigurationProperties(prefix = "omnimelody.mantenimiento")
public record MaintenanceProperties(Duration plazoTransferencia, int historialMaximo) {

    private static final Duration DEFAULT_DEADLINE = Duration.ofHours(48);
    private static final Duration MIN_DEADLINE = Duration.ofHours(1);
    private static final int DEFAULT_HISTORY = 50;

    public MaintenanceProperties {
        plazoTransferencia = plazoTransferencia == null ? DEFAULT_DEADLINE : plazoTransferencia;
        historialMaximo = historialMaximo <= 0 ? DEFAULT_HISTORY : historialMaximo;
        if (plazoTransferencia.compareTo(MIN_DEADLINE) < 0) {
            throw new IllegalStateException("omnimelody.mantenimiento.plazo-transferencia debe ser de al menos 1 hora");
        }
    }
}
