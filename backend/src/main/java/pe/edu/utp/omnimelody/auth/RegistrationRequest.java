package pe.edu.utp.omnimelody.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** RF-01: mismas reglas que validateRegistration() del frontend, para que ambos rechacen lo mismo. */
public record RegistrationRequest(
        @NotNull(message = "El nombre es obligatorio")
        @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres") String nombres,
        @NotNull(message = "Los apellidos son obligatorios")
        @Size(min = 2, max = 80, message = "Los apellidos deben tener entre 2 y 80 caracteres") String apellidos,
        @NotNull(message = "El DNI es obligatorio")
        @Pattern(regexp = "^\\d{8}$", message = "El DNI debe tener 8 dígitos") String dni,
        @NotNull(message = "El correo es obligatorio")
        @Size(max = 120, message = "El correo es demasiado largo")
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$", message = "Ingresa un correo válido") String email,
        @NotNull(message = "El nombre de usuario es obligatorio")
        @Pattern(regexp = "^[a-zA-Z0-9._]{4,20}$", message = "Usa de 4 a 20 letras, números, punto o guion bajo") String usuario,
        @Pattern(regexp = "^(9\\d{8})?$", message = "El celular debe tener 9 dígitos y empezar con 9") String telefono,
        @NotNull(message = "La contraseña es obligatoria")
        @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.LENGTH_MESSAGE)
        @Pattern(regexp = PasswordPolicy.PATTERN, message = PasswordPolicy.PATTERN_MESSAGE) String contrasena,
        String confirmacion) {

    public RegistrationRequest {
        nombres = trim(nombres);
        apellidos = trim(apellidos);
        dni = trim(dni);
        email = email == null ? null : email.trim().toLowerCase();
        usuario = trim(usuario);
        telefono = telefono == null ? "" : telefono.trim();
    }

    // Sin @JsonIgnore: Jackson lo aplicaría también al componente "confirmacion" y lo leería siempre nulo.
    @AssertTrue(message = PasswordPolicy.MISMATCH_MESSAGE)
    public boolean isConfirmacion() {
        return contrasena != null && contrasena.equals(confirmacion);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
