package pe.edu.utp.omnimelody.auth;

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

@Repository
public class UserRepository {

    private static final String SELECT = """
            SELECT u.*, r.nombre AS rol FROM usuario u JOIN rol r ON r.id_rol = u.id_rol
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public UserRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Busca por nombre de usuario o por correo, sin distinguir mayúsculas. */
    public Optional<UserAccount> findByIdentifier(String identifier) {
        String sql = SELECT + " WHERE LOWER(u.usuario) = :id OR LOWER(u.email) = :id";
        return jdbc.query(sql, Map.of("id", identifier.toLowerCase()), UserRepository::map).stream().findFirst();
    }

    public Optional<UserAccount> findById(int id) {
        return jdbc.query(SELECT + " WHERE u.id_usuario = :id", Map.of("id", id), UserRepository::map).stream().findFirst();
    }

    public boolean existsByEmail(String email) {
        return exists("LOWER(email) = LOWER(:value)", email);
    }

    public boolean existsByUsername(String usuario) {
        return exists("LOWER(usuario) = LOWER(:value)", usuario);
    }

    public boolean existsByDni(String dni) {
        return exists("dni = :value", dni);
    }

    /** Inserta el usuario y su fila de especialización cliente; el servicio lo llama dentro de una transacción. */
    public int insertClient(NewUser user, Instant now) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("nombres", user.nombres()).addValue("apellidos", user.apellidos())
                .addValue("dni", user.dni()).addValue("email", user.email()).addValue("usuario", user.usuario())
                .addValue("hash", user.contrasenaHash()).addValue("telefono", user.telefono())
                .addValue("rol", Role.CLIENTE.name()).addValue("fecha", Timestamp.from(now));
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO usuario (id_rol, nombres, apellidos, dni, email, usuario, contrasena_hash, telefono, fecha_registro)
                SELECT id_rol, :nombres, :apellidos, :dni, :email, :usuario, :hash, :telefono, :fecha FROM rol WHERE nombre = :rol
                """, params, keys, new String[] {"id_usuario"});
        int id = keys.getKeyAs(Number.class).intValue();
        jdbc.update("INSERT INTO cliente (id_usuario) VALUES (:id)", Map.of("id", id));
        return id;
    }

    public void updatePassword(int id, String hash) {
        jdbc.update("UPDATE usuario SET contrasena_hash = :hash WHERE id_usuario = :id", Map.of("hash", hash, "id", id));
    }

    public void touchLastAccess(int id, Instant now) {
        jdbc.update("UPDATE usuario SET ultimo_acceso = :fecha WHERE id_usuario = :id",
                Map.of("fecha", Timestamp.from(now), "id", id));
    }

    private boolean exists(String condition, String value) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE " + condition, Map.of("value", value), Integer.class);
        return count != null && count > 0;
    }

    private static UserAccount map(ResultSet rs, int rowNum) throws SQLException {
        Timestamp lastAccess = rs.getTimestamp("ultimo_acceso");
        return new UserAccount(rs.getInt("id_usuario"), Role.valueOf(rs.getString("rol")), rs.getString("nombres"),
                rs.getString("apellidos"), rs.getString("dni"), rs.getString("email"), rs.getString("usuario"),
                rs.getString("contrasena_hash"), rs.getString("telefono"), rs.getString("estado"),
                rs.getTimestamp("fecha_registro").toInstant(), lastAccess == null ? null : lastAccess.toInstant());
    }
}
