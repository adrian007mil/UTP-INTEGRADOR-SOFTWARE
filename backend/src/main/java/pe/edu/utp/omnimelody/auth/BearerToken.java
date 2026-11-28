package pe.edu.utp.omnimelody.auth;

import jakarta.servlet.http.HttpServletRequest;

/** Extrae el token de la cabecera Authorization: Bearer <token>. */
public final class BearerToken {

    private static final String PREFIX = "Bearer ";

    private BearerToken() {
    }

    public static String from(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        return header != null && header.startsWith(PREFIX) ? header.substring(PREFIX.length()).trim() : null;
    }
}
