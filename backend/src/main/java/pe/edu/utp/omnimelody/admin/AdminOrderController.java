package pe.edu.utp.omnimelody.admin;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.admin.AdminOrderService.AdminOrderSummary;
import pe.edu.utp.omnimelody.auth.CurrentAdmin;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.order.OrderViews.Receipt;
import pe.edu.utp.omnimelody.order.OrderViews.Shipment;

@RestController
@RequestMapping("/api/admin/pedidos")
public class AdminOrderController {

    private final AdminOrderService orders;

    public AdminOrderController(AdminOrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<AdminOrderSummary> list(@CurrentAdmin UserView admin, @RequestParam(required = false) String estado,
                                        @RequestParam(required = false) String texto) {
        return orders.list(estado, texto);
    }

    @PostMapping("/{id}/confirmar-transferencia")
    public Receipt confirmTransfer(@CurrentAdmin UserView admin, @PathVariable int id) {
        return orders.confirmTransfer(id);
    }

    @PostMapping("/{id}/avanzar-envio")
    public Shipment advanceShipment(@CurrentAdmin UserView admin, @PathVariable int id) {
        return orders.advanceShipment(id);
    }
}
