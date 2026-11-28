package pe.edu.utp.omnimelody.maintenance;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Bitácora de mantenimiento: la escriben las tareas de Spring, los eventos de MySQL y los scripts de cron. */
@Repository
public class MaintenanceLogRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public MaintenanceLogRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void record(MaintenanceRun run) {
        jdbc.update("""
                INSERT INTO registro_mantenimiento (tarea, origen, resultado, filas_afectadas, duracion_ms, detalle, fecha)
                VALUES (:tarea, :origen, :resultado, :filas, :duracion, :detalle, :fecha)""",
                new MapSqlParameterSource().addValue("tarea", run.tarea()).addValue("origen", run.origen().name())
                        .addValue("resultado", run.resultado().name()).addValue("filas", run.filasAfectadas())
                        .addValue("duracion", run.duracionMs()).addValue("detalle", run.detalle())
                        .addValue("fecha", Timestamp.from(run.fecha())));
    }

    public List<MaintenanceRun> recent(int limit) {
        return jdbc.query("SELECT * FROM registro_mantenimiento ORDER BY fecha DESC, id_registro DESC LIMIT :limite",
                Map.of("limite", limit), MaintenanceLogRepository::map);
    }

    private static MaintenanceRun map(ResultSet rs, int rowNum) throws SQLException {
        return new MaintenanceRun(rs.getString("tarea"), MaintenanceRun.Origin.valueOf(rs.getString("origen")),
                MaintenanceRun.Result.valueOf(rs.getString("resultado")), rs.getInt("filas_afectadas"), rs.getLong("duracion_ms"),
                rs.getString("detalle"), rs.getTimestamp("fecha").toInstant());
    }
}
