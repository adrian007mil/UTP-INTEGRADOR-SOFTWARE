package pe.edu.utp.omnimelody.shared.web;

import static net.logstash.logback.argument.StructuredArguments.kv;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Registra cada petición HTTP con método, ruta, código y duración, y propaga un requestId por MDC
 * para que todas las líneas de log de una misma petición se puedan correlacionar.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String REQUEST_ID_KEY = "requestId";
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("^[A-Za-z0-9-]{8,64}$");
    // RNF-01: una navegación por encima de 2.5 s ya incumple el objetivo de rendimiento.
    private static final long SLOW_REQUEST_MS = 2500;
    private static final int SERVER_ERROR = 500;
    private static final Logger log = LoggerFactory.getLogger("http");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        String requestId = resolveRequestId(request);
        MDC.put(REQUEST_ID_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            logRequest(request, response.getStatus(), (System.nanoTime() - start) / 1_000_000);
            // Los hilos de Tomcat se reutilizan: sin limpiar, la siguiente petición heredaría requestId y userId.
            MDC.clear();
        }
    }

    private static String resolveRequestId(HttpServletRequest request) {
        String incoming = request.getHeader(REQUEST_ID_HEADER);
        // Un id recibido solo se reutiliza si es seguro: evita inyectar texto arbitrario en los logs.
        return incoming != null && SAFE_REQUEST_ID.matcher(incoming).matches() ? incoming : UUID.randomUUID().toString();
    }

    private static void logRequest(HttpServletRequest request, int status, long durationMs) {
        String path = request.getRequestURI();
        Object[] fields = {kv("method", request.getMethod()), kv("path", path), kv("status", status), kv("durationMs", durationMs)};
        if (path.startsWith("/actuator")) {
            log.debug("Petición HTTP {} {} {} {}", fields);
        } else if (status >= SERVER_ERROR) {
            log.error("Petición HTTP {} {} {} {}", fields);
        } else if (durationMs > SLOW_REQUEST_MS) {
            log.warn("Petición HTTP lenta {} {} {} {}", fields);
        } else {
            log.info("Petición HTTP {} {} {} {}", fields);
        }
    }
}
