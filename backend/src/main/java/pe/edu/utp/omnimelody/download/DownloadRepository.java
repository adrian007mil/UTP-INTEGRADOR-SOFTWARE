package pe.edu.utp.omnimelody.download;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import pe.edu.utp.omnimelody.order.OrderRepository;
import pe.edu.utp.omnimelody.order.OrderViews.OrderLine;

@Repository
public class DownloadRepository {

    private static final String OWNED = """
            SELECT d.* FROM detalle_pedido d JOIN pedido p ON p.id_pedido = d.id_pedido
            WHERE p.id_usuario = :usuario AND p.estado = 'PAGADO' AND d.tipo_producto IN ('DIGITAL', 'AUDIOVISUAL')
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public DownloadRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Líneas de pedidos pagados del usuario que dan acceso a contenido digital. */
    public List<OrderLine> ownedLines(int userId) {
        return jdbc.query(OWNED + " ORDER BY d.id_detalle DESC", Map.of("usuario", userId), OrderRepository::mapLine);
    }

    /** Solo encuentra la línea si pertenece al usuario y está pagada: así se niega el acceso a URLs forzadas. */
    public Optional<OrderLine> ownedLine(int lineId, int userId) {
        return jdbc.query(OWNED + " AND d.id_detalle = :detalle", Map.of("usuario", userId, "detalle", lineId), OrderRepository::mapLine)
                .stream().findFirst();
    }

    public Map<Integer, Integer> countsByLine(int userId) {
        Map<Integer, Integer> counts = new HashMap<>();
        jdbc.query("SELECT id_detalle, COUNT(*) AS total FROM descarga WHERE id_usuario = :usuario GROUP BY id_detalle",
                Map.of("usuario", userId), rs -> {
                    counts.put(rs.getInt("id_detalle"), rs.getInt("total"));
                });
        return counts;
    }

    public void audit(int lineId, int userId, String ip, String userAgent, Instant now) {
        jdbc.update("""
                INSERT INTO descarga (id_detalle, id_usuario, direccion_ip, agente_usuario, fecha_descarga)
                VALUES (:detalle, :usuario, :ip, :agente, :fecha)
                """, Map.of("detalle", lineId, "usuario", userId, "ip", ip, "agente", userAgent, "fecha", Timestamp.from(now)));
    }
}
