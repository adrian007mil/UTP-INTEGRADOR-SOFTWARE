package pe.edu.utp.omnimelody.order;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.auth.UserAccount;
import pe.edu.utp.omnimelody.auth.UserRepository;
import pe.edu.utp.omnimelody.inventory.InventoryService;
import pe.edu.utp.omnimelody.mailbox.MailboxService;
import pe.edu.utp.omnimelody.order.OrderViews.Order;
import pe.edu.utp.omnimelody.order.OrderViews.OrderLine;
import pe.edu.utp.omnimelody.order.OrderViews.OrderStatus;
import pe.edu.utp.omnimelody.order.OrderViews.Receipt;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptData;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptType;
import pe.edu.utp.omnimelody.pricing.Money;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/**
 * Cumple un pedido ya pagado: descuenta stock, emite el comprobante, abre el envío y avisa al cliente.
 * Exige una transacción en curso porque solo tiene sentido como parte del checkout o de la confirmación de pago.
 */
@Service
public class FulfillmentService {

    private static final Logger log = LoggerFactory.getLogger(FulfillmentService.class);
    private static final Map<ReceiptType, String> SERIES = Map.of(ReceiptType.BOLETA, "B001", ReceiptType.FACTURA, "F001");

    private final OrderRepository orders;
    private final BillingRepository billing;
    private final ShipmentRepository shipments;
    private final InventoryService inventory;
    private final UserRepository users;
    private final MailboxService mailbox;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public FulfillmentService(OrderRepository orders, BillingRepository billing, ShipmentRepository shipments, InventoryService inventory,
                              UserRepository users, MailboxService mailbox, ApplicationEventPublisher events, Clock clock) {
        this.orders = orders;
        this.billing = billing;
        this.shipments = shipments;
        this.inventory = inventory;
        this.users = users;
        this.mailbox = mailbox;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Receipt fulfill(int orderId) {
        Order order = orders.findById(orderId).orElseThrow(() -> new NotFoundException("No existe el pedido " + orderId));
        List<OrderLine> lines = orders.lines(orderId);
        Instant now = clock.instant();
        lines.stream().filter(OrderLine::isPhysical).forEach(l -> inventory.discount(l.idProducto(), l.nombre(), l.cantidad()));
        orders.updateStatus(orderId, OrderStatus.PAGADO);
        int receiptId = issueReceipt(order, now);
        if (lines.stream().anyMatch(OrderLine::isPhysical)) {
            int shipmentId = shipments.create(orderId, ShipmentStates.COURIER, ShipmentStates.PROCESANDO);
            shipments.addEvent(shipmentId, ShipmentStates.PROCESANDO, ShipmentStates.DESCRIPTIONS.get(ShipmentStates.PROCESANDO), now);
        }
        Receipt receipt = billing.findReceipt(receiptId).orElseThrow();
        notifyPaid(order, receipt, lines.stream().anyMatch(l -> !l.isPhysical()));
        events.publishEvent(new OrderPaidEvent(orderId, order.idUsuario(), receiptId));
        log.info("Pedido pagado idPedido={} comprobante={}-{}", orderId, receipt.serie(), receipt.numero());
        return receipt;
    }

    private int issueReceipt(Order order, Instant now) {
        ReceiptData data = order.datosComprobante();
        UserAccount customer = users.findById(order.idUsuario()).orElseThrow();
        boolean invoice = data.tipo() == ReceiptType.FACTURA;
        String document = invoice ? data.ruc() : customer.dni();
        String name = invoice ? data.razonSocial() : customer.nombres() + " " + customer.apellidos();
        return billing.insertReceipt(order.id(), data.tipo(), SERIES.get(data.tipo()), document, name, order.total(), now);
    }

    private void notifyPaid(Order order, Receipt receipt, boolean hasDigital) {
        String downloads = hasDigital ? " Tus descargas ya están habilitadas en \"Mis descargas\"." : "";
        mailbox.send(order.idUsuario(), "Confirmación de compra — Pedido N.º " + order.id(),
                "Recibimos tu pago de " + Money.format(order.total()) + ". Tu comprobante " + receipt.serie() + "-" + receipt.numero()
                        + " ya está disponible." + downloads, "#/comprobante/" + receipt.id());
    }
}
