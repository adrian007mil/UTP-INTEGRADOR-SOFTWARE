package pe.edu.utp.omnimelody.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class MaintenanceRunnerTest {

    private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");

    private final MaintenanceLogRepository log = mock(MaintenanceLogRepository.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final MaintenanceRunner runner = new MaintenanceRunner(log, registry, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void unaEjecucionExitosaRegistraLasFilasAfectadasYLaHora() {
        int affected = runner.run("limpiar-sesiones", () -> 4);

        assertThat(affected).isEqualTo(4);
        verify(log).record(argThat(run -> run.tarea().equals("limpiar-sesiones") && run.resultado() == MaintenanceRun.Result.OK
                && run.filasAfectadas() == 4 && run.detalle() == null));
        assertThat(registry.get("omnimelody.mantenimiento.ejecuciones").tag("tarea", "limpiar-sesiones").tag("resultado", "OK")
                .counter().count()).isEqualTo(1);
        assertThat(registry.get("omnimelody.mantenimiento.ultima.ejecucion").tag("tarea", "limpiar-sesiones").gauge().value())
                .isEqualTo(NOW.getEpochSecond());
    }

    @Test
    void unaTareaDeclaradaTieneSusContadoresEnCeroAntesDeCorrer() {
        runner.declare("limpiar-sesiones");

        for (String resultado : new String[] {"OK", "ERROR"}) {
            assertThat(registry.get("omnimelody.mantenimiento.ejecuciones").tag("tarea", "limpiar-sesiones").tag("resultado", resultado)
                    .counter().count()).isZero();
        }
    }

    @Test
    void unFalloQuedaRegistradoYNoDetieneAlProgramador() {
        int affected = runner.run("cancelar-transferencias", () -> {
            throw new IllegalStateException("MySQL no responde");
        });

        assertThat(affected).isZero();
        verify(log).record(argThat(run -> run.resultado() == MaintenanceRun.Result.ERROR
                && run.detalle().contains("MySQL no responde")));
        assertThat(registry.get("omnimelody.mantenimiento.ejecuciones").tag("tarea", "cancelar-transferencias").tag("resultado", "ERROR")
                .counter().count()).isEqualTo(1);
    }

    @Test
    void siTampocoSePuedeRegistrarElFalloLaMetricaIgualLoCuenta() {
        MaintenanceLogRepository broken = mock(MaintenanceLogRepository.class);
        org.mockito.Mockito.doThrow(new IllegalStateException("sin base")).when(broken).record(org.mockito.ArgumentMatchers.any());
        MaintenanceRunner fragile = new MaintenanceRunner(broken, registry, Clock.fixed(NOW, ZoneOffset.UTC));

        fragile.run("limpiar-sesiones", () -> {
            throw new IllegalStateException("sin base");
        });

        assertThat(registry.get("omnimelody.mantenimiento.ejecuciones").tag("tarea", "limpiar-sesiones").tag("resultado", "ERROR")
                .counter().count()).isEqualTo(1);
    }
}
