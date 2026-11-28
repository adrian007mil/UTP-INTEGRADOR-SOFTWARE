package pe.edu.utp.omnimelody.catalog;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Traduce los criterios del catálogo a una cláusula WHERE con parámetros nombrados.
 * Es puro: no ejecuta nada, así la construcción de la consulta se prueba sin base de datos.
 */
public final class ProductSearchQuery {

    private static final String ACTIVE = "p.estado = 'A'";

    private final List<String> conditions = new ArrayList<>(List.of(ACTIVE));
    private final Map<String, Object> params = new LinkedHashMap<>();
    private final String orderBy;

    private ProductSearchQuery(ProductCriteria criteria) {
        addText(criteria.texto());
        addEquals("(p.id_categoria = :idCategoria OR c.id_categoria_padre = :idCategoria)", "idCategoria", criteria.idCategoria());
        addEquals("p.id_marca = :idMarca", "idMarca", criteria.idMarca());
        addEquals("p.precio <= :precioMax", "precioMax", criteria.precioMax());
        addEquals("p.tipo_instrumento = :tipoInstrumento", "tipoInstrumento", blankToNull(criteria.tipoInstrumento()));
        addEquals("p.familia = :familia", "familia", blankToNull(criteria.familia()));
        addEquals("p.tipo_producto = :tipoProducto", "tipoProducto", criteria.tipoProducto() == null ? null : criteria.tipoProducto().name());
        addAvailability(criteria.disponibilidad());
        this.orderBy = (criteria.orden() == null ? ProductSort.DESTACADOS : criteria.orden()).orderBy();
    }

    public static ProductSearchQuery from(ProductCriteria criteria) {
        return new ProductSearchQuery(criteria);
    }

    public String where() {
        return String.join(" AND ", conditions);
    }

    public String orderBy() {
        return orderBy;
    }

    public Map<String, Object> params() {
        return Map.copyOf(params);
    }

    /** Minúsculas y sin tildes, igual que normalizeText del frontend. */
    static String normalize(String text) {
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private void addText(String texto) {
        String normalized = texto == null ? "" : normalize(texto);
        if (normalized.isEmpty()) {
            return;
        }
        conditions.add("LOWER(CONCAT(p.nombre, ' ', c.nombre, ' ', m.nombre)) LIKE :texto");
        params.put("texto", "%" + escapeLike(normalized) + "%");
    }

    private void addEquals(String condition, String name, Object value) {
        if (value == null) {
            return;
        }
        conditions.add(condition);
        params.put(name, value);
    }

    private void addAvailability(Availability availability) {
        if (availability == Availability.EN_STOCK) {
            conditions.add("(p.tipo_producto <> 'FISICO' OR i.stock > 0)");
        } else if (availability == Availability.AGOTADO) {
            conditions.add("(p.tipo_producto = 'FISICO' AND i.stock = 0)");
        }
    }

    // Un % o _ escrito por el usuario debe buscarse literal, no como comodín de LIKE.
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
