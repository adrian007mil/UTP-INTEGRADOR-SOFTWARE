package pe.edu.utp.omnimelody.auth;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

class AuthApiTest extends ApiIntegrationTest {

    private static final String DEMO_LOGIN = """
            {"identificador":"cliente.demo","contrasena":"Demo2026!"}""";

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
    void cuerpoMalFormadoDevuelve400() throws Exception {
        expectError(postJson("/api/auth/login", "{no es json"), 400, "ValidationError");
    }
}
