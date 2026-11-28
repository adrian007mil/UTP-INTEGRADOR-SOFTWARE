package pe.edu.utp.omnimelody.mailbox;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentUser;
import pe.edu.utp.omnimelody.auth.UserView;

@RestController
@RequestMapping("/api/buzon")
public class MailboxController {

    private final MailboxService mailbox;

    public MailboxController(MailboxService mailbox) {
        this.mailbox = mailbox;
    }

    @GetMapping
    public List<MailMessage> list(@CurrentUser UserView user) {
        return mailbox.list(user.id());
    }

    @GetMapping("/no-leidos")
    public Map<String, Integer> unread(@CurrentUser UserView user) {
        return Map.of("total", mailbox.unreadCount(user.id()));
    }

    @PostMapping("/{id}/leido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@CurrentUser UserView user, @PathVariable int id) {
        mailbox.markRead(id, user.id());
    }
}
