package pe.edu.utp.omnimelody.monitoring;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Token que Prometheus envía para leer las métricas. En producción es obligatorio (fail fast): las métricas
 * revelan rutas, volumen de ventas y detalles de la JVM que no deben quedar públicos.
 */
@ConfigurationProperties(prefix = "omnimelody.monitoring")
public record MonitoringProperties(String token, boolean requireToken) {

    static final int MIN_TOKEN_LENGTH = 16;

    public MonitoringProperties {
        token = token == null ? "" : token.trim();
        if (requireToken && token.isEmpty()) {
            throw new IllegalStateException("MONITORING_TOKEN es obligatorio para exponer las métricas en producción");
        }
        if (!token.isEmpty() && token.length() < MIN_TOKEN_LENGTH) {
            throw new IllegalStateException("MONITORING_TOKEN debe tener al menos " + MIN_TOKEN_LENGTH + " caracteres");
        }
    }

    public boolean protectsMetrics() {
        return !token.isEmpty();
    }

    /** Comparación en tiempo constante: no deja adivinar el token midiendo cuánto tarda la respuesta. */
    public boolean accepts(String candidate) {
        if (!protectsMetrics()) {
            return true;
        }
        return candidate != null && MessageDigest.isEqual(
                token.getBytes(StandardCharsets.UTF_8), candidate.getBytes(StandardCharsets.UTF_8));
    }
}
