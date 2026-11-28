package pe.edu.utp.omnimelody.payment;

import java.util.Map;
import org.springframework.http.HttpStatus;
import pe.edu.utp.omnimelody.shared.error.DomainException;

public class PaymentDeclinedException extends DomainException {

    private final String reason;

    public PaymentDeclinedException(String reason) {
        super("El pago fue rechazado");
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }

    @Override
    public Map<String, String> details() {
        return Map.of("motivo", reason);
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.PAYMENT_REQUIRED;
    }

    @Override
    public String code() {
        return "PaymentDeclinedError";
    }
}
