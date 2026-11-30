package pe.edu.utp.omnimelody.notification;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Envío por la API transaccional de Brevo (HTTPS, puerto 443). Railway bloquea el SMTP saliente en sus planes
 * básicos, así que en producción el correo sale por aquí; el contenido es el mismo que por SMTP.
 */
public class BrevoApiEmailSender implements EmailSender {

    static final String ENDPOINT = "https://api.brevo.com/v3/smtp/email";

    private final RestClient client;
    private final MailProperties properties;

    public BrevoApiEmailSender(RestClient.Builder builder, MailProperties properties) {
        this.client = builder.defaultHeader("api-key", properties.apiKey()).build();
        this.properties = properties;
    }

    @Override
    public void send(EmailMessage message) {
        client.post().uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(payload(message))
                .retrieve()
                // Solo el código y el cuerpo de Brevo: el mensaje no debe arrastrar la clave de la cabecera.
                .onStatus(status -> status.isError(), (request, response) -> {
                    throw new IllegalStateException("Brevo rechazó el correo: HTTP " + response.getStatusCode().value());
                })
                .toBodilessEntity();
    }

    private Map<String, Object> payload(EmailMessage message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sender", Map.of("name", properties.fromName(), "email", properties.from()));
        body.put("to", List.of(Map.of("email", message.to())));
        body.put("subject", message.subject());
        body.put("htmlContent", message.html());
        if (!message.attachments().isEmpty()) {
            body.put("attachment", message.attachments().stream().map(BrevoApiEmailSender::attachment).toList());
        }
        return body;
    }

    private static Map<String, String> attachment(EmailMessage.Attachment file) {
        return Map.of("name", file.fileName(), "content", Base64.getEncoder().encodeToString(file.content()));
    }
}
