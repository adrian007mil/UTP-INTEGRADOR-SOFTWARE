package pe.edu.utp.omnimelody.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Nueva contraseña con su confirmación. "token" se usa al restablecer (RF-03) y "actual" al cambiarla
 * desde el perfil (RF-04); cada flujo exige el campo que le corresponde.
 */
public record NewPasswordRequest(
        String token,
        String actual,
        @NotNull(message = "La contraseña es obligatoria")
        @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.LENGTH_MESSAGE)
        @Pattern(regexp = PasswordPolicy.PATTERN, message = PasswordPolicy.PATTERN_MESSAGE) String contrasena,
        String confirmacion) {

    // Sin @JsonIgnore: Jackson lo aplicaría también al componente "confirmacion" y lo leería siempre nulo.
    @AssertTrue(message = PasswordPolicy.MISMATCH_MESSAGE)
    public boolean isConfirmacion() {
        return contrasena != null && contrasena.equals(confirmacion);
    }
}
