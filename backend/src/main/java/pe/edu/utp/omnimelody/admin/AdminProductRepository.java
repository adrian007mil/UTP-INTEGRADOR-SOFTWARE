package pe.edu.utp.omnimelody.admin;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

/** Escritura del catálogo para el administrador: producto, su subtipo (digital o audiovisual) e inventario. */
@Repository
public class AdminProductRepository {

    private static final List<String> DEPENDENT_TABLES = List.of("alerta_stock", "inventario", "producto_digital",
            "material_audiovisual", "detalle_carrito");

    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper json;

    public AdminProductRepository(NamedParameterJdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public int insert(ProductDraft d, Map<String, Object> presentation, Instant now) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO producto (id_categoria, id_marca, nombre, descripcion, precio, tipo_producto, presentacion, fecha_creacion)
                VALUES (:categoria, :marca, :nombre, :descripcion, :precio, :tipo, :presentacion, :fecha)
                """, common(d, presentation).addValue("tipo", d.tipoProducto().name()).addValue("fecha", Timestamp.from(now)),
                keys, new String[] {"id_producto"});
        int id = keys.getKeyAs(Number.class).intValue();
        saveSubtype(id, d);
        return id;
    }

    public void update(int id, ProductDraft d, Map<String, Object> presentation) {
        jdbc.update("""
                UPDATE producto SET id_categoria = :categoria, id_marca = :marca, nombre = :nombre, descripcion = :descripcion,
                    precio = :precio, presentacion = :presentacion WHERE id_producto = :id
                """, common(d, presentation).addValue("id", id));
        saveSubtype(id, d);
    }

    public void saveStock(int id, int stock, int minimum, Instant now) {
        Map<String, Object> params = Map.of("id", id, "stock", stock, "minimo", minimum, "fecha", Timestamp.from(now));
        if (jdbc.update("UPDATE inventario SET stock = :stock, stock_minimo = :minimo, fecha_actualizacion = :fecha WHERE id_producto = :id", params) == 0) {
            jdbc.update("INSERT INTO inventario (id_producto, stock, stock_minimo, fecha_actualizacion) VALUES (:id, :stock, :minimo, :fecha)", params);
        }
    }

    public void setActive(int id, boolean active) {
        jdbc.update("UPDATE producto SET estado = :estado WHERE id_producto = :id", Map.of("estado", active ? "A" : "I", "id", id));
    }

    public boolean hasSales(int id) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM detalle_pedido WHERE id_producto = :id", Map.of("id", id), Integer.class);
        return count != null && count > 0;
    }

    /** Solo para productos sin ventas; los nombres de tabla vienen de una lista fija, nunca del cliente. */
    public void delete(int id) {
        DEPENDENT_TABLES.forEach(table -> jdbc.update("DELETE FROM " + table + " WHERE id_producto = :id", Map.of("id", id)));
        jdbc.update("DELETE FROM producto WHERE id_producto = :id", Map.of("id", id));
    }

    private void saveSubtype(int id, ProductDraft d) {
        Map<String, Object> params = Map.of("id", id);
        jdbc.update("DELETE FROM producto_digital WHERE id_producto = :id", params);
        jdbc.update("DELETE FROM material_audiovisual WHERE id_producto = :id", params);
        switch (d.tipoProducto()) {
            case DIGITAL -> jdbc.update("""
                    INSERT INTO producto_digital (id_producto, formato, numero_paginas, url_archivo) VALUES (:id, 'PDF', :paginas, :url)
                    """, Map.of("id", id, "paginas", d.numeroPaginas(), "url", d.urlArchivo()));
            case AUDIOVISUAL -> jdbc.update("""
                    INSERT INTO material_audiovisual (id_producto, formato, duracion_min, url_archivo, video_id, video_titulo, capitulos)
                    VALUES (:id, 'VIDEO + PDF', :duracion, :url, :video, :titulo, :capitulos)
                    """, Map.of("id", id, "duracion", d.duracionMin(), "url", d.urlArchivo(), "video", d.videoId(),
                    "titulo", d.nombre(), "capitulos", json.writeValueAsString(d.capitulos())));
            case FISICO -> {
                // Los productos físicos guardan su stock en inventario (saveStock).
            }
        }
    }

    private MapSqlParameterSource common(ProductDraft d, Map<String, Object> presentation) {
        return new MapSqlParameterSource().addValue("categoria", d.idCategoria()).addValue("marca", d.idMarca())
                .addValue("nombre", d.nombre()).addValue("descripcion", d.descripcion()).addValue("precio", d.precio())
                .addValue("presentacion", json.writeValueAsString(presentation));
    }
}
