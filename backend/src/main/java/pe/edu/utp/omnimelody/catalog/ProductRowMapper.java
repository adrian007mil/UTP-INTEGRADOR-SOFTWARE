package pe.edu.utp.omnimelody.catalog;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.RowMapper;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Convierte una fila de ProductRepository.BASE_SELECT en la vista que consume la interfaz. */
class ProductRowMapper implements RowMapper<ProductView> {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() { };
    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() { };
    private static final int RATING_SCALE = 10;

    private final ObjectMapper json;

    ProductRowMapper(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public ProductView mapRow(ResultSet rs, int rowNum) throws SQLException {
        ProductType type = ProductType.valueOf(rs.getString("tipo_producto"));
        boolean physical = type == ProductType.FISICO;
        boolean course = type == ProductType.AUDIOVISUAL;
        return new ProductView(
                rs.getInt("id_producto"), rs.getInt("id_categoria"), rs.getInt("id_marca"),
                rs.getString("nombre"), rs.getString("descripcion"),
                rs.getBigDecimal("precio"), rs.getBigDecimal("precio_anterior"), type,
                rs.getString("tipo_instrumento"), rs.getString("familia"), rs.getString("estado"),
                rs.getTimestamp("fecha_creacion").toInstant(),
                physical ? rs.getInt("stock") : null, physical ? rs.getInt("stock_minimo") : null,
                new ProductView.BrandRef(rs.getInt("id_marca"), rs.getString("marca_nombre")),
                new ProductView.CategoryRef(rs.getInt("id_categoria"), rs.getString("categoria_nombre"), nullableInt(rs, "id_categoria_padre")),
                rounded(rs.getDouble("promedio")), rs.getInt("total_resenas"),
                course ? rs.getString("a_formato") : rs.getString("d_formato"),
                nullableInt(rs, "numero_paginas"),
                course ? rs.getString("a_url") : rs.getString("d_url"),
                nullableInt(rs, "duracion_min"), rs.getString("video_id"), rs.getString("video_titulo"),
                course ? json.readValue(rs.getString("capitulos"), STRINGS) : null,
                json.readValue(rs.getString("presentacion"), MAP));
    }

    private static Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static double rounded(double average) {
        return Math.round(average * RATING_SCALE) / (double) RATING_SCALE;
    }
}
