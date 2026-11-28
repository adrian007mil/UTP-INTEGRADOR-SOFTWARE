package pe.edu.utp.omnimelody.auth;

/** Datos ya validados y normalizados para insertar un cliente nuevo. */
public record NewUser(String nombres, String apellidos, String dni, String email, String usuario,
                      String contrasenaHash, String telefono) {
}
