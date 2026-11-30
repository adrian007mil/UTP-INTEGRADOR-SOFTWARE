package pe.edu.utp.omnimelody.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MailPropertiesTest {

    @Test
    void sinTransporteIndicadoSeUsaSmtp() {
        MailProperties properties = new MailProperties(true, "tienda@omnimelody.pe", null, null, null, null);

        assertThat(properties.transport()).isEqualTo(MailTransport.SMTP);
    }

    @Test
    void elTransportePorApiExigeLaClaveDeBrevo() {
        assertThatThrownBy(() -> new MailProperties(true, "tienda@omnimelody.pe", null, null, MailTransport.API, " "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_API_KEY");
    }

    @Test
    void conElCorreoDesactivadoNoSeExigeLaClave() {
        MailProperties properties = new MailProperties(false, null, null, null, MailTransport.API, null);

        assertThat(properties.enabled()).isFalse();
    }

    @Test
    void elRemitenteSigueSiendoObligatorioConElCorreoActivo() {
        assertThatThrownBy(() -> new MailProperties(true, "", null, null, MailTransport.API, "xkeysib-x"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_FROM");
    }
}
