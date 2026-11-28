package pe.edu.utp.omnimelody.inventory;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public InventoryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Bloquea las filas de inventario hasta el fin de la transacción (SELECT ... FOR UPDATE): dos clientes
     * que compran la última unidad a la vez se atienden en orden y el segundo ve el stock ya descontado.
     */
    public Map<Integer, StockLevel> lock(Collection<Integer> productIds) {
        Map<Integer, StockLevel> levels = new HashMap<>();
        if (productIds.isEmpty()) {
            return levels;
        }
        jdbc.query("""
                SELECT id_producto, stock, stock_minimo FROM inventario
                WHERE id_producto IN (:ids) ORDER BY id_producto FOR UPDATE
                """, Map.of("ids", productIds),
                rs -> {
                    levels.put(rs.getInt("id_producto"), new StockLevel(rs.getInt("stock"), rs.getInt("stock_minimo")));
                });
        return levels;
    }

    /** Descuenta solo si alcanza; devuelve false si otro pedido ya tomó las unidades. */
    public boolean discount(int productId, int quantity, Instant now) {
        return jdbc.update("""
                UPDATE inventario SET stock = stock - :cantidad, fecha_actualizacion = :fecha
                WHERE id_producto = :id AND stock >= :cantidad
                """, Map.of("cantidad", quantity, "fecha", Timestamp.from(now), "id", productId)) == 1;
    }

    public StockLevel current(int productId) {
        return jdbc.queryForObject("SELECT stock, stock_minimo FROM inventario WHERE id_producto = :id", Map.of("id", productId),
                (rs, n) -> new StockLevel(rs.getInt("stock"), rs.getInt("stock_minimo")));
    }

    public boolean hasPendingAlert(int productId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM alerta_stock WHERE id_producto = :id AND estado = 'PENDIENTE'",
                Map.of("id", productId), Integer.class);
        return count != null && count > 0;
    }

    public void openAlert(int productId, StockLevel level, Instant now) {
        jdbc.update("""
                INSERT INTO alerta_stock (id_producto, stock_actual, stock_minimo, fecha_alerta, estado)
                VALUES (:id, :stock, :minimo, :fecha, 'PENDIENTE')
                """, Map.of("id", productId, "stock", level.stock(), "minimo", level.minimo(), "fecha", Timestamp.from(now)));
    }

    public void closeAlerts(int productId) {
        jdbc.update("UPDATE alerta_stock SET estado = 'ATENDIDA' WHERE id_producto = :id AND estado = 'PENDIENTE'", Map.of("id", productId));
    }
}
