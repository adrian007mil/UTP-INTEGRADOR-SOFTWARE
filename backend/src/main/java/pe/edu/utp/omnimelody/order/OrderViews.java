package pe.edu.utp.omnimelody.order;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import pe.edu.utp.omnimelody.address.Address;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.catalog.ProductType;
import pe.edu.utp.omnimelody.payment.PaymentMethod;
import pe.edu.utp.omnimelody.payment.PaymentStatus;

/** Tipos de lectura del módulo de pedidos. Los nombres de campo son los que ya usan las vistas del frontend. */
public final class OrderViews {

    private OrderViews() {
    }

    public enum OrderStatus { PENDIENTE_PAGO, PAGADO, CANCELADO }

    public enum ReceiptType { BOLETA, FACTURA }

    public record ReceiptData(ReceiptType tipo, String ruc, String razonSocial) {
    }

    public record Order(int id, int idUsuario, Integer idDireccion, Instant fechaPedido, BigDecimal subtotal, BigDecimal igv,
                        BigDecimal costoEnvio, BigDecimal total, OrderStatus estado, String tipoCompra, String tipoEnvio,
                        PaymentMethod metodoPago, ReceiptData datosComprobante) {
    }

    public record OrderLine(int id, int idPedido, int idProducto, String nombre, ProductType tipoProducto, int cantidad,
                            BigDecimal precioUnitario, BigDecimal subtotal) {

        @JsonIgnore
        public boolean isPhysical() {
            return tipoProducto == ProductType.FISICO;
        }
    }

    public record Payment(int id, int idPedido, PaymentMethod metodoPago, BigDecimal monto, Instant fechaPago,
                          PaymentStatus estado, String idTransaccion, String respuesta) {
    }

    /** numero se publica con ceros a la izquierda (00000001), como en un comprobante impreso. */
    public record Receipt(int id, int idPedido, ReceiptType tipo, String serie, String numero, Instant fechaEmision,
                          BigDecimal monto, String documentoCliente, String razonSocial) {
    }

    public record Shipment(int id, int idPedido, String empresa, String codigoSeguimiento, String estado,
                           Instant fechaEnvio, Instant fechaEntrega) {
    }

    public record TrackingEvent(int id, int idEnvio, String estado, String descripcion, Instant fechaRegistro) {
    }

    public record OrderDetail(Order pedido, List<OrderLine> detalles, Payment pago, Receipt comprobante, Shipment envio,
                              List<TrackingEvent> seguimientos, Address direccion) {
    }

    public record ReceiptDocument(Order pedido, List<OrderLine> detalles, Payment pago, Receipt comprobante, Shipment envio,
                                  List<TrackingEvent> seguimientos, Address direccion, UserView cliente) {
    }

    public record OrderSummary(Order pedido, int cantidadItems, String estadoEnvio) {
    }

    public record CheckoutResult(Order pedido, Receipt comprobante) {
    }
}
