package pe.edu.utp.omnimelody.address;

/** Dirección ya validada y normalizada, lista para guardar. */
public record AddressData(String alias, String direccion, String distrito, String provincia,
                          String departamento, String referencia, String telefono) {
}
