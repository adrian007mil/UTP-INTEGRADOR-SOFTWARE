package pe.edu.utp.omnimelody.mailbox;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MailboxRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public MailboxRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(int userId, String asunto, String cuerpo, String enlace, Instant now) {
        Map<String, Object> params = new HashMap<>();
        params.put("usuario", userId);
        params.put("asunto", asunto);
        params.put("cuerpo", cuerpo);
        params.put("enlace", enlace);
        params.put("fecha", Timestamp.from(now));
        jdbc.update("""
                INSERT INTO buzon_mensaje (id_usuario, asunto, cuerpo, enlace, fecha)
                VALUES (:usuario, :asunto, :cuerpo, :enlace, :fecha)
                """, params);
    }

    public List<MailMessage> findByUser(int userId) {
        return jdbc.query("SELECT * FROM buzon_mensaje WHERE id_usuario = :usuario ORDER BY fecha DESC, id_mensaje DESC",
                Map.of("usuario", userId), (rs, n) -> new MailMessage(rs.getInt("id_mensaje"), rs.getInt("id_usuario"),
                        rs.getString("asunto"), rs.getString("cuerpo"), rs.getString("enlace"),
                        rs.getTimestamp("fecha").toInstant(), rs.getBoolean("leido")));
    }

    public int countUnread(int userId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM buzon_mensaje WHERE id_usuario = :usuario AND leido = FALSE",
                Map.of("usuario", userId), Integer.class);
        return count == null ? 0 : count;
    }

    public boolean markRead(int id, int userId) {
        return jdbc.update("UPDATE buzon_mensaje SET leido = TRUE WHERE id_mensaje = :id AND id_usuario = :usuario",
                Map.of("id", id, "usuario", userId)) == 1;
    }
}
