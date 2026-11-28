package pe.edu.utp.omnimelody;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import pe.edu.utp.omnimelody.notification.EmailMessage;
import pe.edu.utp.omnimelody.notification.EmailSender;

/** Guarda en memoria los correos que se habrían enviado, para comprobar destinatario, contenido y adjuntos. */
public class RecordingEmailSender implements EmailSender {

    private static final Duration WAIT = Duration.ofSeconds(5);
    private static final long POLL_MS = 50;

    private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();

    @Override
    public void send(EmailMessage message) {
        sent.add(message);
    }

    /** Los correos salen en segundo plano tras confirmar la transacción: espera hasta que llegue uno para ese destinatario. */
    public EmailMessage awaitFor(String to, String subjectPart) throws InterruptedException {
        Instant deadline = Instant.now().plus(WAIT);
        while (Instant.now().isBefore(deadline)) {
            Optional<EmailMessage> found = find(to, subjectPart);
            if (found.isPresent()) {
                return found.get();
            }
            Thread.sleep(POLL_MS);
        }
        throw new AssertionError("No llegó un correo para " + to + " con asunto que contenga \"" + subjectPart + "\"");
    }

    public Optional<EmailMessage> find(String to, String subjectPart) {
        return sent.stream().filter(m -> m.to().equals(to) && m.subject().contains(subjectPart)).findFirst();
    }

    @TestConfiguration
    public static class Config {

        @Bean
        @Primary
        RecordingEmailSender recordingEmailSender() {
            return new RecordingEmailSender();
        }
    }
}
