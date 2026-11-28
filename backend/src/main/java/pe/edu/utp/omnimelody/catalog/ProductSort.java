package pe.edu.utp.omnimelody.catalog;

import java.util.Arrays;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** Órdenes permitidos. La cláusula SQL sale de esta lista cerrada, nunca del texto que envía el cliente. */
public enum ProductSort {
    DESTACADOS("destacados", "p.id_producto"),
    PRECIO_ASC("precio-asc", "p.precio ASC, p.id_producto"),
    PRECIO_DESC("precio-desc", "p.precio DESC, p.id_producto"),
    NOMBRE("nombre", "p.nombre ASC, p.id_producto");

    private final String param;
    private final String orderBy;

    ProductSort(String param, String orderBy) {
        this.param = param;
        this.orderBy = orderBy;
    }

    public String orderBy() {
        return orderBy;
    }

    public static ProductSort fromParam(String value) {
        if (value == null || value.isBlank()) {
            return DESTACADOS;
        }
        return Arrays.stream(values()).filter(s -> s.param.equals(value)).findFirst()
                .orElseThrow(() -> new ValidationException("Orden no válido: " + value));
    }
}
