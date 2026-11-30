package pe.edu.utp.omnimelody.notification;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BrevoApiEmailSenderTest {

    private static final String API_KEY = "xkeysib-prueba";
    private static final MailProperties PROPERTIES =
            new MailProperties(true, "tienda@omnimelody.pe", "OmniMelody", null, MailTransport.API, API_KEY);

    private MockRestServiceServer brevo;
    private BrevoApiEmailSender sender;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        brevo = MockRestServiceServer.bindTo(builder).build();
        sender = new BrevoApiEmailSender(builder, PROPERTIES);
    }

    @Test
    void enviaElCorreoALaApiDeBrevoConLaClaveYElRemitente() {
        brevo.expect(requestTo(BrevoApiEmailSender.ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", API_KEY))
                .andExpect(jsonPath("$.sender.email").value("tienda@omnimelody.pe"))
                .andExpect(jsonPath("$.sender.name").value("OmniMelody"))
                .andExpect(jsonPath("$.to[0].email").value("cliente@correo.pe"))
                .andExpect(jsonPath("$.subject").value("Recupera tu contraseña"))
                .andExpect(jsonPath("$.htmlContent").value("<p>Hola</p>"))
                .andExpect(jsonPath("$.attachment").doesNotExist())
                .andRespond(withSuccess("{\"messageId\":\"<1@brevo>\"}", MediaType.APPLICATION_JSON));

        sender.send(EmailMessage.withoutAttachments("cliente@correo.pe", "Recupera tu contraseña", "<p>Hola</p>"));

        brevo.verify();
    }

    @Test
    void losAdjuntosViajanEnBase64() {
        byte[] pdf = "%PDF-1.4 comprobante".getBytes(StandardCharsets.UTF_8);
        brevo.expect(requestTo(BrevoApiEmailSender.ENDPOINT))
                .andExpect(jsonPath("$.attachment", Matchers.hasSize(1)))
                .andExpect(jsonPath("$.attachment[0].name").value("B001-1.pdf"))
                .andExpect(jsonPath("$.attachment[0].content").value(Base64.getEncoder().encodeToString(pdf)))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        sender.send(new EmailMessage("cliente@correo.pe", "Confirmación de compra", "<p>Gracias</p>",
                List.of(new EmailMessage.Attachment("B001-1.pdf", "application/pdf", pdf))));

        brevo.verify();
    }

    @Test
    void unRechazoDeBrevoSeInformaComoFalloConElCodigoHttp() {
        brevo.expect(requestTo(BrevoApiEmailSender.ENDPOINT))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("{\"code\":\"unauthorized\"}")
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> sender.send(EmailMessage.withoutAttachments("a@b.pe", "Asunto", "<p>x</p>")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("401")
                .hasMessageNotContaining(API_KEY);
    }
}
