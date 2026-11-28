package pe.edu.utp.omnimelody.order;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import pe.edu.utp.omnimelody.address.AddressRepository;
import pe.edu.utp.omnimelody.auth.UserRepository;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.order.OrderViews.Order;
import pe.edu.utp.omnimelody.order.OrderViews.OrderDetail;
import pe.edu.utp.omnimelody.order.OrderViews.OrderSummary;
import pe.edu.utp.omnimelody.order.OrderViews.Receipt;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptDocument;
import pe.edu.utp.omnimelody.order.OrderViews.Shipment;
import pe.edu.utp.omnimelody.shared.error.ForbiddenException;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** RF-05: historial y detalle de pedidos. Un cliente solo ve los suyos; el administrador, todos. */
@Service
public class OrderQueryService {

    private final OrderRepository orders;
    private final BillingRepository billing;
    private final ShipmentRepository shipments;
    private final AddressRepository addresses;
    private final UserRepository users;

    public OrderQueryService(OrderRepository orders, BillingRepository billing, ShipmentRepository shipments,
                             AddressRepository addresses, UserRepository users) {
        this.orders = orders;
        this.billing = billing;
        this.shipments = shipments;
        this.addresses = addresses;
        this.users = users;
    }

    public List<OrderSummary> listMine(int userId) {
        List<Order> mine = orders.findByUser(userId);
        Map<Integer, String> shipping = shipments.statusByOrder(mine.stream().map(Order::id).toList());
        return mine.stream().map(o -> new OrderSummary(o, orders.lines(o.id()).stream().mapToInt(OrderViews.OrderLine::cantidad).sum(),
                shipping.get(o.id()))).toList();
    }

    public OrderDetail detail(int orderId, UserView user) {
        Order order = orders.findById(orderId).orElseThrow(() -> new NotFoundException("No encontramos ese pedido"));
        if (order.idUsuario() != user.id() && !user.isAdmin()) {
            throw new ForbiddenException("Este pedido pertenece a otra cuenta");
        }
        Shipment shipment = shipments.findByOrder(orderId).orElse(null);
        return new OrderDetail(order, orders.lines(orderId), billing.findPayment(orderId).orElse(null),
                billing.findReceiptByOrder(orderId).orElse(null), shipment,
                shipment == null ? List.of() : shipments.events(shipment.id()),
                order.idDireccion() == null ? null : addresses.findAny(order.idDireccion()).orElse(null));
    }

    public ReceiptDocument receipt(int receiptId, UserView user) {
        Receipt receipt = billing.findReceipt(receiptId).orElseThrow(() -> new NotFoundException("No encontramos ese comprobante"));
        return toDocument(receipt, detail(receipt.idPedido(), user));
    }

    /** Uso interno (correo de confirmación): sin control de acceso porque no responde a una petición de usuario. */
    public ReceiptDocument receiptForSystem(int receiptId) {
        Receipt receipt = billing.findReceipt(receiptId).orElseThrow(() -> new NotFoundException("No encontramos ese comprobante"));
        Order order = orders.findById(receipt.idPedido()).orElseThrow();
        return toDocument(receipt, detail(order.id(), users.findById(order.idUsuario()).map(UserView::from).orElseThrow()));
    }

    private ReceiptDocument toDocument(Receipt receipt, OrderDetail d) {
        UserView customer = users.findById(d.pedido().idUsuario()).map(UserView::from).orElseThrow();
        return new ReceiptDocument(d.pedido(), d.detalles(), d.pago(), receipt, d.envio(), d.seguimientos(), d.direccion(), customer);
    }
}
