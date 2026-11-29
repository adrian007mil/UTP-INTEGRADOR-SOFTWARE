package pe.edu.utp.omnimelody.auth;

import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Component;
import pe.edu.utp.omnimelody.security.AttemptLimiter;

/**
 * Límites contra fuerza bruta (OWASP A07): por cuenta frena adivinar la contraseña de alguien; por IP frena probar
 * muchas cuentas desde el mismo equipo. En recuperación, el límite por correo evita inundar un buzón ajeno.
 */
@Component
public class AuthThrottle {

    static final Duration WINDOW = Duration.ofMinutes(15);
    static final int LOGIN_FAILURES_PER_ACCOUNT = 5;
    static final int LOGIN_FAILURES_PER_IP = 20;
    static final int RESET_REQUESTS_PER_EMAIL = 3;
    static final int RESET_REQUESTS_PER_IP = 10;

    private final AttemptLimiter loginByAccount;
    private final AttemptLimiter loginByIp;
    private final AttemptLimiter resetByEmail;
    private final AttemptLimiter resetByIp;

    public AuthThrottle(Clock clock) {
        loginByAccount = new AttemptLimiter(LOGIN_FAILURES_PER_ACCOUNT, WINDOW, clock);
        loginByIp = new AttemptLimiter(LOGIN_FAILURES_PER_IP, WINDOW, clock);
        resetByEmail = new AttemptLimiter(RESET_REQUESTS_PER_EMAIL, WINDOW, clock);
        resetByIp = new AttemptLimiter(RESET_REQUESTS_PER_IP, WINDOW, clock);
    }

    public void beforeLogin(String accountKey, String clientIp) {
        loginByAccount.check(accountKey);
        loginByIp.check(clientIp);
    }

    public void loginFailed(String accountKey, String clientIp) {
        loginByAccount.record(accountKey);
        loginByIp.record(clientIp);
    }

    /** Solo se reinicia la cuenta: la IP sigue sumando para que acertar una cuenta no habilite probar otras. */
    public void loginSucceeded(String accountKey) {
        loginByAccount.reset(accountKey);
    }

    /** Toda solicitud cuenta, exista o no el correo, para no revelar qué cuentas están registradas. */
    public void resetRequested(String email, String clientIp) {
        resetByEmail.check(email);
        resetByIp.check(clientIp);
        resetByEmail.record(email);
        resetByIp.record(clientIp);
    }
}
