package pe.edu.utp.omnimelody.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

class MaintenanceApiTest extends ApiIntegrationTest {

    private static final int FLAUTA = 8;
    private static final String TRANSFER = "\"metodoPago\":\"TRANSFERENCIA\"";

    @Autowired
    private MaintenanceJobs jobs;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void unaTransferenciaSinPagarPorMasDe48HorasSeCancelaYSeAvisaAlCliente() throws Exception {
        String customer = newCustomer();
        int expired = orderId(buy(customer, FLAUTA, TRANSFER));
        int recent = orderId(buy(newCustomer(), FLAUTA, TRANSFER));
        backdateOrder(expired, Duration.ofHours(49));

        jobs.cancelUnpaidTransfers();

        assertThat(orderStatus(expired)).isEqualTo("CANCELADO");
        assertThat(jdbc.queryForObject("SELECT estado FROM pago WHERE id_pedido = ?", String.class, expired)).isEqualTo("RECHAZADO");
        assertThat(orderStatus(recent)).isEqualTo("PENDIENTE_PAGO");
        getJson("/api/buzon", customer).andExpect(jsonPath("$[*].asunto", hasItem("Pedido N.º " + expired + " cancelado")));
    }

    @Test
    void unaTransferenciaYaCanceladaNoSePuedeConfirmar() throws Exception {
        int order = orderId(buy(newCustomer(), FLAUTA, TRANSFER));
        backdateOrder(order, Duration.ofDays(3));
        jobs.cancelUnpaidTransfers();

        expectError(send(post("/api/admin/pedidos/" + order + "/confirmar-transferencia"), adminToken()), 409, "ConflictError");
    }

    @Test
    void lasSesionesVencidasYLosTokensUsadosSeBorranSinCerrarLasVigentes() throws Exception {
        String active = newCustomer();
        int userId = JsonPath.read(getJson("/api/auth/sesion", active).andReturn().getResponse().getContentAsString(), "$.id");
        String expiredHash = "e".repeat(64);
        jdbc.update("INSERT INTO sesion (token, id_usuario, fecha_expiracion) VALUES (?, ?, ?)",
                expiredHash, userId, Timestamp.from(Instant.now().minus(Duration.ofHours(1))));
        jdbc.update("INSERT INTO token_recuperacion (id_usuario, token_hash, fecha_expiracion, usado) VALUES (?, ?, ?, TRUE)",
                userId, "u".repeat(64), Timestamp.from(Instant.now().plus(Duration.ofHours(1))));

        jobs.purgeExpiredSessions();

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sesion WHERE token = ?", Integer.class, expiredHash)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM token_recuperacion WHERE token_hash = ?", Integer.class, "u".repeat(64))).isZero();
        getJson("/api/auth/sesion", active).andExpect(status().isOk());
    }

    @Test
    void cadaEjecucionQuedaRegistradaYSoloElAdministradorLaConsulta() throws Exception {
        jobs.purgeExpiredSessions();

        getJson("/api/admin/mantenimiento", adminToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tarea").value(MaintenanceJobs.PURGE_SESSIONS))
                .andExpect(jsonPath("$[0].origen").value("APP"))
                .andExpect(jsonPath("$[0].resultado").value("OK"))
                .andExpect(jsonPath("$[0].duracionMs").isNumber());
        expectError(getJson("/api/admin/mantenimiento", newCustomer()), 403, "ForbiddenError");
    }

    private static int orderId(String checkoutResponse) {
        return JsonPath.read(checkoutResponse, "$.pedido.id");
    }

    private void backdateOrder(int orderId, Duration age) {
        jdbc.update("UPDATE pedido SET fecha_pedido = ? WHERE id_pedido = ?", Timestamp.from(Instant.now().minus(age)), orderId);
    }

    private String orderStatus(int orderId) {
        return jdbc.queryForObject("SELECT estado FROM pedido WHERE id_pedido = ?", String.class, orderId);
    }
}
