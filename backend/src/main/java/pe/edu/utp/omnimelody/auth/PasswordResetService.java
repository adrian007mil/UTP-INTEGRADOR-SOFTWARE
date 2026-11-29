package pe.edu.utp.omnimelody.auth;

import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.shared.error.AuthenticationException;

/** RF-03: restablecer la contraseña con un enlace tokenizado, temporal y de un solo uso. */
@Service
public class PasswordResetService {

    public static final Duration TOKEN_TTL = Duration.ofMinutes(30);
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final String INVALID_LINK = "El enlace no es válido o ya venció";

    private final UserRepository users;
    private final PasswordResetRepository tokens;
    private final SessionRepository sessions;
    private final PasswordHasher hasher;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final AuthThrottle throttle;

    public PasswordResetService(UserRepository users, PasswordResetRepository tokens, SessionRepository sessions,
                                PasswordHasher hasher, ApplicationEventPublisher events, Clock clock, AuthThrottle throttle) {
        this.users = users;
        this.tokens = tokens;
        this.sessions = sessions;
        this.hasher = hasher;
        this.events = events;
        this.clock = clock;
        this.throttle = throttle;
    }

    /** Responde igual exista o no la cuenta, para no revelar qué correos están registrados. */
    @Transactional
    public void request(String email, String clientIp) {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        throttle.resetRequested(normalized, clientIp);
        users.findByIdentifier(normalized).filter(u -> u.email().equalsIgnoreCase(normalized)).filter(UserAccount::isActive)
                .ifPresentOrElse(user -> {
                    String token = SessionTokens.newToken();
                    tokens.create(user.id(), SessionTokens.sha256(token), clock.instant().plus(TOKEN_TTL));
                    events.publishEvent(new PasswordResetRequestedEvent(user.id(), token));
                    log.info("Recuperación de contraseña solicitada idUsuario={}", user.id());
                }, () -> log.info("Recuperación solicitada para un correo no registrado"));
    }

    public boolean isValid(String token) {
        return token != null && tokens.findValidUserId(SessionTokens.sha256(token), clock.instant()).isPresent();
    }

    @Transactional
    public void reset(NewPasswordRequest request) {
        if (request.token() == null) {
            throw new AuthenticationException(INVALID_LINK);
        }
        int userId = tokens.findValidUserId(SessionTokens.sha256(request.token()), clock.instant())
                .orElseThrow(() -> new AuthenticationException(INVALID_LINK));
        users.updatePassword(userId, hasher.hash(request.contrasena()));
        tokens.markAllUsed(userId);
        sessions.deleteByUser(userId);
        log.info("Contraseña restablecida idUsuario={}", userId);
    }
}
