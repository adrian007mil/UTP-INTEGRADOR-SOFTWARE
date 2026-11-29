package pe.edu.utp.omnimelody.monitoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

@TestPropertySource(properties = {
        "omnimelody.monitoring.token=" + MonitoringApiTest.TOKEN,
        "omnimelody.monitoring.require-token=true",
        "management.defaults.metrics.export.enabled=true",
        "management.prometheus.metrics.export.enabled=true"})
class MonitoringApiTest extends ApiIntegrationTest {

    static final String TOKEN = "token-de-monitoreo-prueba";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void lasSondasDeSaludQuedanAbiertasParaElBalanceadorDeRailway() throws Exception {
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/info")).andExpect(status().isOk());
    }

    @Test
    void lasMetricasSinTokenSeRechazanConElFormatoDeErrorDeLaApi() throws Exception {
        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.error").value("AuthError"));
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenIncorrectoTambienSeRechaza() throws Exception {
        mvc.perform(get("/actuator/prometheus").header("Authorization", "Bearer otro-token-cualquiera"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/prometheus").header("Authorization", TOKEN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conElTokenPrometheusRecibeLasMetricasTecnicasYDeNegocio() throws Exception {
        getJson("/api/productos");

        mvc.perform(get("/actuator/prometheus").header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("http_server_requests_seconds_count")))
                .andExpect(content().string(containsString("omnimelody_inventario_alertas_pendientes")))
                .andExpect(content().string(containsString("omnimelody_pedidos_pendientes_pago")))
                .andExpect(content().string(containsString("application=\"omnimelody\"")));
    }

    @Test
    void laAntiguedadDelUltimoRespaldoSaleDeLaBitacoraDelCron() throws Exception {
        jdbc.update("INSERT INTO registro_mantenimiento (tarea, origen, resultado, fecha) VALUES ('respaldo-bd', 'CRON', 'OK', ?)",
                Timestamp.from(Instant.now().minus(Duration.ofHours(2))));
        jdbc.update("INSERT INTO registro_mantenimiento (tarea, origen, resultado, fecha) VALUES ('respaldo-bd', 'CRON', 'ERROR', ?)",
                Timestamp.from(Instant.now()));

        String metrics = mvc.perform(get("/actuator/prometheus").header("Authorization", "Bearer " + TOKEN))
                .andReturn().getResponse().getContentAsString();

        Matcher line = Pattern.compile("omnimelody_mantenimiento_respaldo_antiguedad_seconds\\{[^}]*} ([0-9.E]+)").matcher(metrics);
        assertThat(line.find()).isTrue();
        assertThat(Double.parseDouble(line.group(1))).isBetween(7_100.0, 7_300.0);
    }
}
