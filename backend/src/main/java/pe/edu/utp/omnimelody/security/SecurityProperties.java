package pe.edu.utp.omnimelody.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * hsts: solo se activa donde la aplicación se sirve siempre por HTTPS (Railway). En local, por HTTP, el navegador
 * recordaría la regla y dejaría de abrir http://localhost.
 */
@ConfigurationProperties(prefix = "omnimelody.seguridad")
public record SecurityProperties(boolean hsts) {
}
