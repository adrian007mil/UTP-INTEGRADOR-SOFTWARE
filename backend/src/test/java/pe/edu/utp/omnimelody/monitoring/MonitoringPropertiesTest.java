package pe.edu.utp.omnimelody.monitoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MonitoringPropertiesTest {

    @Test
    void enProduccionSinTokenLaAplicacionNoArranca() {
        assertThatThrownBy(() -> new MonitoringProperties("", true))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MONITORING_TOKEN");
        assertThatThrownBy(() -> new MonitoringProperties(null, true)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unTokenCortoSeRechazaPorqueSeriaFacilDeAdivinar() {
        assertThatThrownBy(() -> new MonitoringProperties("corto", false))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("16");
    }

    @Test
    void enDesarrolloSinTokenLasMetricasQuedanAbiertas() {
        MonitoringProperties properties = new MonitoringProperties(null, false);

        assertThat(properties.protectsMetrics()).isFalse();
        assertThat(properties.accepts(null)).isTrue();
    }

    @Test
    void conTokenSoloSeAceptaElTokenExacto() {
        MonitoringProperties properties = new MonitoringProperties("0123456789abcdef", false);

        assertThat(properties.protectsMetrics()).isTrue();
        assertThat(properties.accepts("0123456789abcdef")).isTrue();
        assertThat(properties.accepts("0123456789abcdeX")).isFalse();
        assertThat(properties.accepts("")).isFalse();
        assertThat(properties.accepts(null)).isFalse();
    }
}
