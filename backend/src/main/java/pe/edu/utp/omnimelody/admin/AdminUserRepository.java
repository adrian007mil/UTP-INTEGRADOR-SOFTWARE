package pe.edu.utp.omnimelody.admin;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminUserRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public AdminUserRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Integer> allIds() {
        return jdbc.queryForList("SELECT id_usuario FROM usuario ORDER BY id_usuario", Map.of(), Integer.class);
    }

    /** Devuelve false si el usuario no existe. */
    public boolean setActive(int userId, boolean active) {
        return jdbc.update("UPDATE usuario SET estado = :estado WHERE id_usuario = :id",
                Map.of("estado", active ? "A" : "I", "id", userId)) == 1;
    }
}
