package pe.edu.utp.omnimelody;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Base de las pruebas de integración: contexto completo, migraciones de Flyway y H2 en modo MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    protected MockMvc mvc;

    protected ResultActions getJson(String path) throws Exception {
        return mvc.perform(get(path).accept(MediaType.APPLICATION_JSON));
    }

    protected ResultActions getJson(String path, String token) throws Exception {
        return mvc.perform(get(path).header("Authorization", "Bearer " + token).accept(MediaType.APPLICATION_JSON));
    }

    protected ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON));
    }

    protected ResultActions postJson(String path, String body, String token) throws Exception {
        return send(post(path).content(body), token);
    }

    /** Registra un cliente nuevo y devuelve su token; cada prueba de flujo usa el suyo para no compartir estado. */
    protected String newCustomer() throws Exception {
        int n = SEQUENCE.incrementAndGet();
        String body = """
                {"nombres":"Prueba","apellidos":"Cliente","dni":"%08d","email":"cliente%d@prueba.pe","usuario":"cliente_%d",
                 "telefono":"","contrasena":"Clave2026","confirmacion":"Clave2026"}""".formatted(60_000_000 + n, n, n);
        String response = postJson("/api/auth/registro", body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    protected static void expectError(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(jsonPath("$.error").value(code))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(header().exists("X-Request-Id"));
    }
}
