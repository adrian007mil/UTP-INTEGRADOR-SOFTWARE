package pe.edu.utp.omnimelody.mailbox;

import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** Buzón dentro de la cuenta: copia de cada aviso que el sistema envía al cliente. */
@Service
public class MailboxService {

    private final MailboxRepository mailbox;
    private final Clock clock;

    public MailboxService(MailboxRepository mailbox, Clock clock) {
        this.mailbox = mailbox;
        this.clock = clock;
    }

    public void send(int userId, String asunto, String cuerpo, String enlace) {
        mailbox.insert(userId, asunto, cuerpo, enlace, clock.instant());
    }

    public List<MailMessage> list(int userId) {
        return mailbox.findByUser(userId);
    }

    public int unreadCount(int userId) {
        return mailbox.countUnread(userId);
    }

    public void markRead(int id, int userId) {
        if (!mailbox.markRead(id, userId)) {
            throw new NotFoundException("No encontramos ese mensaje");
        }
    }
}
