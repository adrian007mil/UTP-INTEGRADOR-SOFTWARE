package pe.edu.utp.omnimelody.security;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

class SecurityHeadersApiTest extends ApiIntegrationTest {

    @Test
    void laPaginaPrincipalLlevaUnaPoliticaDeContenidoEstricta() throws Exception {
        expectHardened(mvc.perform(get("/index.html")).andExpect(status().isOk()))
                .andExpect(header().string("Content-Security-Policy", allOf(
                        containsString("default-src 'self'"),
                        containsString("script-src 'self'"),
                        containsString("style-src 'self';"),
                        containsString("font-src 'self';"),
                        containsString("frame-ancestors 'none'"),
                        containsString("object-src 'none'"),
                        containsString("frame-src https://www.youtube-nocookie.com"),
                        not(containsString("unsafe-inline")),
                        not(containsString("unsafe-eval")))));
    }

    @Test
    void lasRespuestasDeLaApiNoSeGuardanEnCache() throws Exception {
        expectHardened(getJson("/api/productos").andExpect(status().isOk()))
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void losErroresTambienLlevanLasCabeceras() throws Exception {
        expectHardened(getJson("/api/no-existe").andExpect(status().isNotFound()))
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void sinHttpsConfiguradoNoSeEnviaHsts() throws Exception {
        getJson("/api/productos").andExpect(header().doesNotExist("Strict-Transport-Security"));
    }

    private static ResultActions expectHardened(ResultActions result) throws Exception {
        return result.andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy", containsString("camera=()")))
                .andExpect(header().string("Cross-Origin-Opener-Policy", "same-origin"))
                .andExpect(header().exists("Content-Security-Policy"));
    }
}
