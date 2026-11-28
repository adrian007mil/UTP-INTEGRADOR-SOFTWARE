package pe.edu.utp.omnimelody.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Se usa cuando el correo está deshabilitado (desarrollo y pruebas): no envía nada y solo deja constancia.
 * El cuerpo puede llevar un enlace de recuperación, por eso solo se registra en DEBUG y nunca la dirección.
 */
public class LogOnlyEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LogOnlyEmailSender.class);

    @Override
    public void send(EmailMessage message) {
        log.info("Correo no enviado (correo deshabilitado) asunto=\"{}\" adjuntos={}", message.subject(), message.attachments().size());
        log.debug("Cuerpo del correo no enviado: {}", message.html());
    }
}
