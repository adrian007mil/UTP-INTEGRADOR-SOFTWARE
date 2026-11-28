package pe.edu.utp.omnimelody.admin;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import pe.edu.utp.omnimelody.catalog.ProductType;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** Reglas del formulario de producto (src/core/product-validators.js). Lógica pura: recibe los ids válidos. */
public final class ProductValidator {

    private static final int NAME_MIN = 3;
    private static final int NAME_MAX = 150;
    private static final int DESCRIPTION_MAX = 500;
    private static final Pattern PRICE = Pattern.compile("^\\d+(\\.\\d{1,2})?$");
    private static final Pattern INTEGER = Pattern.compile("^\\d+$");
    private static final Pattern YOUTUBE_ID = Pattern.compile("^[\\w-]{11}$");
    // Solo https o rutas propias: evita javascript: y URLs que rompan el atributo src.
    private static final Pattern SAFE_IMAGE = Pattern.compile("^(https://|assets/)[^\\s\"'<>]+$");

    private ProductValidator() {
    }

    public static ProductDraft validate(ProductDraft.Request raw, Set<Integer> categoryIds, Set<Integer> brandIds) {
        ProductDraft.Request r = raw == null ? new ProductDraft.Request(null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null) : raw;
        Map<String, String> errors = new LinkedHashMap<>();
        String name = clean(r.nombre());
        String description = clean(r.descripcion());
        String price = clean(r.precio());
        ProductType type = type(clean(r.tipoProducto()).toUpperCase());
        String image = clean(r.imagen());
        List<String> chapters = Arrays.stream(r.capitulos() == null ? new String[0] : r.capitulos().split("\n"))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
        if (name.length() < NAME_MIN || name.length() > NAME_MAX) {
            errors.put("nombre", "El nombre debe tener entre " + NAME_MIN + " y " + NAME_MAX + " caracteres");
        }
        if (description.length() > DESCRIPTION_MAX) {
            errors.put("descripcion", "Máximo " + DESCRIPTION_MAX + " caracteres");
        }
        if (!PRICE.matcher(price).matches() || new BigDecimal(price.isEmpty() ? "0" : price).signum() <= 0) {
            errors.put("precio", "El precio debe ser mayor que 0 y tener hasta 2 decimales");
        }
        if (type == null) {
            errors.put("tipoProducto", "Elige un tipo de producto");
        }
        Integer category = intOrNull(r.idCategoria());
        Integer brand = intOrNull(r.idMarca());
        if (category == null || !categoryIds.contains(category)) {
            errors.put("idCategoria", "Elige una categoría");
        }
        if (brand == null || !brandIds.contains(brand)) {
            errors.put("idMarca", "Elige una marca");
        }
        if (!image.isEmpty() && !SAFE_IMAGE.matcher(image).matches()) {
            errors.put("imagen", "Usa una URL https:// o una ruta assets/");
        }
        typeErrors(r, type, chapters, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException("Revisa los datos del producto", errors);
        }
        boolean physical = type == ProductType.FISICO;
        String label = clean(r.etiqueta());
        return new ProductDraft(name, description, new BigDecimal(price), type, category, brand, label.isEmpty() ? type.name() : label,
                image.isEmpty() ? null : image, physical ? intOrNull(r.stock()) : null, physical ? intOrNull(r.stockMinimo()) : null,
                physical ? null : clean(r.urlArchivo()), zeroIfNull(intOrNull(r.numeroPaginas())),
                type == ProductType.AUDIOVISUAL ? clean(r.videoId()) : null, zeroIfNull(intOrNull(r.duracionMin())), chapters);
    }

    private static void typeErrors(ProductDraft.Request r, ProductType type, List<String> chapters, Map<String, String> errors) {
        if (type == ProductType.FISICO) {
            if (intOrNull(r.stock()) == null) {
                errors.put("stock", "El stock es un número entero desde 0");
            }
            if (intOrNull(r.stockMinimo()) == null) {
                errors.put("stockMinimo", "El stock mínimo es un número entero desde 0");
            }
            return;
        }
        if (type == null) {
            return;
        }
        if (clean(r.urlArchivo()).isEmpty()) {
            errors.put("urlArchivo", "Indica la ruta del archivo descargable");
        }
        if (type == ProductType.AUDIOVISUAL && !YOUTUBE_ID.matcher(clean(r.videoId())).matches()) {
            errors.put("videoId", "El ID de YouTube tiene 11 caracteres");
        }
        if (type == ProductType.AUDIOVISUAL && chapters.isEmpty()) {
            errors.put("capitulos", "Escribe al menos un capítulo (uno por línea)");
        }
    }

    private static ProductType type(String value) {
        return Arrays.stream(ProductType.values()).filter(t -> t.name().equals(value)).findFirst().orElse(null);
    }

    private static Integer intOrNull(String value) {
        String text = clean(value);
        return INTEGER.matcher(text).matches() && text.length() < 10 ? Integer.valueOf(text) : null;
    }

    private static int zeroIfNull(Integer value) {
        return value == null ? 0 : value;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
