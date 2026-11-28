package pe.edu.utp.omnimelody.address;

public record Address(int id, int idUsuario, String alias, String direccion, String distrito, String provincia,
                      String departamento, String referencia, String telefono, boolean predeterminada) {
}
