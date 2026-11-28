package pe.edu.utp.omnimelody.order;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentUser;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.order.OrderViews.CheckoutResult;
import pe.edu.utp.omnimelody.order.OrderViews.OrderDetail;
import pe.edu.utp.omnimelody.order.OrderViews.OrderSummary;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptDocument;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final CheckoutService checkout;
    private final OrderQueryService queries;

    public OrderController(CheckoutService checkout, OrderQueryService queries) {
        this.checkout = checkout;
        this.queries = queries;
    }

    @PostMapping("/pedidos")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResult placeOrder(@CurrentUser UserView user, @RequestBody CheckoutRequest request) {
        return checkout.placeOrder(user.id(), request);
    }

    @GetMapping("/pedidos")
    public List<OrderSummary> listMine(@CurrentUser UserView user) {
        return queries.listMine(user.id());
    }

    @GetMapping("/pedidos/{id}")
    public OrderDetail detail(@CurrentUser UserView user, @PathVariable int id) {
        return queries.detail(id, user);
    }

    @GetMapping("/comprobantes/{id}")
    public ReceiptDocument receipt(@CurrentUser UserView user, @PathVariable int id) {
        return queries.receipt(id, user);
    }
}
