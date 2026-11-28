package pe.edu.utp.omnimelody.payment;

import java.math.BigDecimal;
import java.util.Map;

/** Abstracción de la pasarela: cambiar a una real no toca el checkout (inversión de dependencias). */
public interface PaymentGateway {

    PaymentResult authorize(PaymentMethod method, Map<String, String> details, BigDecimal amount);
}
