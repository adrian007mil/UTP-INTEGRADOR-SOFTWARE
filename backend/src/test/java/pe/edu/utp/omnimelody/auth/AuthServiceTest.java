package pe.edu.utp.omnimelody.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.utp.omnimelody.shared.error.AuthenticationException;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.ForbiddenException;
import pe.edu.utp.omnimelody.shared.error.TooManyRequestsException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-28T15:00:00Z");
    private static final Duration SESSION = Duration.ofHours(8);

    private static final String IP = "203.0.113.7";

    @Mock private UserRepository users;
    @Mock private SessionRepository sessions;
    @Mock private PasswordHasher hasher;
    private AuthService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new AuthService(users, sessions, hasher, clock, new AuthProperties(SESSION), new AuthThrottle(clock));
    }

    private static UserAccount account(int id, Role rol, String estado) {
        return new UserAccount(id, rol, "Lucía", "Fernández", "70000001", "cliente@omnimelody.pe", "cliente.demo",
                "$2a$hash", "987654321", estado, NOW, null);
    }

    private static RegistrationRequest registration() {
        return new RegistrationRequest("Ana", "Torres", "71234567", "ana@correo.pe", "ana.t", "", "Clave2026", "Clave2026");
    }

    @Test
    void loginCorrectoCreaSesionConExpiracionYDevuelveUsuarioSinHash() {
        UserAccount cliente = account(2, Role.CLIENTE, "A");
        when(users.findByIdentifier("cliente.demo")).thenReturn(Optional.of(cliente));
        when(users.findById(2)).thenReturn(Optional.of(cliente));
        when(hasher.matches("Demo2026!", "$2a$hash")).thenReturn(true);

        SessionResponse response = service.login(new LoginRequest(" cliente.demo ", "Demo2026!"), IP);

        assertThat(response.token()).hasSize(64);
        assertThat(response.expira()).isEqualTo(NOW.plus(SESSION));
        assertThat(response.usuario().usuario()).isEqualTo("cliente.demo");
        verify(sessions).create(eq(SessionTokens.sha256(response.token())), eq(2), eq(NOW), eq(NOW.plus(SESSION)));
        verify(users).touchLastAccess(2, NOW);
    }

    @Test
    void contrasenaIncorrectaYUsuarioInexistenteDanElMismoMensaje() {
        when(users.findByIdentifier("cliente.demo")).thenReturn(Optional.of(account(2, Role.CLIENTE, "A")));
        when(hasher.matches(anyString(), anyString())).thenReturn(false);
        when(users.findByIdentifier("nadie")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("cliente.demo", "mala"), IP))
                .isInstanceOf(AuthenticationException.class).hasMessage("Usuario o contraseña incorrectos");
        assertThatThrownBy(() -> service.login(new LoginRequest("nadie", "mala"), IP))
                .isInstanceOf(AuthenticationException.class).hasMessage("Usuario o contraseña incorrectos");
        verify(sessions, never()).create(anyString(), anyInt(), any(), any());
    }

    @Test
    void alternarUsuarioYCorreoDeLaMismaCuentaNoDaIntentosExtra() {
        UserAccount cliente = account(2, Role.CLIENTE, "A");
        when(users.findByIdentifier(anyString())).thenReturn(Optional.of(cliente));
        when(hasher.matches(anyString(), anyString())).thenReturn(false);
        for (int i = 0; i < AuthThrottle.LOGIN_FAILURES_PER_ACCOUNT; i++) {
            String identifier = i % 2 == 0 ? "cliente.demo" : "cliente@omnimelody.pe";
            assertThatThrownBy(() -> service.login(new LoginRequest(identifier, "mala"), IP)).isInstanceOf(AuthenticationException.class);
        }

        assertThatThrownBy(() -> service.login(new LoginRequest("cliente.demo", "mala"), "198.51.100.1"))
                .isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void cuentaDesactivadaNoPuedeIniciarSesion() {
        when(users.findByIdentifier("cliente.demo")).thenReturn(Optional.of(account(2, Role.CLIENTE, "I")));
        when(hasher.matches(anyString(), anyString())).thenReturn(true);

        assertThatThrownBy(() -> service.login(new LoginRequest("cliente.demo", "Demo2026!"), IP))
                .isInstanceOf(AuthenticationException.class).hasMessageContaining("desactivada");
    }

    @Test
    void registroRechazaCorreoRepetido() {
        when(users.existsByEmail("ana@correo.pe")).thenReturn(true);

        assertThatThrownBy(() -> service.register(registration()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("correo");
        verify(users, never()).insertClient(any(), any());
    }

    @Test
    void registroGuardaHashYNoLaContrasena() {
        when(hasher.hash("Clave2026")).thenReturn("$2a$nuevo");
        when(users.insertClient(any(), eq(NOW))).thenReturn(7);
        when(users.findById(7)).thenReturn(Optional.of(account(7, Role.CLIENTE, "A")));

        service.register(registration());

        NewUser expected = new NewUser("Ana", "Torres", "71234567", "ana@correo.pe", "ana.t", "$2a$nuevo", "");
        verify(users).insertClient(eq(expected), eq(NOW));
    }

    @Test
    void tokenVacioOAusenteExigeIniciarSesion() {
        assertThatThrownBy(() -> service.authenticate(null)).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.authenticate("  ")).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void tokenVencidoOCuentaDesactivadaNoAutentica() {
        when(sessions.findUserId(SessionTokens.sha256("vencido"), NOW)).thenReturn(Optional.empty());
        when(sessions.findUserId(SessionTokens.sha256("inactivo"), NOW)).thenReturn(Optional.of(2));
        when(users.findById(2)).thenReturn(Optional.of(account(2, Role.CLIENTE, "I")));

        assertThatThrownBy(() -> service.authenticate("vencido")).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.authenticate("inactivo")).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void soloElAdministradorPasaRequireAdmin() {
        UserView admin = UserView.from(account(1, Role.ADMIN, "A"));
        UserView cliente = UserView.from(account(2, Role.CLIENTE, "A"));

        assertThat(service.requireAdmin(admin)).isEqualTo(admin);
        assertThatThrownBy(() -> service.requireAdmin(cliente)).isInstanceOf(ForbiddenException.class);
    }
}
