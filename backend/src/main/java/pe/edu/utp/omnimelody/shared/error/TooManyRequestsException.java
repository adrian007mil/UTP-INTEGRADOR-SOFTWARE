package pe.edu.utp.omnimelody.shared.error;

import java.time.Duration;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Se superó un límite de intentos; el cliente puede reintentar cuando pase {@link #retryAfter()}. */
public class TooManyRequestsException extends DomainException {

    private final Duration retryAfter;

    public TooManyRequestsException(String message, Duration retryAfter) {
        super(message);
        this.retryAfter = retryAfter;
    }

    public Duration retryAfter() {
        return retryAfter;
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.TOO_MANY_REQUESTS;
    }

    @Override
    public String code() {
        return "TooManyRequestsError";
    }

    @Override
    public Map<String, String> details() {
        return Map.of("reintentarEnSegundos", String.valueOf(retryAfter.toSeconds()));
    }
}
