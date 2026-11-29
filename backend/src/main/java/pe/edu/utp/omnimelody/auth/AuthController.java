package pe.edu.utp.omnimelody.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final PasswordResetService passwordReset;

    public AuthController(AuthService auth, PasswordResetService passwordReset) {
        this.auth = auth;
        this.passwordReset = passwordReset;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse register(@Valid @RequestBody RegistrationRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return auth.login(request, http.getRemoteAddr());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        String token = BearerToken.from(request);
        if (token != null) {
            auth.logout(token);
        }
    }

    @GetMapping("/sesion")
    public UserView currentUser(@CurrentUser UserView user) {
        return user;
    }

    public record ResetRequest(String email) {
    }

    @PostMapping("/recuperar")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> requestReset(@RequestBody ResetRequest request, HttpServletRequest http) {
        passwordReset.request(request.email(), http.getRemoteAddr());
        return Map.of("mensaje", "Si el correo está registrado, te enviamos un enlace para restablecer tu contraseña");
    }

    @GetMapping("/recuperar/{token}")
    public Map<String, Boolean> checkReset(@PathVariable String token) {
        return Map.of("valido", passwordReset.isValid(token));
    }

    @PostMapping("/restablecer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody NewPasswordRequest request) {
        passwordReset.reset(request);
    }
}
