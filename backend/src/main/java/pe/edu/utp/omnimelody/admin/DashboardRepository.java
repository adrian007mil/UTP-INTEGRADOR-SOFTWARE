package pe.edu.utp.omnimelody.admin;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Consultas agregadas del panel de control y del reporte de ventas (RF-28). */
@Repository
public class DashboardRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public DashboardRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Kpis(BigDecimal ventasPeriodo, int pedidosPagados, BigDecimal ticketPromedio, int pedidosPendientes,
                       int productosActivos, int stockBajo) {
    }

    public record Alert(int id, int idProducto, String producto, int stockActual, int stockMinimo, Instant fechaAlerta) {
    }

    public record SaleRow(Instant fecha, int pedido, String cliente, String comprobante, String metodoPago,
                          BigDecimal subtotal, BigDecimal igv, BigDecimal envio, BigDecimal total) {
    }

    public Kpis kpis(DateRange range) {
        Map<String, Object> params = range(range);
        Map<String, Object> sales = jdbc.queryForMap("""
                SELECT COALESCE(SUM(total), 0) AS ventas, COUNT(*) AS pedidos FROM pedido
                WHERE estado = 'PAGADO' AND fecha_pedido >= :desde AND fecha_pedido < :hasta
                """, params);
        BigDecimal total = new BigDecimal(sales.get("ventas").toString());
        int paid = ((Number) sales.get("pedidos")).intValue();
        BigDecimal ticket = paid == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(paid), 2, RoundingMode.HALF_UP);
        return new Kpis(total, paid, ticket, count("""
                SELECT (SELECT COUNT(*) FROM pedido WHERE estado = 'PENDIENTE_PAGO') + (SELECT COUNT(*) FROM envio WHERE estado <> 'ENTREGADO')
                """), count("SELECT COUNT(*) FROM producto WHERE estado = 'A'"),
                count("SELECT COUNT(*) FROM inventario WHERE stock <= stock_minimo"));
    }

    public List<Alert> pendingAlerts() {
        return jdbc.query("""
                SELECT a.*, p.nombre FROM alerta_stock a JOIN producto p ON p.id_producto = a.id_producto
                WHERE a.estado = 'PENDIENTE' ORDER BY a.fecha_alerta DESC
                """, Map.of(), (rs, n) -> new Alert(rs.getInt("id_alerta"), rs.getInt("id_producto"), rs.getString("nombre"),
                rs.getInt("stock_actual"), rs.getInt("stock_minimo"), rs.getTimestamp("fecha_alerta").toInstant()));
    }

    public boolean attendAlert(int id) {
        return jdbc.update("UPDATE alerta_stock SET estado = 'ATENDIDA' WHERE id_alerta = :id", Map.of("id", id)) == 1;
    }

    public List<SaleRow> sales(DateRange range) {
        return jdbc.query("""
                SELECT p.fecha_pedido, p.id_pedido, CONCAT(u.nombres, ' ', u.apellidos) AS cliente, c.serie, c.numero,
                       p.metodo_pago, p.subtotal, p.igv, p.costo_envio, p.total
                FROM pedido p JOIN usuario u ON u.id_usuario = p.id_usuario LEFT JOIN comprobante c ON c.id_pedido = p.id_pedido
                WHERE p.estado = 'PAGADO' AND p.fecha_pedido >= :desde AND p.fecha_pedido < :hasta
                ORDER BY p.fecha_pedido, p.id_pedido
                """, range(range), (rs, n) -> new SaleRow(rs.getTimestamp("fecha_pedido").toInstant(), rs.getInt("id_pedido"),
                rs.getString("cliente"), rs.getString("serie") == null ? "" : rs.getString("serie") + "-" + "%08d".formatted(rs.getInt("numero")),
                rs.getString("metodo_pago"), rs.getBigDecimal("subtotal"), rs.getBigDecimal("igv"), rs.getBigDecimal("costo_envio"),
                rs.getBigDecimal("total")));
    }

    private int count(String sql) {
        Integer value = jdbc.queryForObject(sql, Map.of(), Integer.class);
        return value == null ? 0 : value;
    }

    private static Map<String, Object> range(DateRange range) {
        return Map.of("desde", Timestamp.from(range.start()), "hasta", Timestamp.from(range.endExclusive()));
    }
}
