package pe.edu.utp.omnimelody.order;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pe.edu.utp.omnimelody.order.OrderViews.Shipment;
import pe.edu.utp.omnimelody.order.OrderViews.TrackingEvent;

/** Envíos físicos y su historial de seguimiento (RF-23). */
@Repository
public class ShipmentRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ShipmentRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int create(int orderId, String courier, String estado) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("INSERT INTO envio (id_pedido, empresa, estado) VALUES (:pedido, :empresa, :estado)",
                new MapSqlParameterSource().addValue("pedido", orderId).addValue("empresa", courier).addValue("estado", estado),
                keys, new String[] {"id_envio"});
        return keys.getKeyAs(Number.class).intValue();
    }

    public void addEvent(int shipmentId, String estado, String descripcion, Instant now) {
        jdbc.update("""
                INSERT INTO seguimiento_envio (id_envio, estado, descripcion, fecha_registro)
                VALUES (:envio, :estado, :descripcion, :fecha)
                """, Map.of("envio", shipmentId, "estado", estado, "descripcion", descripcion, "fecha", Timestamp.from(now)));
    }

    /** ENVIADO asigna fecha de despacho y código; ENTREGADO, la fecha de entrega. */
    public void advance(int shipmentId, String estado, String trackingCode, Instant now) {
        String dateColumn = ShipmentStates.ENVIADO.equals(estado) ? "fecha_envio" : "fecha_entrega";
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("estado", estado).addValue("fecha", Timestamp.from(now))
                .addValue("codigo", trackingCode).addValue("id", shipmentId);
        jdbc.update("UPDATE envio SET estado = :estado, " + dateColumn + " = :fecha,"
                + " codigo_seguimiento = COALESCE(codigo_seguimiento, :codigo) WHERE id_envio = :id", params);
    }

    public Optional<Shipment> findByOrder(int orderId) {
        return jdbc.query("SELECT * FROM envio WHERE id_pedido = :pedido", Map.of("pedido", orderId), ShipmentRepository::map)
                .stream().findFirst();
    }

    public Map<Integer, String> statusByOrder(List<Integer> orderIds) {
        if (orderIds.isEmpty()) {
            return Map.of();
        }
        Map<Integer, String> states = new HashMap<>();
        jdbc.query("SELECT id_pedido, estado FROM envio WHERE id_pedido IN (:ids)", Map.of("ids", orderIds),
                rs -> {
                    states.put(rs.getInt("id_pedido"), rs.getString("estado"));
                });
        return states;
    }

    public List<TrackingEvent> events(int shipmentId) {
        return jdbc.query("SELECT * FROM seguimiento_envio WHERE id_envio = :envio ORDER BY fecha_registro, id_seguimiento",
                Map.of("envio", shipmentId), (rs, n) -> new TrackingEvent(rs.getInt("id_seguimiento"), rs.getInt("id_envio"),
                        rs.getString("estado"), rs.getString("descripcion"), rs.getTimestamp("fecha_registro").toInstant()));
    }

    private static Shipment map(ResultSet rs, int rowNum) throws SQLException {
        Timestamp sent = rs.getTimestamp("fecha_envio");
        Timestamp delivered = rs.getTimestamp("fecha_entrega");
        return new Shipment(rs.getInt("id_envio"), rs.getInt("id_pedido"), rs.getString("empresa"), rs.getString("codigo_seguimiento"),
                rs.getString("estado"), sent == null ? null : sent.toInstant(), delivered == null ? null : delivered.toInstant());
    }
}
