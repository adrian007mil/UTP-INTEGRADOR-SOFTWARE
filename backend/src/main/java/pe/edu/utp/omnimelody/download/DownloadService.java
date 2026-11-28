package pe.edu.utp.omnimelody.download;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.catalog.ProductRepository;
import pe.edu.utp.omnimelody.catalog.ProductView;
import pe.edu.utp.omnimelody.order.OrderRepository;
import pe.edu.utp.omnimelody.order.OrderViews.Order;
import pe.edu.utp.omnimelody.order.OrderViews.OrderLine;
import pe.edu.utp.omnimelody.shared.error.ForbiddenException;

/** CU-15 / RF-22: descarga del material digital comprado, con verificación de propiedad y auditoría. */
@Service
public class DownloadService {

    private static final Logger log = LoggerFactory.getLogger(DownloadService.class);
    private static final int MAX_AGENT_LENGTH = 255;

    private final DownloadRepository downloads;
    private final PurchaseRepository purchases;
    private final ProductRepository products;
    private final ProtectedFileStore files;
    private final OrderRepository orders;
    private final Clock clock;

    public DownloadService(DownloadRepository downloads, PurchaseRepository purchases, ProductRepository products,
                           ProtectedFileStore files, OrderRepository orders, Clock clock) {
        this.downloads = downloads;
        this.purchases = purchases;
        this.products = products;
        this.files = files;
        this.orders = orders;
        this.clock = clock;
    }

    public record OwnedItem(OrderLine detalle, Order pedido, ProductView producto, int descargas) {
    }

    public record DownloadFile(String fileName, Resource content) {
    }

    public List<OwnedItem> listMine(int userId) {
        List<OrderLine> owned = downloads.ownedLines(userId);
        Map<Integer, ProductView> byId = products.findByIds(owned.stream().map(OrderLine::idProducto).distinct().toList()).stream()
                .collect(Collectors.toMap(ProductView::id, Function.identity()));
        Map<Integer, Integer> counts = downloads.countsByLine(userId);
        Map<Integer, Order> ordersById = orders.findByUser(userId).stream().collect(Collectors.toMap(Order::id, Function.identity()));
        return owned.stream().map(l -> new OwnedItem(l, ordersById.get(l.idPedido()), byId.get(l.idProducto()),
                counts.getOrDefault(l.id(), 0))).toList();
    }

    @Transactional
    public DownloadFile download(int lineId, int userId, String ip, String userAgent) {
        OrderLine line = downloads.ownedLine(lineId, userId).orElseThrow(() -> {
            log.warn("Descarga denegada idDetalle={} idUsuario={}", lineId, userId);
            return new ForbiddenException("Este contenido se habilita cuando tu compra está pagada");
        });
        ProductView product = products.findByIds(List.of(line.idProducto())).get(0);
        Resource content = files.open(product.urlArchivo());
        downloads.audit(lineId, userId, ip, truncate(userAgent), clock.instant());
        log.info("Descarga registrada idDetalle={} idProducto={}", lineId, line.idProducto());
        return new DownloadFile(ProtectedFileStore.fileName(product.urlArchivo()), content);
    }

    /** PAGADO, PENDIENTE_PAGO o null: lo usa la ficha para mostrar "Descargar" o "Comprar". */
    public String accessStatus(int productId, int userId) {
        return purchases.status(userId, productId).orElse(null);
    }

    private static String truncate(String userAgent) {
        String value = userAgent == null ? "" : userAgent;
        return value.length() > MAX_AGENT_LENGTH ? value.substring(0, MAX_AGENT_LENGTH) : value;
    }
}
