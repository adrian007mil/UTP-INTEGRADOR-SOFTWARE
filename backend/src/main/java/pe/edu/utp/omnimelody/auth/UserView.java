package pe.edu.utp.omnimelody.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;

/** Datos públicos del usuario: lo mismo que publicUser() del frontend, sin el hash. */
public record UserView(
        int id, Role rol, String nombres, String apellidos, String dni, String email, String usuario,
        String telefono, String estado, Instant fechaRegistro, Instant ultimoAcceso) {

    public static UserView from(UserAccount a) {
        return new UserView(a.id(), a.rol(), a.nombres(), a.apellidos(), a.dni(), a.email(), a.usuario(),
                a.telefono(), a.estado(), a.fechaRegistro(), a.ultimoAcceso());
    }

    @JsonIgnore
    public boolean isAdmin() {
        return rol == Role.ADMIN;
    }
}
