package pe.edu.utp.omnimelody.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SecurityHeadersFilterTest {

    @Test
    void conHstsActivoExigeHttpsUnAnoIncluyendoSubdominios() throws Exception {
        MockHttpServletResponse response = filter(true, "/");

        assertThat(response.getHeader("Strict-Transport-Security")).isEqualTo("max-age=31536000; includeSubDomains");
    }

    @Test
    void enLosArchivosEstaticosLaCacheLaDecideSpringYNoElFiltro() throws Exception {
        MockHttpServletResponse response = filter(false, "/src/main.js");

        assertThat(response.getHeader("Cache-Control")).isNull();
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
    }

    @Test
    void elActuatorTampocoSeGuardaEnCache() throws Exception {
        assertThat(filter(false, "/actuator/health").getHeader("Cache-Control")).isEqualTo("no-store");
    }

    private static MockHttpServletResponse filter(boolean hsts, String path) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SecurityHeadersFilter(new SecurityProperties(hsts)).doFilter(new MockHttpServletRequest("GET", path), response, new MockFilterChain());
        return response;
    }
}
