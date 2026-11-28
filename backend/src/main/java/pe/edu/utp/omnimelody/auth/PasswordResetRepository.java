package pe.edu.utp.omnimelody.auth;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Tokens de recuperación (tabla token_recuperacion). Se guarda el SHA-256, nunca el token enviado por correo. */
@Repository
public class PasswordResetRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public PasswordResetRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void create(int userId, String tokenHash, Instant expiresAt) {
        jdbc.update("INSERT INTO token_recuperacion (id_usuario, token_hash, fecha_expiracion) VALUES (:usuario, :hash, :expira)",
                Map.of("usuario", userId, "hash", tokenHash, "expira", Timestamp.from(expiresAt)));
    }

    public Optional<Integer> findValidUserId(String tokenHash, Instant now) {
        return jdbc.queryForList("""
                SELECT id_usuario FROM token_recuperacion
                WHERE token_hash = :hash AND usado = FALSE AND fecha_expiracion > :ahora
                """, Map.of("hash", tokenHash, "ahora", Timestamp.from(now)), Integer.class).stream().findFirst();
    }

    /** Al usar un enlace se invalidan también los demás que el usuario haya pedido. */
    public void markAllUsed(int userId) {
        jdbc.update("UPDATE token_recuperacion SET usado = TRUE WHERE id_usuario = :usuario AND usado = FALSE", Map.of("usuario", userId));
    }

    /** Lo usa la tarea de mantenimiento: borra tokens vencidos o ya usados. */
    public int deleteStale(Instant now) {
        return jdbc.update("DELETE FROM token_recuperacion WHERE usado = TRUE OR fecha_expiracion <= :ahora",
                Map.of("ahora", Timestamp.from(now)));
    }
}
