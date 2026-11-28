package pe.edu.utp.omnimelody.cart;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.catalog.ProductRepository;
import pe.edu.utp.omnimelody.catalog.ProductView;
import pe.edu.utp.omnimelody.download.PurchaseRepository;
import pe.edu.utp.omnimelody.pricing.OrderTotals;
import pe.edu.utp.omnimelody.pricing.PricedLine;
import pe.edu.utp.omnimelody.pricing.ShippingPolicy;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** RF-12 a RF-15: carrito del cliente autenticado. El del invitado vive en el navegador y se fusiona al iniciar sesión. */
@Service
public class CartService {

    private static final Map<String, String> OWNERSHIP_MESSAGES = Map.of(
            "PAGADO", "Ya tienes este producto: está en Mis descargas",
            "PENDIENTE_PAGO", "Ya tienes un pedido pendiente de pago con este producto");

    private final CartRepository carts;
    private final ProductRepository products;
    private final PurchaseRepository purchases;
    private final Clock clock;

    public CartService(CartRepository carts, ProductRepository products, PurchaseRepository purchases, Clock clock) {
        this.carts = carts;
        this.products = products;
        this.purchases = purchases;
        this.clock = clock;
    }

    public CartView get(int userId) {
        List<CartView.Item> items = carts.items(userId);
        Map<Integer, ProductView> byId = products.findByIds(items.stream().map(CartView.Item::idProducto).toList()).stream()
                .collect(Collectors.toMap(ProductView::id, Function.identity()));
        return CartView.of(items.stream().filter(i -> byId.containsKey(i.idProducto()))
                .map(i -> line(byId.get(i.idProducto()), i.cantidad())).toList());
    }

    @Transactional
    public CartView add(int userId, int productId, Integer cantidad) {
        int current = carts.items(userId).stream().filter(i -> i.idProducto() == productId).mapToInt(CartView.Item::cantidad).sum();
        return setQuantity(userId, productId, current + CartRules.requirePositive(cantidad));
    }

    @Transactional
    public CartView setQuantity(int userId, int productId, Integer cantidad) {
        int quantity = CartRules.requirePositive(cantidad);
        ProductView product = products.findActiveById(productId).orElseThrow(() -> new NotFoundException("El producto no está disponible"));
        assertNotOwned(userId, product);
        CartRules.assertAllowed(product, quantity);
        carts.put(userId, productId, quantity, clock.instant());
        return get(userId);
    }

    @Transactional
    public CartView remove(int userId, int productId) {
        carts.remove(userId, productId);
        return get(userId);
    }

    @Transactional
    public CartView clear(int userId) {
        carts.clear(userId);
        return get(userId);
    }

    /** Suma el carrito de invitado al del cliente, recortando lo que ya no se puede comprar. */
    @Transactional
    public CartView merge(int userId, List<CartView.Item> guestItems) {
        Map<Integer, Integer> merged = new LinkedHashMap<>();
        carts.items(userId).forEach(i -> merged.merge(i.idProducto(), i.cantidad(), Integer::sum));
        guestItems.stream().filter(i -> i.cantidad() > 0).forEach(i -> merged.merge(i.idProducto(), i.cantidad(), Integer::sum));
        carts.clear(userId);
        for (ProductView product : products.findByIds(merged.keySet())) {
            int quantity = CartRules.clamp(product, merged.get(product.id()));
            if (quantity > 0 && (product.isPhysical() || purchases.status(userId, product.id()).isEmpty())) {
                carts.put(userId, product.id(), quantity, clock.instant());
            }
        }
        return get(userId);
    }

    /** Totales de vista previa; sin departamento y con productos físicos el envío queda sin calcular. */
    public OrderTotals previewTotals(int userId, String departamento) {
        CartView cart = get(userId);
        if (cart.tieneFisicos() && (departamento == null || departamento.isBlank())) {
            OrderTotals partial = OrderTotals.compute(cart.priced(), BigDecimal.ZERO);
            return new OrderTotals(partial.totalProductos(), partial.subtotal(), partial.igv(), null, partial.total());
        }
        return OrderTotals.compute(cart.priced(), ShippingPolicy.cost(cart.priced(), departamento));
    }

    private void assertNotOwned(int userId, ProductView product) {
        if (product.isPhysical()) {
            return;
        }
        purchases.status(userId, product.id()).ifPresent(status -> {
            throw new ConflictException(OWNERSHIP_MESSAGES.get(status));
        });
    }

    private static CartView.Line line(ProductView product, int cantidad) {
        return new CartView.Line(product, cantidad, product.precio(),
                new PricedLine(product.precio(), cantidad, product.tipoProducto()).lineTotal(),
                CartRules.problem(product, cantidad));
    }
}
