package pe.edu.utp.omnimelody.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

class AuthApiTest extends ApiIntegrationTest {

    private static final String DEMO_LOGIN = """
            {"identificador":"cliente.demo","contrasena":"Demo2026!"}""";
    private static final int LOGIN_FAILURES_ALLOWED = 5;
    private static final int RESET_REQUESTS_PER_EMAIL = 3;

    private ResultActions loginFrom(String ip, String body) throws Exception {
        return mvc.perform(post("/api/auth/login").with(fromIp(ip)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions resetFrom(String ip, String body) throws Exception {
        return mvc.perform(post("/api/auth/recuperar").with(fromIp(ip)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static RequestPostProcessor fromIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    @Test
    void loginDemoDevuelveTokenQueAbreLaSesion() throws Exception {
        String body = postJson("/api/auth/login", DEMO_LOGIN).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.usuario.contrasenaHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.token");

        getJson("/api/auth/sesion", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("cliente.demo"));
    }

    @Test
    void sinTokenOTokenFalsoLaSesionResponde401() throws Exception {
        expectError(getJson("/api/auth/sesion"), 401, "AuthError");
        expectError(getJson("/api/auth/sesion", "token-falso"), 401, "AuthError");
    }

    @Test
    void contrasenaIncorrectaResponde401() throws Exception {
        expectError(postJson("/api/auth/login", """
                {"identificador":"cliente.demo","contrasena":"otra"}"""), 401, "AuthError");
    }

    @Test
    void registroInvalidoDevuelveLosCamposConError() throws Exception {
        postJson("/api/auth/registro", """
                {"nombres":"A","apellidos":"Torres","dni":"123","email":"no-es-correo","usuario":"ana",
                 "contrasena":"soloLetras","confirmacion":"otra"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ValidationError"))
                .andExpect(jsonPath("$.campos.nombres").exists())
                .andExpect(jsonPath("$.campos.dni").value("El DNI debe tener 8 dígitos"))
                .andExpect(jsonPath("$.campos.email").exists())
                .andExpect(jsonPath("$.campos.usuario").exists())
                .andExpect(jsonPath("$.campos.contrasena").exists())
                .andExpect(jsonPath("$.campos.confirmacion").value("Las contraseñas no coinciden"));
    }

    @Test
    void registroValidoCreaClienteYDuplicadoDa409() throws Exception {
        String nuevo = """
                {"nombres":"Ana","apellidos":"Torres","dni":"71234567","email":"Ana@Correo.pe","usuario":"ana.torres",
                 "telefono":"","contrasena":"Clave2026","confirmacion":"Clave2026"}""";

        postJson("/api/auth/registro", nuevo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.email").value("ana@correo.pe"))
                .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"));
        expectError(postJson("/api/auth/registro", nuevo), 409, "ConflictError");
    }

    @Test
    void trasCincoFallosLaCuentaSeBloqueaAunqueLaContrasenaSeaCorrecta() throws Exception {
        Customer victim = newCustomerAccount();
        String wrong = "{\"identificador\":\"" + victim.usuario() + "\",\"contrasena\":\"Adivina1\"}";
        for (int i = 0; i < LOGIN_FAILURES_ALLOWED; i++) {
            expectError(loginFrom("10.0.0.1", wrong), 401, "AuthError");
        }

        String right = "{\"identificador\":\"" + victim.usuario() + "\",\"contrasena\":\"Clave2026\"}";
        expectError(loginFrom("10.0.0.2", right), 429, "TooManyRequestsError");
        loginFrom("10.0.0.2", right).andExpect(header().exists("Retry-After"));
        loginFrom("10.0.0.2", DEMO_LOGIN).andExpect(status().isOk());
    }

    @Test
    void unInicioCorrectoReiniciaLosFallosDeLaCuenta() throws Exception {
        Customer customer = newCustomerAccount();
        String wrong = "{\"identificador\":\"" + customer.usuario() + "\",\"contrasena\":\"Adivina1\"}";
        String right = "{\"identificador\":\"" + customer.usuario() + "\",\"contrasena\":\"Clave2026\"}";
        for (int i = 0; i < LOGIN_FAILURES_ALLOWED - 1; i++) {
            loginFrom("10.0.1.1", wrong);
        }
        loginFrom("10.0.1.1", right).andExpect(status().isOk());

        for (int i = 0; i < LOGIN_FAILURES_ALLOWED - 1; i++) {
            expectError(loginFrom("10.0.1.1", wrong), 401, "AuthError");
        }
    }

    @Test
    void laRecuperacionDeContrasenaLimitaLosEnviosAlMismoCorreo() throws Exception {
        String body = "{\"email\":\"" + newCustomerAccount().email() + "\"}";
        for (int i = 0; i < RESET_REQUESTS_PER_EMAIL; i++) {
            resetFrom("10.0.2." + i, body).andExpect(status().isAccepted());
        }

        expectError(resetFrom("10.0.2.99", body), 429, "TooManyRequestsError");
    }

    @Test
    void cuerpoMalFormadoDevuelve400() throws Exception {
        expectError(postJson("/api/auth/login", "{no es json"), 400, "ValidationError");
    }
}
