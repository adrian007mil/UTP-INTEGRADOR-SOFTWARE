package pe.edu.utp.omnimelody.maintenance;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.auth.PasswordResetRepository;
import pe.edu.utp.omnimelody.auth.SessionRepository;

/** Borra sesiones vencidas y enlaces de recuperación usados o vencidos: ya no sirven y solo ocupan espacio. */
@Service
public class SessionPurgeService {

    private final SessionRepository sessions;
    private final PasswordResetRepository resetTokens;
    private final Clock clock;

    public SessionPurgeService(SessionRepository sessions, PasswordResetRepository resetTokens, Clock clock) {
        this.sessions = sessions;
        this.resetTokens = resetTokens;
        this.clock = clock;
    }

    @Transactional
    public int purge() {
        Instant now = clock.instant();
        return sessions.deleteExpired(now) + resetTokens.deleteStale(now);
    }
}
