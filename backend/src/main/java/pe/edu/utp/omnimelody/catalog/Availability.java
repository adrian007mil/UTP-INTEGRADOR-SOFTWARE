package pe.edu.utp.omnimelody.catalog;

import java.util.Arrays;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** Filtro de disponibilidad del catálogo (RF-10). Solo los productos físicos pueden agotarse. */
public enum Availability {
    EN_STOCK("en-stock"), AGOTADO("agotado");

    private final String param;

    Availability(String param) {
        this.param = param;
    }

    public static Availability fromParam(String value) {
        return Arrays.stream(values()).filter(a -> a.param.equals(value)).findFirst()
                .orElseThrow(() -> new ValidationException("Disponibilidad no válida: usa en-stock o agotado"));
    }
}
