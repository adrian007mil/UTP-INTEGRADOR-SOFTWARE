package pe.edu.utp.omnimelody.catalog;

import java.math.BigDecimal;

/** Criterios de búsqueda y filtrado del catálogo (RF-09, RF-10), ya convertidos a tipos de dominio. */
public record ProductCriteria(
        String texto,
        Integer idCategoria,
        Integer idMarca,
        BigDecimal precioMax,
        Availability disponibilidad,
        String tipoInstrumento,
        String familia,
        ProductType tipoProducto,
        ProductSort orden) {

    public static ProductCriteria none() {
        return new ProductCriteria(null, null, null, null, null, null, null, null, ProductSort.DESTACADOS);
    }
}
