package pe.edu.utp.omnimelody.cart;

import java.util.Map;
import pe.edu.utp.omnimelody.catalog.ProductView;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** Reglas del carrito (src/core/cart-rules.js): lógica pura sobre un producto y una cantidad. */
public final class CartRules {

    public static final int MAX_DIGITAL_QTY = 1;
    private static final String ACTIVE = "A";

    private CartRules() {
    }

    public static int requirePositive(Integer cantidad) {
        if (cantidad == null || cantidad < 1) {
            throw new ValidationException("La cantidad debe ser un número entero mayor que cero", Map.of("cantidad", "Cantidad inválida"));
        }
        return cantidad;
    }

    /** Falla si el producto no puede quedar en el carrito con esa cantidad. */
    public static void assertAllowed(ProductView product, int cantidad) {
        if (!ACTIVE.equals(product.estado())) {
            throw new ConflictException("Este producto ya no está disponible");
        }
        if (!product.isPhysical()) {
            if (cantidad > MAX_DIGITAL_QTY) {
                throw new ConflictException("Los productos digitales se compran una sola vez");
            }
            return;
        }
        if (product.stock() == 0) {
            throw new ConflictException("Este producto está agotado");
        }
        if (cantidad > product.stock()) {
            throw new ConflictException("Solo quedan " + product.stock() + " unidades");
        }
    }

    /** Problema visible en el carrito, o null si la línea se puede comprar tal cual. */
    public static String problem(ProductView product, int cantidad) {
        if (!ACTIVE.equals(product.estado())) {
            return "Ya no está disponible";
        }
        if (!product.isPhysical()) {
            return null;
        }
        if (product.stock() == 0) {
            return "Agotado";
        }
        return cantidad > product.stock() ? "Solo quedan " + product.stock() + " unidades" : null;
    }

    /** Ajusta una cantidad heredada (por ejemplo, del carrito de invitado) a lo que realmente se puede comprar. */
    public static int clamp(ProductView product, int cantidad) {
        if (!ACTIVE.equals(product.estado())) {
            return 0;
        }
        return product.isPhysical() ? Math.min(cantidad, product.stock()) : Math.min(cantidad, MAX_DIGITAL_QTY);
    }
}
