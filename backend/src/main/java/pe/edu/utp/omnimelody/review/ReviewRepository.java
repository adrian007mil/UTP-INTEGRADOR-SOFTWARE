package pe.edu.utp.omnimelody.review;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ReviewRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ReviewRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Review(int id, int idProducto, int idUsuario, int calificacion, String comentario, Instant fechaResena) {
    }

    public record ReviewWithAuthor(Review resena, String autor) {
    }

    /** El autor se muestra como "Nombre A." para no publicar el apellido completo de un cliente. */
    public List<ReviewWithAuthor> findByProduct(int productId) {
        return jdbc.query("""
                SELECT r.*, u.nombres, u.apellidos FROM resena r JOIN usuario u ON u.id_usuario = r.id_usuario
                WHERE r.id_producto = :producto ORDER BY r.fecha DESC, r.id_resena DESC
                """, Map.of("producto", productId), (rs, n) -> new ReviewWithAuthor(
                new Review(rs.getInt("id_resena"), rs.getInt("id_producto"), rs.getInt("id_usuario"), rs.getInt("calificacion"),
                        rs.getString("comentario"), rs.getTimestamp("fecha").toInstant()),
                rs.getString("nombres") + " " + rs.getString("apellidos").charAt(0) + "."));
    }

    public boolean exists(int userId, int productId) {
        return count("SELECT COUNT(*) FROM resena WHERE id_usuario = :usuario AND id_producto = :producto", userId, productId) > 0;
    }

    public boolean hasPaidPurchase(int userId, int productId) {
        return count("""
                SELECT COUNT(*) FROM detalle_pedido d JOIN pedido p ON p.id_pedido = d.id_pedido
                WHERE p.id_usuario = :usuario AND d.id_producto = :producto AND p.estado = 'PAGADO'
                """, userId, productId) > 0;
    }

    public int insert(int userId, int productId, int rating, String comment, Instant now) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO resena (id_producto, id_usuario, calificacion, comentario, fecha)
                VALUES (:producto, :usuario, :calificacion, :comentario, :fecha)
                """, new MapSqlParameterSource().addValue("producto", productId).addValue("usuario", userId).addValue("calificacion", rating)
                .addValue("comentario", comment).addValue("fecha", Timestamp.from(now)), keys, new String[] {"id_resena"});
        return keys.getKeyAs(Number.class).intValue();
    }

    private int count(String sql, int userId, int productId) {
        Integer value = jdbc.queryForObject(sql, Map.of("usuario", userId, "producto", productId), Integer.class);
        return value == null ? 0 : value;
    }
}
