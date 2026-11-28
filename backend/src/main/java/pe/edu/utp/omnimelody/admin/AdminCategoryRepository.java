package pe.edu.utp.omnimelody.admin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pe.edu.utp.omnimelody.catalog.Category;

@Repository
public class AdminCategoryRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public AdminCategoryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Category> findAll() {
        return jdbc.query("SELECT * FROM categoria ORDER BY id_categoria", Map.of(), (rs, n) -> new Category(rs.getInt("id_categoria"),
                rs.getString("nombre"), rs.getString("descripcion"), (Integer) rs.getObject("id_categoria_padre", Integer.class),
                rs.getString("estado"), null));
    }

    public Optional<Category> findById(int id) {
        return findAll().stream().filter(c -> c.id() == id).findFirst();
    }

    public Map<Integer, Integer> productCounts() {
        Map<Integer, Integer> counts = new HashMap<>();
        jdbc.query("SELECT id_categoria, COUNT(*) AS total FROM producto GROUP BY id_categoria", Map.of(), rs -> {
            counts.put(rs.getInt("id_categoria"), rs.getInt("total"));
        });
        return counts;
    }

    public int insert(String nombre, String descripcion, Integer parentId) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("INSERT INTO categoria (nombre, descripcion, id_categoria_padre) VALUES (:nombre, :descripcion, :padre)",
                new MapSqlParameterSource().addValue("nombre", nombre).addValue("descripcion", descripcion).addValue("padre", parentId),
                keys, new String[] {"id_categoria"});
        return keys.getKeyAs(Number.class).intValue();
    }

    public void update(int id, String nombre, String descripcion) {
        jdbc.update("UPDATE categoria SET nombre = :nombre, descripcion = :descripcion WHERE id_categoria = :id",
                Map.of("nombre", nombre, "descripcion", descripcion, "id", id));
    }

    public boolean inUse(int id) {
        Integer count = jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM producto WHERE id_categoria = :id) + (SELECT COUNT(*) FROM categoria WHERE id_categoria_padre = :id)
                """, Map.of("id", id), Integer.class);
        return count != null && count > 0;
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM categoria WHERE id_categoria = :id", Map.of("id", id));
    }
}
