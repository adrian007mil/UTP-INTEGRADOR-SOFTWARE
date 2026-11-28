package pe.edu.utp.omnimelody.profile;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** RF-04: datos personales editables. DNI y nombre de usuario no cambian porque identifican la cuenta. */
public record ProfileRequest(
        @NotNull(message = "El nombre es obligatorio")
        @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres") String nombres,
        @NotNull(message = "Los apellidos son obligatorios")
        @Size(min = 2, max = 80, message = "Los apellidos deben tener entre 2 y 80 caracteres") String apellidos,
        @NotNull(message = "El correo es obligatorio")
        @Size(max = 120, message = "El correo es demasiado largo")
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$", message = "Ingresa un correo válido") String email,
        @Pattern(regexp = "^(9\\d{8})?$", message = "El celular debe tener 9 dígitos y empezar con 9") String telefono) {

    public ProfileRequest {
        nombres = nombres == null ? null : nombres.trim();
        apellidos = apellidos == null ? null : apellidos.trim();
        email = email == null ? null : email.trim().toLowerCase();
        telefono = telefono == null ? "" : telefono.trim();
    }
}
