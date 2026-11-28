package pe.edu.utp.omnimelody.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.io.ByteArrayInputStream;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

/** RF-23 y RF-25 a RF-28 desde el panel del administrador. */
class AdminApiTest extends ApiIntegrationTest {

    private static final int FLAUTA = 8;
    private static final String NEW_PRODUCT = """
            {"nombre":"Maracas de madera","descripcion":"Par de maracas","precio":"35.50","tipoProducto":"FISICO",
             "idCategoria":"6","idMarca":"6","stock":"2","stockMinimo":"3","imagen":"","etiqueta":""}""";

    @Test
    void unClienteNoEntraAlPanelYSinSesionPideIniciarla() throws Exception {
        expectError(getJson("/api/admin/dashboard", newCustomer()), 403, "ForbiddenError");
        expectError(getJson("/api/admin/dashboard"), 401, "AuthError");
    }

    @Test
    void crearProductoConStockBajoAbreUnaAlertaYDeshabilitarloLoSacaDelCatalogo() throws Exception {
        String admin = adminToken();
        String created = postJson("/api/admin/productos", NEW_PRODUCT, admin).andExpect(status().isCreated())
                .andExpect(jsonPath("$.stock").value(2)).andExpect(jsonPath("$.etiqueta").value("FISICO"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        getJson("/api/admin/dashboard", admin).andExpect(status().isOk()).andExpect(jsonPath("$.alertas[*].idProducto", hasItem(id)));
        send(put("/api/admin/productos/" + id + "/estado").content("{\"activo\":false}"), admin).andExpect(jsonPath("$.estado").value("I"));
        getJson("/api/productos").andExpect(jsonPath("$[*].id", not(hasItem(id))));
        send(delete("/api/admin/productos/" + id), admin).andExpect(status().isNoContent());
    }

    @Test
    void editarProductoValidaCamposYNoPermiteCambiarSuTipo() throws Exception {
        String admin = adminToken();
        int id = JsonPath.read(postJson("/api/admin/productos", NEW_PRODUCT, admin).andReturn().getResponse().getContentAsString(), "$.id");

        send(put("/api/admin/productos/" + id).content(NEW_PRODUCT.replace("\"2\"", "\"10\"").replace("35.50", "39.90")), admin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.precio").value(39.9)).andExpect(jsonPath("$.stock").value(10));
        expectError(send(put("/api/admin/productos/" + id).content(NEW_PRODUCT.replace("FISICO", "DIGITAL")
                .replace("\"imagen\":\"\"", "\"urlArchivo\":\"assets/files/x.pdf\"")), admin), 409, "ConflictError");
        send(put("/api/admin/productos/" + id).content("{\"nombre\":\"x\",\"precio\":\"-1\",\"tipoProducto\":\"FISICO\"}"), admin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").exists()).andExpect(jsonPath("$.campos.precio").exists())
                .andExpect(jsonPath("$.campos.idCategoria").exists()).andExpect(jsonPath("$.campos.stock").exists());
    }

    @Test
    void unProductoConVentasNoSeBorra() throws Exception {
        buy(newCustomer(), FLAUTA, APPROVED_CARD);

        expectError(send(delete("/api/admin/productos/" + FLAUTA), adminToken()), 409, "ConflictError");
    }

    @Test
    void confirmarTransferenciaYAvanzarElEnvioHastaEntregado() throws Exception {
        String admin = adminToken();
        String order = buy(newCustomer(), FLAUTA, "\"metodoPago\":\"TRANSFERENCIA\"");
        int orderId = JsonPath.read(order, "$.pedido.id");

        getJson("/api/admin/pedidos?estado=PENDIENTE_PAGO", admin).andExpect(jsonPath("$[*].pedido.id", hasItem(orderId)));
        postJson("/api/admin/pedidos/" + orderId + "/confirmar-transferencia", "", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.serie").value("B001"));
        expectError(postJson("/api/admin/pedidos/" + orderId + "/confirmar-transferencia", "", admin), 409, "ConflictError");

        postJson("/api/admin/pedidos/" + orderId + "/avanzar-envio", "", admin).andExpect(jsonPath("$.estado").value("ENVIADO"))
                .andExpect(jsonPath("$.codigoSeguimiento").value(org.hamcrest.Matchers.matchesPattern("^OM\\d{10}$")));
        postJson("/api/admin/pedidos/" + orderId + "/avanzar-envio", "", admin).andExpect(jsonPath("$.estado").value("ENTREGADO"));
        expectError(postJson("/api/admin/pedidos/" + orderId + "/avanzar-envio", "", admin), 409, "ConflictError");
    }

    @Test
    void desactivarUnaCuentaCierraSusSesionesYNoPermiteDesactivarseASiMismo() throws Exception {
        String admin = adminToken();
        Customer customer = newCustomerAccount();
        int id = JsonPath.read(getJson("/api/auth/sesion", customer.token()).andReturn().getResponse().getContentAsString(), "$.id");

        send(put("/api/admin/usuarios/" + id + "/estado").content("{\"activo\":false}"), admin).andExpect(jsonPath("$.estado").value("I"));
        expectError(getJson("/api/auth/sesion", customer.token()), 401, "AuthError");
        expectError(send(put("/api/admin/usuarios/1/estado").content("{\"activo\":false}"), admin), 409, "ConflictError");
        getJson("/api/admin/usuarios?texto=" + customer.usuario(), admin).andExpect(jsonPath("$[0].usuario").value(customer.usuario()));
    }

    @Test
    void categoriasConNombreUnicoPorNivelYSinBorrarLasUsadas() throws Exception {
        String admin = adminToken();
        String body = postJson("/api/admin/categorias", "{\"nombre\":\"Arcos\",\"descripcion\":\"Violines\",\"idCategoriaPadre\":1}", admin)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");

        expectError(postJson("/api/admin/categorias", "{\"nombre\":\"ARCOS\",\"idCategoriaPadre\":1}", admin), 409, "ConflictError");
        expectError(postJson("/api/admin/categorias", "{\"nombre\":\"Nieta\",\"idCategoriaPadre\":" + id + "}", admin), 400, "ValidationError");
        expectError(send(delete("/api/admin/categorias/1"), admin), 409, "ConflictError");
        send(delete("/api/admin/categorias/" + id), admin).andExpect(status().isNoContent());
    }

    @Test
    void elReporteDeVentasSeDescargaEnExcel() throws Exception {
        buy(newCustomer(), FLAUTA, APPROVED_CARD);

        byte[] xlsx = send(get("/api/admin/reportes/ventas"), adminToken()).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
                .andReturn().getResponse().getContentAsByteArray();

        try (XSSFWorkbook book = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertThat(book.getSheet("Ventas").getRow(0).getCell(0).getStringCellValue()).isEqualTo("Fecha");
            assertThat(book.getSheet("Ventas").getLastRowNum()).isGreaterThanOrEqualTo(2);
            assertThat(book.getSheet("Resumen").getRow(1).getCell(0).getStringCellValue()).isEqualTo("Ventas del periodo");
        }
    }

    @Test
    void rangoDeFechasInvalidoDevuelve400() throws Exception {
        expectError(getJson("/api/admin/dashboard?desde=2026-12-31&hasta=2026-01-01", adminToken()), 400, "ValidationError");
    }
}
