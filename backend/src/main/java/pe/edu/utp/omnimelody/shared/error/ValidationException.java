package pe.edu.utp.omnimelody.shared.error;

import java.util.Map;
import org.springframework.http.HttpStatus;

public class ValidationException extends DomainException {

    private final Map<String, String> fields;

    public ValidationException(String message, Map<String, String> fields) {
        super(message);
        this.fields = Map.copyOf(fields);
    }

    public ValidationException(String message) {
        this(message, Map.of());
    }

    @Override
    public Map<String, String> details() {
        return fields;
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.BAD_REQUEST;
    }

    @Override
    public String code() {
        return "ValidationError";
    }
}
