package pe.edu.utp.omnimelody.admin;

import java.math.BigDecimal;
import java.util.List;
import pe.edu.utp.omnimelody.catalog.ProductType;

/**
 * Producto ya validado, listo para guardar. Los campos de tipo solo tienen valor cuando aplican:
 * stock para FISICO, archivo para DIGITAL y AUDIOVISUAL, video y capítulos para AUDIOVISUAL.
 */
public record ProductDraft(
        String nombre, String descripcion, BigDecimal precio, ProductType tipoProducto, int idCategoria, int idMarca,
        String etiqueta, String imagen,
        Integer stock, Integer stockMinimo,
        String urlArchivo, int numeroPaginas,
        String videoId, int duracionMin, List<String> capitulos) {

    /** El formulario envía todo como texto, igual que el formulario HTML del frontend. */
    public record Request(String nombre, String descripcion, String precio, String tipoProducto, String idCategoria,
                          String idMarca, String stock, String stockMinimo, String imagen, String urlArchivo, String videoId,
                          String numeroPaginas, String duracionMin, String etiqueta, String capitulos) {
    }
}
