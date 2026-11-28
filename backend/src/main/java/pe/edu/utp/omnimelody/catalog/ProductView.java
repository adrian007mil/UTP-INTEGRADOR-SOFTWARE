package pe.edu.utp.omnimelody.catalog;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Producto tal como lo consume la interfaz: mismos nombres de campo que el frontend usaba con
 * localStorage, para que las vistas no cambien al pasar a la API.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductView(
        int id,
        int idCategoria,
        int idMarca,
        String nombre,
        String descripcion,
        BigDecimal precio,
        BigDecimal precioAnterior,
        ProductType tipoProducto,
        String tipoInstrumento,
        String familia,
        String estado,
        Instant fechaCreacion,
        Integer stock,
        Integer stockMinimo,
        BrandRef marca,
        CategoryRef categoria,
        double calificacionPromedio,
        int totalResenas,
        String formato,
        Integer numeroPaginas,
        String urlArchivo,
        Integer duracionMin,
        String videoId,
        String videoTitulo,
        List<String> capitulos,
        @JsonIgnore Map<String, Object> presentacion) {

    public record BrandRef(int id, String nombre) {
    }

    public record CategoryRef(int id, String nombre, Integer idCategoriaPadre) {
    }

    /** Ícono, color, etiqueta y galería se publican como campos de primer nivel. */
    @JsonAnyGetter
    public Map<String, Object> presentacionPlana() {
        return presentacion;
    }

    @JsonIgnore
    public boolean isPhysical() {
        return tipoProducto == ProductType.FISICO;
    }
}
