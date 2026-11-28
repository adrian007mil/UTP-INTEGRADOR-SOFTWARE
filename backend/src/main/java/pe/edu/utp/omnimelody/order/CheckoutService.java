package pe.edu.utp.omnimelody.order;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.address.Address;
import pe.edu.utp.omnimelody.address.AddressService;
import pe.edu.utp.omnimelody.cart.CartRepository;
import pe.edu.utp.omnimelody.cart.CartService;
import pe.edu.utp.omnimelody.cart.CartView;
import pe.edu.utp.omnimelody.inventory.InventoryRepository;
import pe.edu.utp.omnimelody.inventory.StockLevel;
import pe.edu.utp.omnimelody.mailbox.MailboxService;
import pe.edu.utp.omnimelody.order.OrderViews.CheckoutResult;
import pe.edu.utp.omnimelody.order.OrderViews.OrderLine;
import pe.edu.utp.omnimelody.order.OrderViews.Receipt;
import pe.edu.utp.omnimelody.payment.PaymentDeclinedException;
import pe.edu.utp.omnimelody.payment.PaymentGateway;
import pe.edu.utp.omnimelody.payment.PaymentMethod;
import pe.edu.utp.omnimelody.payment.PaymentResult;
import pe.edu.utp.omnimelody.pricing.Money;
import pe.edu.utp.omnimelody.pricing.OrderTotals;
import pe.edu.utp.omnimelody.pricing.ShippingPolicy;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/**
 * CU-11 Procesar orden de compra. Todo ocurre en una transacción: si el pago se rechaza o falta stock,
 * no queda pedido, pago ni descuento de inventario (ROLLBACK).
 */
@Service
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);

    private final CartService cartService;
    private final CartRepository carts;
    private final AddressService addresses;
    private final InventoryRepository inventory;
    private final PaymentGateway gateway;
    private final OrderRepository orders;
    private final BillingRepository billing;
    private final FulfillmentService fulfillment;
    private final MailboxService mailbox;
    private final CheckoutMetrics metrics;
    private final Clock clock;

    public CheckoutService(CartService cartService, CartRepository carts, AddressService addresses, InventoryRepository inventory,
                           PaymentGateway gateway, OrderRepository orders, BillingRepository billing, FulfillmentService fulfillment,
                           MailboxService mailbox, CheckoutMetrics metrics, Clock clock) {
        this.cartService = cartService;
        this.carts = carts;
        this.addresses = addresses;
        this.inventory = inventory;
        this.gateway = gateway;
        this.orders = orders;
        this.billing = billing;
        this.fulfillment = fulfillment;
        this.mailbox = mailbox;
        this.metrics = metrics;
        this.clock = clock;
    }

    @Transactional
    public CheckoutResult placeOrder(int userId, CheckoutRequest request) {
        return metrics.time(() -> process(userId, request));
    }

    private CheckoutResult process(int userId, CheckoutRequest request) {
        PaymentMethod method = request.method();
        OrderViews.ReceiptData receipt = request.receipt();
        Instant now = clock.instant();
        carts.lock(userId, now);
        CartView cart = cartService.get(userId);
        assertReady(cart);
        Address address = shippingAddress(cart, request.idDireccion(), userId);
        assertStock(cart);
        OrderTotals totals = OrderTotals.compute(cart.priced(), ShippingPolicy.cost(cart.priced(), address == null ? null : address.departamento()));
        assertTotalUnchanged(request.totalEsperado(), totals);

        PaymentResult payment = gateway.authorize(method, request.detallesPago(), totals.total());
        metrics.paymentResult(method, payment.estado());
        if (payment.isDeclined()) {
            log.info("Pago rechazado metodo={} motivo={}", method, payment.respuesta());
            throw new PaymentDeclinedException(payment.respuesta());
        }
        String tipoCompra = purchaseType(cart);
        int orderId = orders.insert(new OrderRepository.NewOrder(userId, address == null ? null : address.id(), tipoCompra,
                cart.tieneFisicos() ? "DOMICILIO" : "DIGITAL", method, receipt, totals, now));
        cart.lines().forEach(l -> orders.insertLine(orderId, toOrderLine(orderId, l)));
        billing.insertPayment(orderId, method, totals.total(), payment, now);
        carts.clear(userId);
        metrics.orderCreated(tipoCompra);
        Receipt issued = payment.isApproved() ? fulfillment.fulfill(orderId) : notifyTransfer(orderId, userId, totals.total());
        log.info("Pedido registrado idPedido={} tipo={} metodo={} estadoPago={}", orderId, tipoCompra, method, payment.estado());
        return new CheckoutResult(orders.findById(orderId).orElseThrow(), issued);
    }

    private static void assertReady(CartView cart) {
        if (cart.lines().isEmpty()) {
            throw new ConflictException("Tu carrito está vacío");
        }
        cart.lines().stream().filter(l -> l.problema() != null).findFirst().ifPresent(l -> {
            throw new ConflictException("Revisa tu carrito: " + l.producto().nombre() + " — " + l.problema());
        });
    }

    private Address shippingAddress(CartView cart, Integer idDireccion, int userId) {
        if (!cart.tieneFisicos()) {
            return null;
        }
        if (idDireccion == null) {
            throw new ValidationException("Elige una dirección de envío", Map.of("idDireccion", "Elige una dirección de envío"));
        }
        return addresses.get(idDireccion, userId);
    }

    /** Relee el stock con las filas bloqueadas: lo que mostró el carrito pudo cambiar por otra compra. */
    private void assertStock(CartView cart) {
        Map<Integer, StockLevel> levels = inventory.lock(cart.lines().stream()
                .filter(l -> l.producto().isPhysical()).map(l -> l.producto().id()).toList());
        cart.lines().stream().filter(l -> l.producto().isPhysical())
                .filter(l -> levels.getOrDefault(l.producto().id(), new StockLevel(0, 0)).stock() < l.cantidad())
                .findFirst().ifPresent(l -> {
                    throw new ConflictException("Stock insuficiente para el producto " + l.producto().nombre() + ". Por favor, actualiza tu carrito");
                });
    }

    private static void assertTotalUnchanged(BigDecimal expected, OrderTotals totals) {
        if (expected != null && Money.round(expected).compareTo(totals.total()) != 0) {
            throw new ConflictException("El total de tu pedido cambió; revisa el resumen antes de pagar");
        }
    }

    private static String purchaseType(CartView cart) {
        boolean digital = cart.lines().stream().anyMatch(l -> !l.producto().isPhysical());
        return cart.tieneFisicos() ? (digital ? "MIXTO" : "FISICO") : "DIGITAL";
    }

    private static OrderLine toOrderLine(int orderId, CartView.Line l) {
        return new OrderLine(0, orderId, l.producto().id(), l.producto().nombre(), l.producto().tipoProducto(), l.cantidad(),
                l.precioUnitario(), l.subtotalLinea());
    }

    private Receipt notifyTransfer(int orderId, int userId, BigDecimal total) {
        mailbox.send(userId, "Pedido N.º " + orderId + ": realiza tu transferencia", "Transfiere " + Money.format(total)
                + " a BCP (simulado), cuenta 193-0000000-0-00 (CCI 00219300000000000000) a nombre de OmniMelody S.A.C."
                + " Confirmaremos tu pedido al verificar el abono.", "#/cuenta/pedidos/" + orderId);
        return null;
    }
}
