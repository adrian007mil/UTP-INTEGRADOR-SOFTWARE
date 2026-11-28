package pe.edu.utp.omnimelody.profile;

import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProfileRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ProfileRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean emailTakenByOther(String email, int userId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE LOWER(email) = LOWER(:email) AND id_usuario <> :id",
                Map.of("email", email, "id", userId), Integer.class);
        return count != null && count > 0;
    }

    public void update(int userId, ProfileRequest p) {
        jdbc.update("""
                UPDATE usuario SET nombres = :nombres, apellidos = :apellidos, email = :email, telefono = :telefono
                WHERE id_usuario = :id
                """, Map.of("nombres", p.nombres(), "apellidos", p.apellidos(), "email", p.email(), "telefono", p.telefono(), "id", userId));
    }
}
