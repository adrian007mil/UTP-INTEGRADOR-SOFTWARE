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
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Base de las pruebas de integración: contexto completo, migraciones de Flyway y H2 en modo MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RecordingEmailSender.Config.class)
public abstract class ApiIntegrationTest {

    protected static final String APPROVED_CARD = """
            "metodoPago":"TARJETA","detallesPago":{"numero":"4111 1111 1111 1111","titular":"Prueba Cliente","vencimiento":"12/30","cvv":"123"}""";
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected RecordingEmailSender mail;

    /** Cliente creado para una prueba: cada una usa el suyo para no compartir estado. */
    protected record Customer(String token, String email, String usuario) {
    }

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

    protected Customer newCustomerAccount() throws Exception {
        int n = SEQUENCE.incrementAndGet();
        String email = "cliente" + n + "@prueba.pe";
        String usuario = "cliente_" + n;
        String body = """
                {"nombres":"Prueba","apellidos":"Cliente","dni":"%08d","email":"%s","usuario":"%s",
                 "telefono":"","contrasena":"Clave2026","confirmacion":"Clave2026"}""".formatted(60_000_000 + n, email, usuario);
        String response = postJson("/api/auth/registro", body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Customer(JsonPath.read(response, "$.token"), email, usuario);
    }

    protected String newCustomer() throws Exception {
        return newCustomerAccount().token();
    }

    protected String login(String identificador, String contrasena) throws Exception {
        String body = "{\"identificador\":\"" + identificador + "\",\"contrasena\":\"" + contrasena + "\"}";
        return JsonPath.read(postJson("/api/auth/login", body).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.token");
    }

    protected String adminToken() throws Exception {
        return login("admin", "Admin2026!");
    }

    protected int addAddress(String token) throws Exception {
        String body = postJson("/api/direcciones", """
                {"alias":"Casa","direccion":"Av. Arequipa 1234","distrito":"Lince","provincia":"Lima","departamento":"Lima",
                 "referencia":"","telefono":"987654321"}""", token).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    /** Compra un producto con la tarjeta aprobada (o con transferencia) y devuelve la respuesta del checkout. */
    protected String buy(String token, int productId, String payment) throws Exception {
        int address = addAddress(token);
        postJson("/api/carrito/items", "{\"idProducto\":" + productId + "}", token).andExpect(status().isOk());
        String body = "{\"idDireccion\":" + address + "," + payment + ",\"comprobante\":{\"tipo\":\"BOLETA\"}}";
        return postJson("/api/pedidos", body, token).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    protected static void expectError(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(jsonPath("$.error").value(code))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(header().exists("X-Request-Id"));
    }
}
