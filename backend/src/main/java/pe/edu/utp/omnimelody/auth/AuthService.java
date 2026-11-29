package pe.edu.utp.omnimelody.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.shared.error.AuthenticationException;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.ForbiddenException;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    // Un solo mensaje para usuario inexistente y contraseña errada: no revela qué cuentas existen.
    private static final String INVALID_CREDENTIALS = "Usuario o contraseña incorrectos";

    private final UserRepository users;
    private final SessionRepository sessions;
    private final PasswordHasher hasher;
    private final Clock clock;
    private final AuthProperties properties;
    private final AuthThrottle throttle;

    public AuthService(UserRepository users, SessionRepository sessions, PasswordHasher hasher, Clock clock,
                       AuthProperties properties, AuthThrottle throttle) {
        this.users = users;
        this.sessions = sessions;
        this.hasher = hasher;
        this.clock = clock;
        this.properties = properties;
        this.throttle = throttle;
    }

    @Transactional
    public SessionResponse register(RegistrationRequest request) {
        ensureUnique(request);
        NewUser user = new NewUser(request.nombres(), request.apellidos(), request.dni(), request.email(),
                request.usuario(), hasher.hash(request.contrasena()), request.telefono());
        int id = users.insertClient(user, clock.instant());
        log.info("Cliente registrado idUsuario={}", id);
        return startSession(loadUser(id));
    }

    @Transactional
    public SessionResponse login(LoginRequest request, String clientIp) {
        Optional<UserAccount> found = users.findByIdentifier(request.identificador().trim());
        // Se cuenta por id para que alternar usuario y correo de la misma cuenta no duplique los intentos.
        String accountKey = found.map(a -> "id:" + a.id()).orElse("identificador:" + request.identificador());
        throttle.beforeLogin(accountKey, clientIp);
        UserAccount account = found.filter(a -> hasher.matches(request.contrasena(), a.contrasenaHash()))
                .orElseThrow(() -> {
                    throttle.loginFailed(accountKey, clientIp);
                    log.warn("Inicio de sesión fallido ip={}", clientIp);
                    return new AuthenticationException(INVALID_CREDENTIALS);
                });
        throttle.loginSucceeded(accountKey);
        if (!account.isActive()) {
            throw new AuthenticationException("Tu cuenta está desactivada");
        }
        return startSession(account);
    }

    public void logout(String token) {
        sessions.delete(SessionTokens.sha256(token));
    }

    /** Resuelve el usuario de un token Bearer; falla si falta, venció o la cuenta fue desactivada. */
    public UserView authenticate(String token) {
        if (token == null || token.isBlank()) {
            throw new AuthenticationException("Inicia sesión para continuar");
        }
        return sessions.findUserId(SessionTokens.sha256(token), clock.instant())
                .flatMap(users::findById)
                .filter(UserAccount::isActive)
                .map(UserView::from)
                .orElseThrow(() -> new AuthenticationException("Tu sesión expiró. Inicia sesión de nuevo"));
    }

    public UserView requireAdmin(UserView user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Esta acción es solo para administradores");
        }
        return user;
    }

    private SessionResponse startSession(UserAccount account) {
        Instant now = clock.instant();
        Instant expires = now.plus(properties.sessionDuration());
        String token = SessionTokens.newToken();
        sessions.create(SessionTokens.sha256(token), account.id(), now, expires);
        users.touchLastAccess(account.id(), now);
        log.info("Sesión iniciada idUsuario={} rol={}", account.id(), account.rol());
        return new SessionResponse(token, expires, UserView.from(loadUser(account.id())));
    }

    private UserAccount loadUser(int id) {
        return users.findById(id).orElseThrow(() -> new IllegalStateException("Usuario recién guardado no encontrado: " + id));
    }

    private void ensureUnique(RegistrationRequest request) {
        if (users.existsByEmail(request.email())) {
            throw new ConflictException("Ya existe una cuenta con ese correo");
        }
        if (users.existsByUsername(request.usuario())) {
            throw new ConflictException("Ya existe una cuenta con ese nombre de usuario");
        }
        if (users.existsByDni(request.dni())) {
            throw new ConflictException("Ya existe una cuenta con ese DNI");
        }
    }
}
