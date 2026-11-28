package pe.edu.utp.omnimelody.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

/** RF-03 (recuperación por correo), RF-04 (perfil) y RF-24 (reseñas de compras verificadas). */
class AccountApiTest extends ApiIntegrationTest {

    private static final Pattern RESET_LINK = Pattern.compile("#/restablecer/([0-9a-f]{64})");
    private static final int FLAUTA = 8;

    private String resetTokenFor(Customer customer) throws Exception {
        postJson("/api/auth/recuperar", "{\"email\":\"" + customer.email().toUpperCase() + "\"}").andExpect(status().isAccepted());
        Matcher link = RESET_LINK.matcher(mail.awaitFor(customer.email(), "Restablece").html());
        assertThat(link.find()).isTrue();
        return link.group(1);
    }

    @Test
    void elEnlaceDeRecuperacionCambiaLaContrasenaUnaSolaVezYCierraLasSesiones() throws Exception {
        Customer customer = newCustomerAccount();
        String token = resetTokenFor(customer);
        String body = "{\"token\":\"" + token + "\",\"contrasena\":\"NuevaClave1\",\"confirmacion\":\"NuevaClave1\"}";

        getJson("/api/auth/recuperar/" + token).andExpect(jsonPath("$.valido").value(true));
        postJson("/api/auth/restablecer", body).andExpect(status().isNoContent());

        login(customer.usuario(), "NuevaClave1");
        expectError(getJson("/api/auth/sesion", customer.token()), 401, "AuthError");
        getJson("/api/auth/recuperar/" + token).andExpect(jsonPath("$.valido").value(false));
        expectError(postJson("/api/auth/restablecer", body), 401, "AuthError");
    }

    @Test
    void unCorreoNoRegistradoRecibeLaMismaRespuestaYNoSeEnviaNada() throws Exception {
        postJson("/api/auth/recuperar", "{\"email\":\"nadie@prueba.pe\"}").andExpect(status().isAccepted())
                .andExpect(jsonPath("$.mensaje").exists());
        Thread.sleep(200);
        assertThat(mail.find("nadie@prueba.pe", "")).isEmpty();
    }

    @Test
    void restablecerExigeContrasenaValidaYConfirmada() throws Exception {
        Customer customer = newCustomerAccount();
        String token = resetTokenFor(customer);

        postJson("/api/auth/restablecer", "{\"token\":\"" + token + "\",\"contrasena\":\"corta\",\"confirmacion\":\"otra\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.contrasena").exists())
                .andExpect(jsonPath("$.campos.confirmacion").exists());
    }

    @Test
    void elClienteActualizaSusDatosYSuContrasena() throws Exception {
        Customer customer = newCustomerAccount();
        String profile = "{\"nombres\":\"Lucía\",\"apellidos\":\"Quispe\",\"email\":\"Nuevo." + customer.usuario() + "@Prueba.pe\",\"telefono\":\"912345678\"}";

        send(put("/api/perfil").content(profile), customer.token()).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nuevo." + customer.usuario() + "@prueba.pe"))
                .andExpect(jsonPath("$.telefono").value("912345678"));
        expectError(postJson("/api/perfil/contrasena", "{\"actual\":\"mala\",\"contrasena\":\"OtraClave9\",\"confirmacion\":\"OtraClave9\"}",
                customer.token()), 401, "AuthError");
        postJson("/api/perfil/contrasena", "{\"actual\":\"Clave2026\",\"contrasena\":\"OtraClave9\",\"confirmacion\":\"OtraClave9\"}",
                customer.token()).andExpect(status().isNoContent());
        login(customer.usuario(), "OtraClave9");
    }

    @Test
    void noSePuedeUsarElCorreoDeOtraCuenta() throws Exception {
        Customer first = newCustomerAccount();
        Customer second = newCustomerAccount();
        String profile = "{\"nombres\":\"Ana\",\"apellidos\":\"Torres\",\"email\":\"" + first.email() + "\",\"telefono\":\"\"}";

        expectError(send(put("/api/perfil").content(profile), second.token()), 409, "ConflictError");
    }

    @Test
    void soloQuienComproPuedeResenarYUnaSolaVez() throws Exception {
        Customer buyer = newCustomerAccount();
        String review = "{\"calificacion\":5,\"comentario\":\"Suena muy bien para empezar\"}";

        getJson("/api/productos/" + FLAUTA + "/resenas/permiso", buyer.token()).andExpect(jsonPath("$.puede").value(false));
        expectError(postJson("/api/productos/" + FLAUTA + "/resenas", review, buyer.token()), 403, "ForbiddenError");

        buy(buyer.token(), FLAUTA, APPROVED_CARD);
        postJson("/api/productos/" + FLAUTA + "/resenas", review, buyer.token()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.autor").value("Prueba C."))
                .andExpect(jsonPath("$.resena.calificacion").value(5));
        expectError(postJson("/api/productos/" + FLAUTA + "/resenas", review, buyer.token()), 409, "ConflictError");
        getJson("/api/productos/" + FLAUTA + "/resenas").andExpect(status().isOk()).andExpect(jsonPath("$[?(@.autor == 'Prueba C.')]", hasSize(
                org.hamcrest.Matchers.greaterThanOrEqualTo(1))));
    }

    @Test
    void resenaInvalidaDevuelveLosCampos() throws Exception {
        Customer buyer = newCustomerAccount();
        buy(buyer.token(), FLAUTA, APPROVED_CARD);

        postJson("/api/productos/" + FLAUTA + "/resenas", "{\"calificacion\":9,\"comentario\":\"x\"}", buyer.token())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.calificacion").exists())
                .andExpect(jsonPath("$.campos.comentario").exists());
    }
}
