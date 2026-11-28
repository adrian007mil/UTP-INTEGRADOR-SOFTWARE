package pe.edu.utp.omnimelody.address;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import pe.edu.utp.omnimelody.pricing.PeruDepartments;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** Dirección tal como llega del formulario; las reglas y mensajes son los de validateAddress() del frontend. */
public record AddressRequest(String alias, String direccion, String distrito, String provincia,
                             String departamento, String referencia, String telefono) {

    private static final Pattern CELL = Pattern.compile("^9\\d{8}$");
    private static final int[] ALIAS = {2, 30};
    private static final int[] DIRECCION = {5, 150};
    private static final int[] LUGAR = {2, 60};
    private static final int REFERENCIA_MAX = 100;

    public AddressData validate() {
        AddressData data = new AddressData(clean(alias), clean(direccion), clean(distrito), clean(provincia),
                clean(departamento), clean(referencia), clean(telefono));
        Map<String, String> errors = new LinkedHashMap<>();
        checkLength(errors, "alias", data.alias(), ALIAS, "El alias");
        checkLength(errors, "direccion", data.direccion(), DIRECCION, "La dirección");
        checkLength(errors, "distrito", data.distrito(), LUGAR, "El distrito");
        checkLength(errors, "provincia", data.provincia(), LUGAR, "La provincia");
        if (!PeruDepartments.isValid(data.departamento())) {
            errors.put("departamento", "Selecciona un departamento");
        }
        if (data.referencia().length() > REFERENCIA_MAX) {
            errors.put("referencia", "La referencia debe tener entre 0 y " + REFERENCIA_MAX + " caracteres");
        }
        if (!CELL.matcher(data.telefono()).matches()) {
            errors.put("telefono", "El celular debe tener 9 dígitos y empezar con 9");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Revisa los datos de la dirección", errors);
        }
        return data;
    }

    private static void checkLength(Map<String, String> errors, String field, String value, int[] limits, String label) {
        if (value.length() < limits[0] || value.length() > limits[1]) {
            errors.put(field, label + " debe tener entre " + limits[0] + " y " + limits[1] + " caracteres");
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
