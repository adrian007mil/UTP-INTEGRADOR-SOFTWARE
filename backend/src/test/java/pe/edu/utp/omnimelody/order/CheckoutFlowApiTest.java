package pe.edu.utp.omnimelody.order;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.ApiIntegrationTest;

/** CU-11 y CU-15 de punta a punta: carrito, checkout, comprobante, envío, buzón y descarga protegida. */
class CheckoutFlowApiTest extends ApiIntegrationTest {

    private static final int FLAUTA = 8;
    private static final int GUIA_GUITARRA = 6;
    private static final String APPROVED_CARD = """
            "metodoPago":"TARJETA","detallesPago":{"numero":"4111 1111 1111 1111","titular":"Prueba Cliente","vencimiento":"12/30","cvv":"123"}""";
    private static final String DECLINED_CARD = """
            "metodoPago":"TARJETA","detallesPago":{"numero":"4000000000000002","titular":"Prueba Cliente","vencimiento":"12/30","cvv":"123"}""";

    private int addAddress(String token) throws Exception {
        String body = postJson("/api/direcciones", """
                {"alias":"Casa","direccion":"Av. Arequipa 1234","distrito":"Lince","provincia":"Lima","departamento":"Lima",
                 "referencia":"","telefono":"987654321"}""", token).andExpect(status().isCreated())
                .andExpect(jsonPath("$.predeterminada").value(true)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void fillCart(String token) throws Exception {
        postJson("/api/carrito/items", "{\"idProducto\":" + FLAUTA + ",\"cantidad\":1}", token).andExpect(status().isOk());
        postJson("/api/carrito/items", "{\"idProducto\":" + GUIA_GUITARRA + "}", token)
                .andExpect(status().isOk()).andExpect(jsonPath("$.cantidadTotal").value(2)).andExpect(jsonPath("$.tieneFisicos").value(true));
    }

    private int stockOf(int productId) throws Exception {
        return JsonPath.read(getJson("/api/productos/" + productId).andReturn().getResponse().getContentAsString(), "$.stock");
    }

    private String checkoutBody(int address, String payment, String total) {
        return "{\"idDireccion\":" + address + "," + payment + ",\"comprobante\":{\"tipo\":\"BOLETA\"},\"totalEsperado\":" + total + "}";
    }

    @Test
    void compraConTarjetaAprobadaCumpleElPedidoCompleto() throws Exception {
        String token = newCustomer();
        int address = addAddress(token);
        fillCart(token);
        int stockBefore = stockOf(FLAUTA);

        getJson("/api/carrito/totales?departamento=Lima", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.costoEnvio").value(15.0)).andExpect(jsonPath("$.total").value(123.0));

        String result = postJson("/api/pedidos", checkoutBody(address, APPROVED_CARD, "123.00"), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pedido.estado").value("PAGADO"))
                .andExpect(jsonPath("$.pedido.tipoCompra").value("MIXTO"))
                .andExpect(jsonPath("$.comprobante.serie").value("B001"))
                .andExpect(jsonPath("$.comprobante.numero").value(org.hamcrest.Matchers.matchesPattern("^\\d{8}$")))
                .andReturn().getResponse().getContentAsString();
        int orderId = JsonPath.read(result, "$.pedido.id");

        org.assertj.core.api.Assertions.assertThat(stockOf(FLAUTA)).isEqualTo(stockBefore - 1);
        getJson("/api/carrito", token).andExpect(jsonPath("$.lines", hasSize(0)));
        getJson("/api/pedidos/" + orderId, token).andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles", hasSize(2)))
                .andExpect(jsonPath("$.pago.estado").value("APROBADO"))
                .andExpect(jsonPath("$.envio.estado").value("PROCESANDO"))
                .andExpect(jsonPath("$.seguimientos", hasSize(1)))
                .andExpect(jsonPath("$.direccion.distrito").value("Lince"));
        getJson("/api/pedidos", token).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].cantidadItems").value(2));
        getJson("/api/buzon", token).andExpect(jsonPath("$[0].asunto", containsString("Pedido N.º " + orderId)));
    }

    @Test
    void elMaterialDigitalSoloLoDescargaSuDuenoYQuedaAuditado() throws Exception {
        String token = newCustomer();
        int address = addAddress(token);
        fillCart(token);
        postJson("/api/pedidos", checkoutBody(address, APPROVED_CARD, "123.00"), token).andExpect(status().isCreated());

        String downloads = getJson("/api/descargas", token).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].descargas").value(0))
                .andReturn().getResponse().getContentAsString();
        int lineId = JsonPath.read(downloads, "$[0].detalle.id");

        send(get("/api/descargas/" + lineId + "/archivo"), token).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString("guia-practica-guitarra.pdf")));
        getJson("/api/descargas", token).andExpect(jsonPath("$[0].descargas").value(1));
        expectError(send(get("/api/descargas/" + lineId + "/archivo"), newCustomer()), 403, "ForbiddenError");
        getJson("/api/productos/" + GUIA_GUITARRA + "/acceso", token).andExpect(jsonPath("$.estado").value("PAGADO"));
        expectError(postJson("/api/carrito/items", "{\"idProducto\":" + GUIA_GUITARRA + "}", token), 409, "ConflictError");
    }

    @Test
    void losPdfVendidosNoSonPublicos() throws Exception {
        mvc.perform(get("/assets/files/guia-practica-guitarra.pdf")).andExpect(status().isNotFound());
    }

    @Test
    void pagoRechazadoNoCreaPedidoNiTocaElStock() throws Exception {
        String token = newCustomer();
        int address = addAddress(token);
        fillCart(token);
        int stockBefore = stockOf(FLAUTA);

        postJson("/api/pedidos", checkoutBody(address, DECLINED_CARD, "123.00"), token)
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PaymentDeclinedError"))
                .andExpect(jsonPath("$.campos.motivo").value("Fondos insuficientes"));

        org.assertj.core.api.Assertions.assertThat(stockOf(FLAUTA)).isEqualTo(stockBefore);
        getJson("/api/carrito", token).andExpect(jsonPath("$.lines", hasSize(2)));
        getJson("/api/pedidos", token).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void transferenciaQuedaPendienteSinComprobanteNiDescuento() throws Exception {
        String token = newCustomer();
        int address = addAddress(token);
        fillCart(token);
        int stockBefore = stockOf(FLAUTA);

        postJson("/api/pedidos", checkoutBody(address, "\"metodoPago\":\"TRANSFERENCIA\"", "123"), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pedido.estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.comprobante").doesNotExist());

        org.assertj.core.api.Assertions.assertThat(stockOf(FLAUTA)).isEqualTo(stockBefore);
        getJson("/api/productos/" + GUIA_GUITARRA + "/acceso", token).andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"));
    }

    @Test
    void totalDistintoAlMostradoDetieneElCobro() throws Exception {
        String token = newCustomer();
        int address = addAddress(token);
        fillCart(token);

        expectError(postJson("/api/pedidos", checkoutBody(address, APPROVED_CARD, "99.90"), token), 409, "ConflictError");
    }

    @Test
    void sinDireccionConProductosFisicosPideElegirUna() throws Exception {
        String token = newCustomer();
        fillCart(token);

        postJson("/api/pedidos", "{" + APPROVED_CARD + ",\"comprobante\":{\"tipo\":\"BOLETA\"}}", token)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.idDireccion").exists());
    }

    @Test
    void carritoVacioNoSePuedePagar() throws Exception {
        expectError(postJson("/api/pedidos", "{\"metodoPago\":\"TRANSFERENCIA\",\"comprobante\":{\"tipo\":\"BOLETA\"}}", newCustomer()),
                409, "ConflictError");
    }

    @Test
    void noSePuedePedirMasStockDelQueHay() throws Exception {
        expectError(postJson("/api/carrito/items", "{\"idProducto\":" + FLAUTA + ",\"cantidad\":999}", newCustomer()), 409, "ConflictError");
    }

    @Test
    void nadieVeElPedidoDeOtroCliente() throws Exception {
        String owner = newCustomer();
        int address = addAddress(owner);
        fillCart(owner);
        int orderId = JsonPath.read(postJson("/api/pedidos", checkoutBody(address, APPROVED_CARD, "123"), owner)
                .andReturn().getResponse().getContentAsString(), "$.pedido.id");

        expectError(getJson("/api/pedidos/" + orderId, newCustomer()), 403, "ForbiddenError");
    }
}
