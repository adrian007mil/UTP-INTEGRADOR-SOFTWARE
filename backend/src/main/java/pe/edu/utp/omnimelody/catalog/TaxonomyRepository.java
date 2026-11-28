package pe.edu.utp.omnimelody.catalog;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Categorías y marcas: las dos clasificaciones del catálogo. */
@Repository
public class TaxonomyRepository {

    private final JdbcTemplate jdbc;

    public TaxonomyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Category> findActiveCategories() {
        return jdbc.query("""
                SELECT id_categoria, nombre, descripcion, id_categoria_padre, estado
                FROM categoria WHERE estado = 'A' ORDER BY id_categoria
                """, (rs, n) -> new Category(rs.getInt("id_categoria"), rs.getString("nombre"), rs.getString("descripcion"),
                (Integer) rs.getObject("id_categoria_padre", Integer.class), rs.getString("estado"), null));
    }

    public List<Brand> findActiveBrands() {
        return jdbc.query("SELECT id_marca, nombre, estado FROM marca WHERE estado = 'A' ORDER BY nombre",
                (rs, n) -> new Brand(rs.getInt("id_marca"), rs.getString("nombre"), rs.getString("estado")));
    }
}
