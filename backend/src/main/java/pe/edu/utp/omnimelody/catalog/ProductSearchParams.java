package pe.edu.utp.omnimelody.catalog;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Set;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/**
 * Parámetros de consulta tal como llegan por HTTP. El frontend envía "" o "todos" para "sin filtro",
 * así que esos valores se descartan antes de convertir a tipos de dominio.
 */
public record ProductSearchParams(
        String texto, String idCategoria, String idMarca, String precioMax, String disponibilidad,
        String tipoInstrumento, String familia, String tipoProducto, String orden) {

    private static final Set<String> ANY = Set.of("", "todos");
    private static final int MAX_TEXT_LENGTH = 100;

    public ProductCriteria toCriteria() {
        if (texto != null && texto.length() > MAX_TEXT_LENGTH) {
            throw new ValidationException("La búsqueda no puede superar " + MAX_TEXT_LENGTH + " caracteres");
        }
        return new ProductCriteria(texto, positiveInt(idCategoria, "La categoría"), positiveInt(idMarca, "La marca"),
                price(precioMax), isAny(disponibilidad) ? null : Availability.fromParam(disponibilidad),
                isAny(tipoInstrumento) ? null : tipoInstrumento, isAny(familia) ? null : familia,
                productType(tipoProducto), ProductSort.fromParam(orden));
    }

    private static boolean isAny(String value) {
        return value == null || ANY.contains(value.trim().toLowerCase());
    }

    private static Integer positiveInt(String value, String label) {
        if (isAny(value)) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed > 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            // Se reporta abajo con un mensaje para el usuario.
        }
        throw new ValidationException(label + " no es válida");
    }

    private static BigDecimal price(String value) {
        if (isAny(value)) {
            return null;
        }
        try {
            BigDecimal parsed = new BigDecimal(value.trim());
            if (parsed.signum() >= 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            // Se reporta abajo con un mensaje para el usuario.
        }
        throw new ValidationException("El precio máximo debe ser un número positivo");
    }

    private static ProductType productType(String value) {
        if (isAny(value)) {
            return null;
        }
        return Arrays.stream(ProductType.values()).filter(t -> t.name().equals(value)).findFirst()
                .orElseThrow(() -> new ValidationException("Tipo de producto no válido"));
    }
}
