package pe.edu.utp.omnimelody.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del correo saliente. Con enabled=true el remitente es obligatorio, y con el transporte API también
 * la clave de Brevo: la aplicación no arranca con una configuración a medias (fail fast) en lugar de fallar en
 * silencio al primer envío.
 */
@ConfigurationProperties(prefix = "omnimelody.mail")
public record MailProperties(boolean enabled, String from, String fromName, String baseUrl, MailTransport transport,
                             String apiKey) {

    private static final String DEFAULT_NAME = "OmniMelody";
    private static final String DEFAULT_BASE_URL = "http://localhost:8080";

    public MailProperties {
        transport = transport == null ? MailTransport.SMTP : transport;
        if (enabled && isBlank(from)) {
            throw new IllegalStateException("omnimelody.mail.from (MAIL_FROM) es obligatorio cuando el correo está habilitado");
        }
        if (enabled && transport == MailTransport.API && isBlank(apiKey)) {
            throw new IllegalStateException("omnimelody.mail.api-key (MAIL_API_KEY) es obligatorio con MAIL_TRANSPORT=api");
        }
        fromName = isBlank(fromName) ? DEFAULT_NAME : fromName;
        baseUrl = isBlank(baseUrl) ? DEFAULT_BASE_URL : stripTrailingSlash(baseUrl);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
