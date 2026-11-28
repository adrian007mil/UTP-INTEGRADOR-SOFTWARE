package pe.edu.utp.omnimelody.address;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AddressRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public AddressRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Address> findActiveByUser(int userId) {
        return jdbc.query("""
                SELECT * FROM direccion_envio WHERE id_usuario = :usuario AND estado = 'A'
                ORDER BY predeterminada DESC, id_direccion
                """, Map.of("usuario", userId), AddressRepository::map);
    }

    public Optional<Address> findActive(int id, int userId) {
        return jdbc.query("SELECT * FROM direccion_envio WHERE id_direccion = :id AND id_usuario = :usuario AND estado = 'A'",
                Map.of("id", id, "usuario", userId), AddressRepository::map).stream().findFirst();
    }

    /** Ignora la baja lógica: el detalle de un pedido antiguo muestra su dirección aunque luego se haya eliminado. */
    public Optional<Address> findAny(int id) {
        return jdbc.query("SELECT * FROM direccion_envio WHERE id_direccion = :id", Map.of("id", id), AddressRepository::map)
                .stream().findFirst();
    }

    public int insert(int userId, AddressData data, boolean predeterminada) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO direccion_envio (id_usuario, alias, telefono, departamento, provincia, distrito, direccion, referencia, predeterminada)
                VALUES (:usuario, :alias, :telefono, :departamento, :provincia, :distrito, :direccion, :referencia, :predeterminada)
                """, params(data).addValue("usuario", userId).addValue("predeterminada", predeterminada), keys, new String[] {"id_direccion"});
        return keys.getKeyAs(Number.class).intValue();
    }

    public void update(int id, AddressData data) {
        jdbc.update("""
                UPDATE direccion_envio SET alias = :alias, telefono = :telefono, departamento = :departamento,
                    provincia = :provincia, distrito = :distrito, direccion = :direccion, referencia = :referencia
                WHERE id_direccion = :id
                """, params(data).addValue("id", id));
    }

    public void setDefault(int id, int userId) {
        jdbc.update("UPDATE direccion_envio SET predeterminada = (id_direccion = :id) WHERE id_usuario = :usuario",
                Map.of("id", id, "usuario", userId));
    }

    public void deactivate(int id) {
        jdbc.update("UPDATE direccion_envio SET estado = 'I', predeterminada = FALSE WHERE id_direccion = :id", Map.of("id", id));
    }

    private static MapSqlParameterSource params(AddressData d) {
        return new MapSqlParameterSource().addValue("alias", d.alias()).addValue("telefono", d.telefono())
                .addValue("departamento", d.departamento()).addValue("provincia", d.provincia())
                .addValue("distrito", d.distrito()).addValue("direccion", d.direccion()).addValue("referencia", d.referencia());
    }

    private static Address map(ResultSet rs, int rowNum) throws SQLException {
        return new Address(rs.getInt("id_direccion"), rs.getInt("id_usuario"), rs.getString("alias"), rs.getString("direccion"),
                rs.getString("distrito"), rs.getString("provincia"), rs.getString("departamento"), rs.getString("referencia"),
                rs.getString("telefono"), rs.getBoolean("predeterminada"));
    }
}
