package pe.edu.utp.omnimelody.monitoring;

import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Conteos baratos que Prometheus lee en cada scrape para los indicadores de negocio. */
@Repository
public class MonitoringRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public MonitoringRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int pendingStockAlerts() {
        return count("SELECT COUNT(*) FROM alerta_stock WHERE estado = 'PENDIENTE'");
    }

    public int ordersAwaitingPayment() {
        return count("SELECT COUNT(*) FROM pedido WHERE estado = 'PENDIENTE_PAGO'");
    }

    private int count(String sql) {
        Integer value = jdbc.queryForObject(sql, Map.of(), Integer.class);
        return value == null ? 0 : value;
    }
}
