package pe.edu.utp.omnimelody.auth;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "omnimelody.auth")
public record AuthProperties(Duration sessionDuration) {

    private static final Duration DEFAULT_SESSION = Duration.ofHours(8);

    public AuthProperties {
        if (sessionDuration == null) {
            sessionDuration = DEFAULT_SESSION;
        }
        if (sessionDuration.isNegative() || sessionDuration.isZero()) {
            throw new IllegalArgumentException("omnimelody.auth.session-duration debe ser positiva");
        }
    }
}
