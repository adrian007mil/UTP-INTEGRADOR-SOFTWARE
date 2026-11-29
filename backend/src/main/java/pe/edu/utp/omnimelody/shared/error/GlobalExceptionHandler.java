package pe.edu.utp.omnimelody.shared.error;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String VALIDATION_CODE = "ValidationError";
    private static final String FORM_MESSAGE = "Revisa los datos del formulario";

    @ExceptionHandler(DomainException.class)
    ResponseEntity<ApiError> handleDomain(DomainException ex) {
        log.info("Regla de negocio: {} {} detalles={}", ex.code(), ex.getMessage(), ex.details().keySet());
        return respond(ex.status(), new ApiError(ex.code(), ex.getMessage(), ex.details()));
    }

    /** Retry-After le dice al cliente (y a herramientas como ZAP) cuánto esperar antes de reintentar. */
    @ExceptionHandler(TooManyRequestsException.class)
    ResponseEntity<ApiError> handleTooManyRequests(TooManyRequestsException ex) {
        log.warn("Límite de intentos alcanzado: reintentar en {} s", ex.retryAfter().toSeconds());
        return ResponseEntity.status(ex.status()).header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.retryAfter().toSeconds()))
                .body(new ApiError(ex.code(), ex.getMessage(), ex.details()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleBeanValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ex.getBindingResult().getGlobalErrors().forEach(e -> fields.putIfAbsent(e.getObjectName(), e.getDefaultMessage()));
        log.info("Validación rechazada: campos={}", fields.keySet());
        return respond(HttpStatus.BAD_REQUEST, new ApiError(VALIDATION_CODE, FORM_MESSAGE, fields));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> handleMalformed(Exception ex) {
        log.info("Petición mal formada: {}", ex.getClass().getSimpleName());
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(VALIDATION_CODE, "La petición no tiene un formato válido"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, ApiError.of("NotFoundError", "El recurso no existe"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        if (ex instanceof ErrorResponse framework && framework.getStatusCode().is4xxClientError()) {
            return handleClientError(ex, framework);
        }
        log.error("Error inesperado", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, ApiError.of("ServerError", "Ocurrió un error inesperado. Inténtalo de nuevo."));
    }

    /** Método o formato no soportado: es culpa del cliente, se responde su 4xx (con Allow, etc.) y no se alerta. */
    private static ResponseEntity<ApiError> handleClientError(Exception ex, ErrorResponse framework) {
        log.info("Petición rechazada por el framework: {} {}", framework.getStatusCode().value(), ex.getClass().getSimpleName());
        return ResponseEntity.status(framework.getStatusCode()).headers(framework.getHeaders())
                .body(ApiError.of("RequestError", "La petición no es válida para este recurso"));
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, ApiError body) {
        return ResponseEntity.status(status).body(body);
    }
}
