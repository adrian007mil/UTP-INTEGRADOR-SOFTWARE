package pe.edu.utp.omnimelody.shared.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

/** Errores del propio framework (método, formato): son culpa del cliente y no deben responder 500. */
class ErrorHandlingApiTest extends ApiIntegrationTest {

    @Test
    void unMetodoNoPermitidoResponde405YDiceCualesSi() throws Exception {
        expectError(mvc.perform(get("/api/auth/login").accept(MediaType.APPLICATION_JSON)), 405, "RequestError");
        mvc.perform(get("/api/auth/login")).andExpect(header().string("Allow", "POST"));
    }

    @Test
    void unFormatoNoSoportadoResponde415() throws Exception {
        expectError(mvc.perform(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("hola")), 415, "RequestError");
    }
}
