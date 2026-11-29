package pe.edu.utp.omnimelody.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.shared.error.TooManyRequestsException;

class AttemptLimiterTest {

    private static final Instant START = Instant.parse("2026-11-28T15:00:00Z");
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX = 3;

    private final AtomicReference<Instant> now = new AtomicReference<>(START);
    private AttemptLimiter limiter;

    @BeforeEach
    void setUp() {
        Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        limiter = new AttemptLimiter(MAX, WINDOW, clock);
    }

    @Test
    void permiteIntentosHastaElMaximo() {
        record(MAX - 1);

        limiter.check("ana");
    }

    @Test
    void alLlegarAlMaximoBloqueaYDiceCuantoFaltaParaReintentar() {
        record(MAX);
        now.set(START.plus(Duration.ofMinutes(5)));

        assertThatThrownBy(() -> limiter.check("ana"))
                .isInstanceOfSatisfying(TooManyRequestsException.class,
                        e -> assertThat(e.retryAfter()).isEqualTo(Duration.ofMinutes(10)));
    }

    @Test
    void alTerminarLaVentanaVuelveAPermitir() {
        record(MAX);
        now.set(START.plus(WINDOW));

        limiter.check("ana");
    }

    @Test
    void reiniciarBorraLosIntentosDeEsaClave() {
        record(MAX);

        limiter.reset("ana");

        limiter.check("ana");
    }

    @Test
    void cadaClaveSeCuentaPorSeparado() {
        record(MAX);

        limiter.check("luis");
    }

    @Test
    void lasClavesNoDistinguenMayusculasNiEspacios() {
        for (int i = 0; i < MAX; i++) {
            limiter.record(" ANA ");
        }

        assertThatThrownBy(() -> limiter.check("ana")).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void unaClaveNulaOVaciaSeCuentaComoAnonima() {
        for (int i = 0; i < MAX; i++) {
            limiter.record(null);
        }

        assertThatThrownBy(() -> limiter.check("")).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void rechazaUnaConfiguracionInvalida() {
        Clock clock = Clock.systemUTC();
        assertThatThrownBy(() -> new AttemptLimiter(0, WINDOW, clock)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AttemptLimiter(MAX, Duration.ZERO, clock)).isInstanceOf(IllegalArgumentException.class);
    }

    private void record(int times) {
        for (int i = 0; i < times; i++) {
            limiter.record("ana");
        }
    }
}
