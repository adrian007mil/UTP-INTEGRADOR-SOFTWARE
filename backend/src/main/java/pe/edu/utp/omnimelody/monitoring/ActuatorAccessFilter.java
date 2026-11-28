package pe.edu.utp.omnimelody.monitoring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pe.edu.utp.omnimelody.auth.BearerToken;
import pe.edu.utp.omnimelody.shared.error.ApiError;
import tools.jackson.databind.ObjectMapper;

/**
 * Exige el token de monitoreo en /actuator/*, salvo salud e info: Railway y Docker consultan las sondas
 * sin credenciales, mientras que las métricas solo las lee Prometheus.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class ActuatorAccessFilter extends OncePerRequestFilter {

    private static final String ACTUATOR = "/actuator";
    private static final String HEALTH = ACTUATOR + "/health";
    private static final String INFO = ACTUATOR + "/info";
    private static final Logger log = LoggerFactory.getLogger(ActuatorAccessFilter.class);

    private final MonitoringProperties properties;
    private final ObjectMapper json;

    public ActuatorAccessFilter(MonitoringProperties properties, ObjectMapper json) {
        this.properties = properties;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        boolean isActuator = path.equals(ACTUATOR) || path.startsWith(ACTUATOR + "/");
        return !isActuator || isPublicProbe(path) || !properties.protectsMetrics();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (properties.accepts(BearerToken.from(request))) {
            chain.doFilter(request, response);
            return;
        }
        log.warn("Acceso rechazado a métricas sin token válido path={}", request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader("WWW-Authenticate", "Bearer");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getWriter(), ApiError.of("AuthError", "Se requiere el token de monitoreo"));
    }

    private static boolean isPublicProbe(String path) {
        return path.equals(HEALTH) || path.startsWith(HEALTH + "/") || path.equals(INFO);
    }
}
