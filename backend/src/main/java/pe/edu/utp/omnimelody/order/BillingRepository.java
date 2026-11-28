package pe.edu.utp.omnimelody.order;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pe.edu.utp.omnimelody.order.OrderViews.Payment;
import pe.edu.utp.omnimelody.order.OrderViews.Receipt;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptType;
import pe.edu.utp.omnimelody.payment.PaymentMethod;
import pe.edu.utp.omnimelody.payment.PaymentResult;
import pe.edu.utp.omnimelody.payment.PaymentStatus;

/** Pagos y comprobantes (RF-19, RF-20). */
@Repository
public class BillingRepository {

    private static final String NUMBER_FORMAT = "%08d";
    private final NamedParameterJdbcTemplate jdbc;

    public BillingRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insertPayment(int orderId, PaymentMethod method, BigDecimal amount, PaymentResult result, Instant now) {
        jdbc.update("""
                INSERT INTO pago (id_pedido, metodo_pago, monto, estado, id_transaccion, respuesta, fecha_pago)
                VALUES (:pedido, :metodo, :monto, :estado, :transaccion, :respuesta, :fecha)
                """, Map.of("pedido", orderId, "metodo", method.name(), "monto", amount, "estado", result.estado().name(),
                "transaccion", result.idTransaccion(), "respuesta", result.respuesta(), "fecha", Timestamp.from(now)));
    }

    public void approvePayment(int orderId, String respuesta) {
        jdbc.update("UPDATE pago SET estado = 'APROBADO', respuesta = :respuesta WHERE id_pedido = :pedido",
                Map.of("pedido", orderId, "respuesta", respuesta));
    }

    public Optional<Payment> findPayment(int orderId) {
        return jdbc.query("SELECT * FROM pago WHERE id_pedido = :pedido", Map.of("pedido", orderId), (rs, n) -> new Payment(
                rs.getInt("id_pago"), rs.getInt("id_pedido"), PaymentMethod.valueOf(rs.getString("metodo_pago")), rs.getBigDecimal("monto"),
                rs.getTimestamp("fecha_pago").toInstant(), PaymentStatus.valueOf(rs.getString("estado")),
                rs.getString("id_transaccion"), rs.getString("respuesta"))).stream().findFirst();
    }

    /**
     * La numeración es correlativa por serie. Se lee con FOR UPDATE dentro de la transacción y la
     * restricción UNIQUE (serie, numero) impide en último caso dos comprobantes con el mismo número.
     */
    public int insertReceipt(int orderId, ReceiptType type, String serie, String documento, String razonSocial, BigDecimal amount, Instant now) {
        int last = jdbc.queryForList("SELECT numero FROM comprobante WHERE serie = :serie ORDER BY numero DESC LIMIT 1 FOR UPDATE",
                Map.of("serie", serie), Integer.class).stream().findFirst().orElse(0);
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("pedido", orderId).addValue("tipo", type.name())
                .addValue("serie", serie).addValue("numero", last + 1).addValue("documento", documento)
                .addValue("razon", razonSocial).addValue("monto", amount).addValue("fecha", Timestamp.from(now));
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO comprobante (id_pedido, tipo, serie, numero, documento_cliente, razon_social, monto, fecha_emision)
                VALUES (:pedido, :tipo, :serie, :numero, :documento, :razon, :monto, :fecha)
                """, params, keys, new String[] {"id_comprobante"});
        return keys.getKeyAs(Number.class).intValue();
    }

    public Optional<Receipt> findReceiptByOrder(int orderId) {
        return jdbc.query("SELECT * FROM comprobante WHERE id_pedido = :pedido", Map.of("pedido", orderId), BillingRepository::mapReceipt)
                .stream().findFirst();
    }

    public Optional<Receipt> findReceipt(int receiptId) {
        return jdbc.query("SELECT * FROM comprobante WHERE id_comprobante = :id", Map.of("id", receiptId), BillingRepository::mapReceipt)
                .stream().findFirst();
    }

    private static Receipt mapReceipt(ResultSet rs, int rowNum) throws SQLException {
        return new Receipt(rs.getInt("id_comprobante"), rs.getInt("id_pedido"), ReceiptType.valueOf(rs.getString("tipo")),
                rs.getString("serie"), String.format(NUMBER_FORMAT, rs.getInt("numero")), rs.getTimestamp("fecha_emision").toInstant(),
                rs.getBigDecimal("monto"), rs.getString("documento_cliente"), rs.getString("razon_social"));
    }
}
