package pe.edu.utp.omnimelody.shared.error;

import org.springframework.http.HttpStatus;

public class AuthenticationException extends DomainException {

    public AuthenticationException(String message) {
        super(message);
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.UNAUTHORIZED;
    }

    @Override
    public String code() {
        return "AuthError";
    }
}
