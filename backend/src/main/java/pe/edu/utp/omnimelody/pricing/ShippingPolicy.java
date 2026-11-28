package pe.edu.utp.omnimelody.pricing;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** RF-17: envío gratis si todo es digital; tarifa plana para Lima Metropolitana y Callao y otra para provincias. */
public final class ShippingPolicy {

    public static final BigDecimal LIMA_CALLAO = Money.round(new BigDecimal("15"));
    public static final BigDecimal PROVINCIA = Money.round(new BigDecimal("25"));
    private static final Set<String> METROPOLITAN = Set.of("Lima", "Callao");

    private ShippingPolicy() {
    }

    public static boolean hasPhysical(List<PricedLine> lines) {
        return lines.stream().anyMatch(PricedLine::isPhysical);
    }

    public static BigDecimal cost(List<PricedLine> lines, String department) {
        if (!hasPhysical(lines)) {
            return Money.zero();
        }
        if (!PeruDepartments.isValid(department)) {
            throw new ValidationException("Elige una dirección de envío válida", Map.of("departamento", "Selecciona un departamento"));
        }
        return METROPOLITAN.contains(department) ? LIMA_CALLAO : PROVINCIA;
    }
}
