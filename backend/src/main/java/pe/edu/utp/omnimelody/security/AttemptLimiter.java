package pe.edu.utp.omnimelody.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import pe.edu.utp.omnimelody.shared.error.TooManyRequestsException;

/**
 * Cuenta intentos por clave en una ventana fija que empieza con el primero. Al llegar al máximo, la clave queda
 * bloqueada hasta que termina la ventana. Vive en memoria: con una sola instancia en Railway es suficiente y un
 * reinicio solo devuelve los intentos, nunca bloquea a nadie de más.
 */
public final class AttemptLimiter {

    // Tope de claves en memoria: un atacante que rota IPs no puede agotar el heap.
    private static final int MAX_TRACKED_KEYS = 10_000;
    private static final long SECONDS_PER_MINUTE = 60;

    private record Window(Instant start, int attempts) {
    }

    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public AttemptLimiter(int maxAttempts, Duration window, Clock clock) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("El máximo de intentos debe ser al menos 1");
        }
        if (window == null || window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("La ventana de intentos debe ser positiva");
        }
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.clock = clock;
    }

    /** Falla con 429 si la clave agotó sus intentos en la ventana actual. */
    public void check(String key) {
        Instant now = clock.instant();
        Window current = windows.get(normalize(key));
        if (current != null && isOpen(current, now) && current.attempts() >= maxAttempts) {
            Duration remaining = Duration.between(now, current.start().plus(window));
            throw new TooManyRequestsException(message(remaining), remaining);
        }
    }

    public void record(String key) {
        Instant now = clock.instant();
        if (windows.size() >= MAX_TRACKED_KEYS) {
            windows.values().removeIf(w -> !isOpen(w, now));
        }
        windows.merge(normalize(key), new Window(now, 1),
                (old, fresh) -> isOpen(old, now) ? new Window(old.start(), old.attempts() + 1) : fresh);
    }

    public void reset(String key) {
        windows.remove(normalize(key));
    }

    private boolean isOpen(Window w, Instant now) {
        return now.isBefore(w.start().plus(window));
    }

    private static String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase(Locale.ROOT);
    }

    private static String message(Duration remaining) {
        long minutes = Math.max(1, (remaining.toSeconds() + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE);
        return "Demasiados intentos. Vuelve a intentarlo en " + minutes + (minutes == 1 ? " minuto" : " minutos");
    }
}
