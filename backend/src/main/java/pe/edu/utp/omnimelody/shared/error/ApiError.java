package pe.edu.utp.omnimelody.shared.error;

import java.util.Map;

/** Cuerpo de toda respuesta de error. Nunca incluye trazas de la excepción. */
public record ApiError(String error, String mensaje, Map<String, String> campos) {

    public static ApiError of(String error, String mensaje) {
        return new ApiError(error, mensaje, Map.of());
    }
}
