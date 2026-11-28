package pe.edu.utp.omnimelody.catalog;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/productos")
    public List<ProductView> listProducts(@ModelAttribute ProductSearchParams params) {
        return catalog.listProducts(params.toCriteria());
    }

    @GetMapping("/productos/{id}")
    public ProductView getProduct(@PathVariable int id) {
        return catalog.getProduct(id);
    }

    @GetMapping("/categorias")
    public List<Category> listCategories() {
        return catalog.listCategories();
    }

    @GetMapping("/marcas")
    public List<Brand> listBrands() {
        return catalog.listBrands();
    }
}
