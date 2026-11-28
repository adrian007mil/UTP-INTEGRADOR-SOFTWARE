package pe.edu.utp.omnimelody.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;

/** Fila completa de usuario, incluido el hash. Nunca sale de la capa de servicio. */
public record UserAccount(
        int id, Role rol, String nombres, String apellidos, String dni, String email, String usuario,
        String contrasenaHash, String telefono, String estado, Instant fechaRegistro, Instant ultimoAcceso) {

    private static final String ACTIVE = "A";

    @JsonIgnore
    public boolean isActive() {
        return ACTIVE.equals(estado);
    }
}
