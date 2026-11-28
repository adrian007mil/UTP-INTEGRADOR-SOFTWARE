package pe.edu.utp.omnimelody.cart;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CartRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public CartRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<CartView.Item> items(int userId) {
        return jdbc.query("""
                SELECT d.id_producto, d.cantidad FROM detalle_carrito d JOIN carrito c ON c.id_carrito = d.id_carrito
                WHERE c.id_usuario = :usuario ORDER BY d.id_producto
                """, Map.of("usuario", userId), (rs, n) -> new CartView.Item(rs.getInt("id_producto"), rs.getInt("cantidad")));
    }

    public void put(int userId, int productId, int quantity, Instant now) {
        int cartId = ensureCart(userId, now);
        Map<String, Object> params = Map.of("carrito", cartId, "producto", productId, "cantidad", quantity);
        int updated = jdbc.update("UPDATE detalle_carrito SET cantidad = :cantidad WHERE id_carrito = :carrito AND id_producto = :producto", params);
        if (updated == 0) {
            jdbc.update("INSERT INTO detalle_carrito (id_carrito, id_producto, cantidad) VALUES (:carrito, :producto, :cantidad)", params);
        }
    }

    public void remove(int userId, int productId) {
        jdbc.update("""
                DELETE FROM detalle_carrito WHERE id_producto = :producto
                  AND id_carrito = (SELECT id_carrito FROM carrito WHERE id_usuario = :usuario)
                """, Map.of("usuario", userId, "producto", productId));
    }

    public void clear(int userId) {
        jdbc.update("DELETE FROM detalle_carrito WHERE id_carrito = (SELECT id_carrito FROM carrito WHERE id_usuario = :usuario)",
                Map.of("usuario", userId));
    }

    /** Serializa dos checkouts simultáneos del mismo cliente (doble clic, dos pestañas). */
    public void lock(int userId, Instant now) {
        ensureCart(userId, now);
        jdbc.queryForList("SELECT id_carrito FROM carrito WHERE id_usuario = :usuario FOR UPDATE", Map.of("usuario", userId), Integer.class);
    }

    private int ensureCart(int userId, Instant now) {
        Map<String, Object> params = Map.of("usuario", userId, "fecha", Timestamp.from(now));
        if (jdbc.update("UPDATE carrito SET fecha_actualizacion = :fecha WHERE id_usuario = :usuario", params) == 0) {
            jdbc.update("INSERT INTO carrito (id_usuario, fecha_actualizacion) VALUES (:usuario, :fecha)", params);
        }
        return jdbc.queryForObject("SELECT id_carrito FROM carrito WHERE id_usuario = :usuario", params, Integer.class);
    }
}
