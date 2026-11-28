package pe.edu.utp.omnimelody.download;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Qué productos digitales ya compró (o tiene pendientes de pago) cada cliente. */
@Repository
public class PurchaseRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public PurchaseRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** PAGADO si ya tiene acceso, PENDIENTE_PAGO si espera una transferencia, vacío si nunca lo pidió. */
    public Optional<String> status(int userId, int productId) {
        List<String> states = jdbc.queryForList("""
                SELECT p.estado FROM pedido p JOIN detalle_pedido d ON d.id_pedido = p.id_pedido
                WHERE p.id_usuario = :usuario AND d.id_producto = :producto AND p.estado IN ('PAGADO', 'PENDIENTE_PAGO')
                  AND d.tipo_producto <> 'FISICO'
                """, Map.of("usuario", userId, "producto", productId), String.class);
        if (states.contains("PAGADO")) {
            return Optional.of("PAGADO");
        }
        return states.isEmpty() ? Optional.empty() : Optional.of("PENDIENTE_PAGO");
    }
}
