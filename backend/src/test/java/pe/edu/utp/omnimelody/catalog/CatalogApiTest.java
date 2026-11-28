package pe.edu.utp.omnimelody.catalog;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

class CatalogApiTest extends ApiIntegrationTest {

    @Test
    void listaElCatalogoSembradoConLosCamposDeLaInterfaz() throws Exception {
        getJson("/api/productos").andExpect(status().isOk())
                // Al menos los 21 sembrados: otras pruebas (administración) agregan productos a la misma base.
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(21))))
                .andExpect(jsonPath("$[0].nombre").value("Guitarra acústica Sienna"))
                .andExpect(jsonPath("$[0].stock").value(7))
                .andExpect(jsonPath("$[0].marca.nombre").value("Cordoba"))
                .andExpect(jsonPath("$[0].visual").value("🎸"))
                .andExpect(jsonPath("$[0].imagenes[0].url").value("assets/img/guitarra-acustica.jpg"))
                .andExpect(jsonPath("$[0].presentacion").doesNotExist());
    }

    @Test
    void buscaPorMarcaSinDistinguirMayusculas() throws Exception {
        getJson("/api/productos?texto=YAMAHA").andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].marca.nombre", everyItem(is("Yamaha"))));
    }

    @Test
    void filtraPorCategoriaPadrePrecioYOrden() throws Exception {
        getJson("/api/productos?idCategoria=1&precioMax=1300&orden=precio-asc").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].precio", everyItem(lessThanOrEqualTo(1300.0))))
                .andExpect(jsonPath("$[0].nombre").value("Ukelele soprano Marea"));
    }

    @Test
    void filtraAgotados() throws Exception {
        getJson("/api/productos?disponibilidad=agotado").andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].stock").value(0));
    }

    @Test
    void fichaDeCursoIncluyeCapitulosYNoTieneStock() throws Exception {
        getJson("/api/productos/14").andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoProducto").value("AUDIOVISUAL"))
                .andExpect(jsonPath("$.capitulos", hasSize(5)))
                .andExpect(jsonPath("$.stock").doesNotExist());
    }

    @Test
    void productoInexistenteDevuelve404() throws Exception {
        expectError(getJson("/api/productos/9999"), 404, "NotFoundError");
    }

    @Test
    void ordenInvalidoDevuelve400() throws Exception {
        expectError(getJson("/api/productos?orden=hackeo"), 400, "ValidationError");
    }

    @Test
    void categoriasVienenComoArbol() throws Exception {
        getJson("/api/categorias").andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Cuerdas"))
                .andExpect(jsonPath("$[0].hijas", hasSize(3)));
    }
}
