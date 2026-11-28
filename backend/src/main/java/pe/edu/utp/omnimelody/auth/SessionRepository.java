package pe.edu.utp.omnimelody.auth;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Sesiones activas. La clave es el SHA-256 del token, nunca el token en claro. */
@Repository
public class SessionRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public SessionRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void create(String tokenHash, int userId, Instant createdAt, Instant expiresAt) {
        jdbc.update("""
                INSERT INTO sesion (token, id_usuario, fecha_creacion, fecha_expiracion)
                VALUES (:token, :usuario, :creada, :expira)
                """, Map.of("token", tokenHash, "usuario", userId,
                "creada", Timestamp.from(createdAt), "expira", Timestamp.from(expiresAt)));
    }

    public Optional<Integer> findUserId(String tokenHash, Instant now) {
        return jdbc.queryForList("SELECT id_usuario FROM sesion WHERE token = :token AND fecha_expiracion > :ahora",
                Map.of("token", tokenHash, "ahora", Timestamp.from(now)), Integer.class).stream().findFirst();
    }

    public void delete(String tokenHash) {
        jdbc.update("DELETE FROM sesion WHERE token = :token", Map.of("token", tokenHash));
    }

    /** Cierra todas las sesiones de una cuenta: tras cambiar la contraseña o desactivar al usuario. */
    public void deleteByUser(int userId) {
        jdbc.update("DELETE FROM sesion WHERE id_usuario = :usuario", Map.of("usuario", userId));
    }

    /** Lo usa la tarea de mantenimiento que limpia sesiones vencidas. */
    public int deleteExpired(Instant now) {
        return jdbc.update("DELETE FROM sesion WHERE fecha_expiracion <= :ahora", Map.of("ahora", Timestamp.from(now)));
    }
}
