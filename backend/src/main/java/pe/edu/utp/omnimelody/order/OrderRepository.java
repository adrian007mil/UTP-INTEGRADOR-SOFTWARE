package pe.edu.utp.omnimelody.order;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pe.edu.utp.omnimelody.catalog.ProductType;
import pe.edu.utp.omnimelody.order.OrderViews.Order;
import pe.edu.utp.omnimelody.order.OrderViews.OrderLine;
import pe.edu.utp.omnimelody.order.OrderViews.OrderStatus;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptData;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptType;
import pe.edu.utp.omnimelody.payment.PaymentMethod;
import pe.edu.utp.omnimelody.pricing.OrderTotals;

@Repository
public class OrderRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public OrderRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record NewOrder(int userId, Integer idDireccion, String tipoCompra, String tipoEnvio, PaymentMethod metodoPago,
                           ReceiptData receipt, OrderTotals totals, Instant fecha) {
    }

    public int insert(NewOrder o) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("usuario", o.userId()).addValue("direccion", o.idDireccion()).addValue("tipoCompra", o.tipoCompra())
                .addValue("tipoEnvio", o.tipoEnvio()).addValue("metodo", o.metodoPago().name())
                .addValue("cTipo", o.receipt().tipo().name()).addValue("cRuc", o.receipt().ruc()).addValue("cRazon", o.receipt().razonSocial())
                .addValue("subtotal", o.totals().subtotal()).addValue("igv", o.totals().igv()).addValue("envio", o.totals().costoEnvio())
                .addValue("total", o.totals().total()).addValue("estado", OrderStatus.PENDIENTE_PAGO.name()).addValue("fecha", Timestamp.from(o.fecha()));
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO pedido (id_usuario, id_direccion, tipo_compra, tipo_envio, metodo_pago, comprobante_tipo, comprobante_ruc,
                    comprobante_razon_social, subtotal, igv, costo_envio, total, estado, fecha_pedido)
                VALUES (:usuario, :direccion, :tipoCompra, :tipoEnvio, :metodo, :cTipo, :cRuc, :cRazon, :subtotal, :igv, :envio,
                    :total, :estado, :fecha)
                """, params, keys, new String[] {"id_pedido"});
        return keys.getKeyAs(Number.class).intValue();
    }

    public void insertLine(int orderId, OrderLine line) {
        jdbc.update("""
                INSERT INTO detalle_pedido (id_pedido, id_producto, nombre, tipo_producto, cantidad, precio_unitario, subtotal)
                VALUES (:pedido, :producto, :nombre, :tipo, :cantidad, :precio, :subtotal)
                """, Map.of("pedido", orderId, "producto", line.idProducto(), "nombre", line.nombre(), "tipo", line.tipoProducto().name(),
                "cantidad", line.cantidad(), "precio", line.precioUnitario(), "subtotal", line.subtotal()));
    }

    public void updateStatus(int orderId, OrderStatus status) {
        jdbc.update("UPDATE pedido SET estado = :estado WHERE id_pedido = :id", Map.of("estado", status.name(), "id", orderId));
    }

    public Optional<Order> findById(int orderId) {
        return jdbc.query("SELECT * FROM pedido WHERE id_pedido = :id", Map.of("id", orderId), OrderRepository::mapOrder).stream().findFirst();
    }

    public List<Order> findByUser(int userId) {
        return jdbc.query("SELECT * FROM pedido WHERE id_usuario = :usuario ORDER BY fecha_pedido DESC, id_pedido DESC",
                Map.of("usuario", userId), OrderRepository::mapOrder);
    }

    public List<Order> findAll() {
        return jdbc.query("SELECT * FROM pedido ORDER BY fecha_pedido DESC, id_pedido DESC", Map.of(), OrderRepository::mapOrder);
    }

    public List<OrderLine> lines(int orderId) {
        return jdbc.query("SELECT * FROM detalle_pedido WHERE id_pedido = :pedido ORDER BY id_detalle", Map.of("pedido", orderId),
                OrderRepository::mapLine);
    }

    static Order mapOrder(ResultSet rs, int rowNum) throws SQLException {
        int direccion = rs.getInt("id_direccion");
        Integer idDireccion = rs.wasNull() ? null : direccion;
        ReceiptData receipt = new ReceiptData(ReceiptType.valueOf(rs.getString("comprobante_tipo")), rs.getString("comprobante_ruc"),
                rs.getString("comprobante_razon_social"));
        return new Order(rs.getInt("id_pedido"), rs.getInt("id_usuario"), idDireccion, rs.getTimestamp("fecha_pedido").toInstant(),
                rs.getBigDecimal("subtotal"), rs.getBigDecimal("igv"), rs.getBigDecimal("costo_envio"), rs.getBigDecimal("total"),
                OrderStatus.valueOf(rs.getString("estado")), rs.getString("tipo_compra"), rs.getString("tipo_envio"),
                PaymentMethod.valueOf(rs.getString("metodo_pago")), receipt);
    }

    public static OrderLine mapLine(ResultSet rs, int rowNum) throws SQLException {
        return new OrderLine(rs.getInt("id_detalle"), rs.getInt("id_pedido"), rs.getInt("id_producto"), rs.getString("nombre"),
                ProductType.valueOf(rs.getString("tipo_producto")), rs.getInt("cantidad"), rs.getBigDecimal("precio_unitario"),
                rs.getBigDecimal("subtotal"));
    }
}
