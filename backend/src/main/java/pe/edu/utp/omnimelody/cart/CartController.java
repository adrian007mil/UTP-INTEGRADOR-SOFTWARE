package pe.edu.utp.omnimelody.cart;

import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentUser;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.pricing.OrderTotals;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

@RestController
@RequestMapping("/api/carrito")
public class CartController {

    private static final int MAX_MERGE_ITEMS = 50;

    private final CartService cart;

    public CartController(CartService cart) {
        this.cart = cart;
    }

    public record AddItemRequest(Integer idProducto, Integer cantidad) {
    }

    public record QuantityRequest(Integer cantidad) {
    }

    public record MergeRequest(List<CartView.Item> items) {
    }

    @GetMapping
    public CartView get(@CurrentUser UserView user) {
        return cart.get(user.id());
    }

    @PostMapping("/items")
    public CartView add(@CurrentUser UserView user, @RequestBody AddItemRequest request) {
        if (request.idProducto() == null) {
            throw new ValidationException("Indica el producto a agregar");
        }
        return cart.add(user.id(), request.idProducto(), request.cantidad() == null ? 1 : request.cantidad());
    }

    @PutMapping("/items/{idProducto}")
    public CartView setQuantity(@CurrentUser UserView user, @PathVariable int idProducto, @RequestBody QuantityRequest request) {
        return cart.setQuantity(user.id(), idProducto, request.cantidad());
    }

    @DeleteMapping("/items/{idProducto}")
    public CartView remove(@CurrentUser UserView user, @PathVariable int idProducto) {
        return cart.remove(user.id(), idProducto);
    }

    @DeleteMapping
    public CartView clear(@CurrentUser UserView user) {
        return cart.clear(user.id());
    }

    @PostMapping("/fusionar")
    public CartView merge(@CurrentUser UserView user, @RequestBody MergeRequest request) {
        List<CartView.Item> items = request.items() == null ? List.of() : request.items();
        if (items.size() > MAX_MERGE_ITEMS) {
            throw new ValidationException("El carrito de invitado tiene demasiados productos");
        }
        return cart.merge(user.id(), items);
    }

    @GetMapping("/totales")
    public OrderTotals totals(@CurrentUser UserView user, @RequestParam(required = false) String departamento) {
        return cart.previewTotals(user.id(), departamento);
    }
}
