package pe.edu.utp.omnimelody.admin;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.auth.UserRepository;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.mailbox.MailboxService;
import pe.edu.utp.omnimelody.order.BillingRepository;
import pe.edu.utp.omnimelody.order.FulfillmentService;
import pe.edu.utp.omnimelody.order.OrderRepository;
import pe.edu.utp.omnimelody.order.OrderViews.Order;
import pe.edu.utp.omnimelody.order.OrderViews.OrderLine;
import pe.edu.utp.omnimelody.order.OrderViews.OrderStatus;
import pe.edu.utp.omnimelody.order.OrderViews.Receipt;
import pe.edu.utp.omnimelody.order.OrderViews.Shipment;
import pe.edu.utp.omnimelody.order.ShipmentRepository;
import pe.edu.utp.omnimelody.order.ShipmentStates;
import pe.edu.utp.omnimelody.shared.TextNormalizer;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** Gestión de pedidos del administrador: confirmar transferencias y avanzar envíos (RF-23). */
@Service
public class AdminOrderService {

    private static final Logger log = LoggerFactory.getLogger(AdminOrderService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TRACKING_DIGITS = 10;

    private final OrderRepository orders;
    private final BillingRepository billing;
    private final ShipmentRepository shipments;
    private final FulfillmentService fulfillment;
    private final UserRepository users;
    private final MailboxService mailbox;
    private final Clock clock;

    public AdminOrderService(OrderRepository orders, BillingRepository billing, ShipmentRepository shipments, FulfillmentService fulfillment,
                             UserRepository users, MailboxService mailbox, Clock clock) {
        this.orders = orders;
        this.billing = billing;
        this.shipments = shipments;
        this.fulfillment = fulfillment;
        this.users = users;
        this.mailbox = mailbox;
        this.clock = clock;
    }

    public record AdminOrderSummary(Order pedido, int cantidadItems, String estadoEnvio, UserView cliente) {
    }

    /** estado filtra por estado del pedido o del envío; texto busca en N.º de pedido, nombre, correo y usuario. */
    public List<AdminOrderSummary> list(String estado, String texto) {
        List<Order> all = orders.findAll();
        Map<Integer, String> shipping = shipments.statusByOrder(all.stream().map(Order::id).toList());
        Map<Integer, UserView> customers = all.stream().map(Order::idUsuario).distinct()
                .map(id -> users.findById(id).map(UserView::from).orElseThrow())
                .collect(Collectors.toMap(UserView::id, Function.identity()));
        return all.stream()
                .map(o -> new AdminOrderSummary(o, orders.lines(o.id()).stream().mapToInt(OrderLine::cantidad).sum(),
                        shipping.get(o.id()), customers.get(o.idUsuario())))
                .filter(s -> estado == null || estado.isBlank() || s.pedido().estado().name().equals(estado) || estado.equals(s.estadoEnvio()))
                .filter(s -> TextNormalizer.matches(texto, String.valueOf(s.pedido().id()), s.cliente().nombres(),
                        s.cliente().apellidos(), s.cliente().email(), s.cliente().usuario()))
                .toList();
    }

    @Transactional
    public Receipt confirmTransfer(int orderId) {
        Order order = orders.findById(orderId).orElseThrow(() -> new NotFoundException("No encontramos ese pedido"));
        if (order.estado() != OrderStatus.PENDIENTE_PAGO) {
            throw new ConflictException("Este pedido no está pendiente de pago");
        }
        billing.approvePayment(orderId, "Transferencia verificada por administración");
        log.info("Transferencia confirmada idPedido={}", orderId);
        return fulfillment.fulfill(orderId);
    }

    @Transactional
    public Shipment advanceShipment(int orderId) {
        Order order = orders.findById(orderId).orElseThrow(() -> new NotFoundException("No encontramos ese pedido"));
        Shipment shipment = shipments.findByOrder(orderId)
                .orElseThrow(() -> new ConflictException("Este pedido no tiene un envío físico en curso"));
        String next = ShipmentStates.next(shipment.estado());
        Instant now = clock.instant();
        shipments.advance(shipment.id(), next, trackingCode(), now);
        shipments.addEvent(shipment.id(), next, ShipmentStates.DESCRIPTIONS.get(next), now);
        Shipment updated = shipments.findByOrder(orderId).orElseThrow();
        notifyCustomer(order, updated);
        log.info("Envío avanzado idPedido={} estado={}", orderId, next);
        return updated;
    }

    private void notifyCustomer(Order order, Shipment shipment) {
        boolean sent = ShipmentStates.ENVIADO.equals(shipment.estado());
        String subject = "Pedido N.º " + order.id() + (sent ? " en camino" : " entregado");
        String body = sent
                ? "Tu pedido salió con " + shipment.empresa() + ". Código de seguimiento: " + shipment.codigoSeguimiento() + "."
                : "¡Tu pedido fue entregado! Cuéntanos qué te pareció dejando una reseña del producto.";
        mailbox.send(order.idUsuario(), subject, body, "#/cuenta/pedidos/" + order.id());
    }

    private static String trackingCode() {
        StringBuilder code = new StringBuilder("OM");
        for (int i = 0; i < TRACKING_DIGITS; i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }
}
