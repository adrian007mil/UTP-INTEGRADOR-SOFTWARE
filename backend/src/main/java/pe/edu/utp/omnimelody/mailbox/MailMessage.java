package pe.edu.utp.omnimelody.mailbox;

import java.time.Instant;

public record MailMessage(int id, int idUsuario, String asunto, String cuerpo, String enlace, Instant fecha, boolean leido) {
}
