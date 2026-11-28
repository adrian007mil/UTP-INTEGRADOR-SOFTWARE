package pe.edu.utp.omnimelody.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del correo saliente. Con enabled=true el remitente es obligatorio: la aplicación no arranca
 * con una configuración a medias (fail fast) en lugar de fallar en silencio al primer envío.
 */
@ConfigurationProperties(prefix = "omnimelody.mail")
public record MailProperties(boolean enabled, String from, String fromName, String baseUrl) {

    private static final String DEFAULT_NAME = "OmniMelody";
    private static final String DEFAULT_BASE_URL = "http://localhost:8080";

    public MailProperties {
        if (enabled && (from == null || from.isBlank())) {
            throw new IllegalStateException("omnimelody.mail.from (MAIL_FROM) es obligatorio cuando el correo está habilitado");
        }
        fromName = fromName == null || fromName.isBlank() ? DEFAULT_NAME : fromName;
        baseUrl = baseUrl == null || baseUrl.isBlank() ? DEFAULT_BASE_URL : stripTrailingSlash(baseUrl);
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
