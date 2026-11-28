package pe.edu.utp.omnimelody.auth;

/** Reglas de contraseña compartidas por registro, recuperación y cambio desde el perfil (constantes para anotaciones). */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    // BCrypt solo considera los primeros 72 bytes; más largo daría una falsa sensación de seguridad.
    public static final int MAX_LENGTH = 72;
    public static final String PATTERN = "^(?=.*[a-zA-Z])(?=.*\\d).*$";
    public static final String LENGTH_MESSAGE = "La contraseña debe tener entre 8 y 72 caracteres";
    public static final String PATTERN_MESSAGE = "La contraseña debe combinar letras y números";
    public static final String MISMATCH_MESSAGE = "Las contraseñas no coinciden";

    private PasswordPolicy() {
    }
}
