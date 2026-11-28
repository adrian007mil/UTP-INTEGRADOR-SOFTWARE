package pe.edu.utp.omnimelody.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.catalog.Brand;
import pe.edu.utp.omnimelody.catalog.Category;
import pe.edu.utp.omnimelody.catalog.ProductRepository;
import pe.edu.utp.omnimelody.catalog.ProductType;
import pe.edu.utp.omnimelody.catalog.ProductView;
import pe.edu.utp.omnimelody.catalog.TaxonomyRepository;
import pe.edu.utp.omnimelody.inventory.InventoryService;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** RF-25: registrar, editar, deshabilitar y eliminar productos; el stock dispara las alertas de RF-27. */
@Service
public class AdminProductService {

    private static final Logger log = LoggerFactory.getLogger(AdminProductService.class);
    private static final Map<ProductType, String> DEFAULT_VISUALS = Map.of(ProductType.FISICO, "🎸", ProductType.DIGITAL, "📄",
            ProductType.AUDIOVISUAL, "▶");
    private static final String DEFAULT_TONE = "sand";

    private final AdminProductRepository writes;
    private final ProductRepository products;
    private final AdminCategoryRepository categories;
    private final TaxonomyRepository taxonomy;
    private final InventoryService inventory;
    private final Clock clock;

    public AdminProductService(AdminProductRepository writes, ProductRepository products, AdminCategoryRepository categories,
                               TaxonomyRepository taxonomy, InventoryService inventory, Clock clock) {
        this.writes = writes;
        this.products = products;
        this.categories = categories;
        this.taxonomy = taxonomy;
        this.inventory = inventory;
        this.clock = clock;
    }

    public List<ProductView> list() {
        return products.findAll();
    }

    @Transactional
    public ProductView create(ProductDraft.Request request) {
        ProductDraft draft = validate(request);
        Map<String, Object> presentation = new LinkedHashMap<>();
        presentation.put("visual", DEFAULT_VISUALS.get(draft.tipoProducto()));
        presentation.put("tono", DEFAULT_TONE);
        presentation.put("etiqueta", draft.etiqueta());
        presentation.put("imagenes", images(draft.imagen()));
        Instant now = clock.instant();
        int id = writes.insert(draft, presentation, now);
        saveStock(id, draft, now);
        log.info("Producto creado idProducto={} tipo={}", id, draft.tipoProducto());
        return get(id);
    }

    @Transactional
    public ProductView update(int id, ProductDraft.Request request) {
        ProductView current = get(id);
        ProductDraft draft = validate(request);
        if (draft.tipoProducto() != current.tipoProducto()) {
            throw new ConflictException("No se puede cambiar el tipo de un producto existente");
        }
        Map<String, Object> presentation = new LinkedHashMap<>(current.presentacion());
        if (request.etiqueta() != null && !request.etiqueta().isBlank()) {
            presentation.put("etiqueta", draft.etiqueta());
        }
        if (!sameFirstImage(current, draft.imagen())) {
            presentation.put("imagenes", images(draft.imagen()));
        }
        writes.update(id, draft, presentation);
        saveStock(id, draft, clock.instant());
        log.info("Producto actualizado idProducto={}", id);
        return get(id);
    }

    @Transactional
    public ProductView setActive(int id, boolean active) {
        get(id);
        writes.setActive(id, active);
        return get(id);
    }

    /** Un producto con ventas no se borra (los comprobantes lo referencian): se deshabilita. */
    @Transactional
    public void delete(int id) {
        get(id);
        if (writes.hasSales(id)) {
            throw new ConflictException("Este producto tiene ventas; deshabilítalo en su lugar");
        }
        writes.delete(id);
        log.info("Producto eliminado idProducto={}", id);
    }

    private ProductDraft validate(ProductDraft.Request request) {
        Set<Integer> categoryIds = categories.findAll().stream().map(Category::id).collect(Collectors.toSet());
        Set<Integer> brandIds = taxonomy.findActiveBrands().stream().map(Brand::id).collect(Collectors.toSet());
        return ProductValidator.validate(request, categoryIds, brandIds);
    }

    private void saveStock(int id, ProductDraft draft, Instant now) {
        if (draft.tipoProducto() == ProductType.FISICO) {
            writes.saveStock(id, draft.stock(), draft.stockMinimo(), now);
            inventory.syncAlert(id, now);
        }
    }

    private ProductView get(int id) {
        return products.findByIds(List.of(id)).stream().findFirst().orElseThrow(() -> new NotFoundException("No encontramos ese producto"));
    }

    @SuppressWarnings("unchecked")
    private static boolean sameFirstImage(ProductView current, String image) {
        Object list = current.presentacion().get("imagenes");
        Object first = list instanceof List<?> l && !l.isEmpty() ? ((Map<String, Object>) l.get(0)).get("url") : null;
        return image == null ? first == null : image.equals(first);
    }

    private static List<Map<String, String>> images(String image) {
        return image == null ? List.of() : List.of(Map.of("url", image, "credito", "Imagen del catálogo", "enlace", image));
    }
}
