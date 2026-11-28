package pe.edu.utp.omnimelody.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import pe.edu.utp.omnimelody.cart.CartView;
import pe.edu.utp.omnimelody.inventory.InventoryRepository;
import pe.edu.utp.omnimelody.inventory.StockLevel;
import pe.edu.utp.omnimelody.pricing.Money;
import pe.edu.utp.omnimelody.pricing.OrderTotals;
import pe.edu.utp.omnimelody.shared.error.ConflictException;

/** Verificaciones previas al cobro (flujos alternativos 4a y 4b de CU-11). */
@Component
public class CheckoutChecks {

    private final InventoryRepository inventory;

    public CheckoutChecks(InventoryRepository inventory) {
        this.inventory = inventory;
    }

    public void assertReady(CartView cart) {
        if (cart.lines().isEmpty()) {
            throw new ConflictException("Tu carrito está vacío");
        }
        cart.lines().stream().filter(l -> l.problema() != null).findFirst().ifPresent(l -> {
            throw new ConflictException("Revisa tu carrito: " + l.producto().nombre() + " — " + l.problema());
        });
    }

    /** Bloquea y relee el stock: lo que mostró el carrito pudo cambiar por la compra de otro cliente. */
    public void assertStock(CartView cart) {
        Map<Integer, StockLevel> levels = inventory.lock(cart.lines().stream()
                .filter(l -> l.producto().isPhysical()).map(l -> l.producto().id()).toList());
        cart.lines().stream().filter(l -> l.producto().isPhysical())
                .filter(l -> levels.getOrDefault(l.producto().id(), new StockLevel(0, 0)).stock() < l.cantidad())
                .findFirst().ifPresent(l -> {
                    throw new ConflictException("Stock insuficiente para el producto " + l.producto().nombre() + ". Por favor, actualiza tu carrito");
                });
    }

    public void assertTotalUnchanged(BigDecimal expected, OrderTotals totals) {
        if (expected != null && Money.round(expected).compareTo(totals.total()) != 0) {
            throw new ConflictException("El total de tu pedido cambió; revisa el resumen antes de pagar");
        }
    }

    public static final String PHYSICAL = "FISICO";
    public static final String DIGITAL = "DIGITAL";
    public static final String MIXED = "MIXTO";
    public static final List<String> PURCHASE_TYPES = List.of(PHYSICAL, DIGITAL, MIXED);

    public static String purchaseType(CartView cart) {
        boolean digital = cart.lines().stream().anyMatch(l -> !l.producto().isPhysical());
        return cart.tieneFisicos() ? (digital ? MIXED : PHYSICAL) : DIGITAL;
    }
}
