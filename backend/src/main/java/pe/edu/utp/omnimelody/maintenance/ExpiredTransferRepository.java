package pe.edu.utp.omnimelody.maintenance;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Pedidos por transferencia cuyo plazo de pago venció. */
@Repository
public class ExpiredTransferRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ExpiredTransferRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record ExpiredTransfer(int idPedido, int idUsuario) {
    }

    public List<ExpiredTransfer> findOlderThan(Instant cutoff) {
        return jdbc.query("""
                SELECT id_pedido, id_usuario FROM pedido
                WHERE estado = 'PENDIENTE_PAGO' AND metodo_pago = 'TRANSFERENCIA' AND fecha_pedido < :limite
                ORDER BY id_pedido""", Map.of("limite", Timestamp.from(cutoff)),
                (rs, n) -> new ExpiredTransfer(rs.getInt("id_pedido"), rs.getInt("id_usuario")));
    }

    /**
     * Cancela solo si sigue pendiente: si el administrador confirmó el pago un instante antes, no se toca.
     * Devuelve false en ese caso.
     */
    public boolean cancel(int orderId, String motivo) {
        int updated = jdbc.update("UPDATE pedido SET estado = 'CANCELADO' WHERE id_pedido = :id AND estado = 'PENDIENTE_PAGO'",
                Map.of("id", orderId));
        if (updated == 1) {
            jdbc.update("UPDATE pago SET estado = 'RECHAZADO', respuesta = :motivo WHERE id_pedido = :id AND estado = 'PENDIENTE'",
                    Map.of("id", orderId, "motivo", motivo));
        }
        return updated == 1;
    }
}
