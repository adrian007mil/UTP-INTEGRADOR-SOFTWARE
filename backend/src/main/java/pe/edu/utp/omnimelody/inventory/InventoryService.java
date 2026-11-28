package pe.edu.utp.omnimelody.inventory;

import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.edu.utp.omnimelody.shared.error.ConflictException;

/** RF-27: descuenta stock al confirmarse la venta y mantiene una sola alerta abierta por producto con stock bajo. */
@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository inventory;
    private final Clock clock;

    public InventoryService(InventoryRepository inventory, Clock clock) {
        this.inventory = inventory;
        this.clock = clock;
    }

    /** Debe llamarse dentro de la transacción del checkout para que un fallo revierta todo el pedido. */
    public void discount(int productId, String productName, int quantity) {
        Instant now = clock.instant();
        if (!inventory.discount(productId, quantity, now)) {
            throw new ConflictException("Ya no hay stock suficiente de " + productName);
        }
        syncAlert(productId, now);
    }

    public void syncAlert(int productId, Instant now) {
        StockLevel level = inventory.current(productId);
        if (!level.isLow()) {
            inventory.closeAlerts(productId);
            return;
        }
        if (!inventory.hasPendingAlert(productId)) {
            inventory.openAlert(productId, level, now);
            log.warn("Alerta de stock bajo idProducto={} stock={} minimo={}", productId, level.stock(), level.minimo());
        }
    }
}
