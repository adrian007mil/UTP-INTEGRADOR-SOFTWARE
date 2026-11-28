package pe.edu.utp.omnimelody.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Ingresa tu usuario o correo") @Size(max = 120) String identificador,
        @NotBlank(message = "Ingresa tu contraseña") @Size(max = 72) String contrasena) {
}
