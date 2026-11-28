package pe.edu.utp.omnimelody.shared.error;

import org.springframework.http.HttpStatus;

/** Base de los errores de negocio: cada subtipo fija su código HTTP y el nombre que reconoce el frontend. */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    public abstract HttpStatus status();

    /** Coincide con el nombre de la clase de error del frontend (src/core/errors.js). */
    public abstract String code();
}
