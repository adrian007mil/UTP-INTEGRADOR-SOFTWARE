package pe.edu.utp.omnimelody.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
public class ProductRepository {

    private static final String BASE_SELECT = """
            SELECT p.*, c.nombre AS categoria_nombre, c.id_categoria_padre, m.nombre AS marca_nombre,
                   i.stock, i.stock_minimo,
                   d.formato AS d_formato, d.numero_paginas, d.url_archivo AS d_url,
                   a.formato AS a_formato, a.duracion_min, a.url_archivo AS a_url, a.video_id, a.video_titulo, a.capitulos,
                   COALESCE(r.promedio, 0) AS promedio, COALESCE(r.total, 0) AS total_resenas
            FROM producto p
            JOIN categoria c ON c.id_categoria = p.id_categoria
            JOIN marca m ON m.id_marca = p.id_marca
            LEFT JOIN inventario i ON i.id_producto = p.id_producto
            LEFT JOIN producto_digital d ON d.id_producto = p.id_producto
            LEFT JOIN material_audiovisual a ON a.id_producto = p.id_producto
            LEFT JOIN (SELECT id_producto, AVG(calificacion) AS promedio, COUNT(*) AS total
                       FROM resena GROUP BY id_producto) r ON r.id_producto = p.id_producto
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final ProductRowMapper mapper;

    public ProductRepository(NamedParameterJdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.mapper = new ProductRowMapper(json);
    }

    public List<ProductView> search(ProductCriteria criteria) {
        ProductSearchQuery query = ProductSearchQuery.from(criteria);
        String sql = BASE_SELECT + " WHERE " + query.where() + " ORDER BY " + query.orderBy();
        return jdbc.query(sql, query.params(), mapper);
    }

    /** Todo el catálogo, incluidos los deshabilitados: lo usa la administración. */
    public List<ProductView> findAll() {
        return jdbc.query(BASE_SELECT + " ORDER BY p.id_producto", Map.of(), mapper);
    }

    /** Incluye productos dados de baja: el carrito debe poder decir "ya no está disponible". */
    public List<ProductView> findByIds(Collection<Integer> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.query(BASE_SELECT + " WHERE p.id_producto IN (:ids)", Map.of("ids", ids), mapper);
    }

    public Optional<ProductView> findActiveById(int id) {
        String sql = BASE_SELECT + " WHERE p.id_producto = :id AND p.estado = 'A'";
        return jdbc.query(sql, Map.of("id", id), mapper).stream().findFirst();
    }
}
