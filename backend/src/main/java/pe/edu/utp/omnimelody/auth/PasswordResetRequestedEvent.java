package pe.edu.utp.omnimelody.auth;

/** Pide enviar el enlace de recuperación por correo una vez guardado el token. */
public record PasswordResetRequestedEvent(int userId, String token) {
}
