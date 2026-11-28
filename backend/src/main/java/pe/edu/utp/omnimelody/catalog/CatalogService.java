package pe.edu.utp.omnimelody.catalog;

import java.util.List;
import org.springframework.stereotype.Service;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

@Service
public class CatalogService {

    private final ProductRepository products;
    private final TaxonomyRepository taxonomy;

    public CatalogService(ProductRepository products, TaxonomyRepository taxonomy) {
        this.products = products;
        this.taxonomy = taxonomy;
    }

    public List<ProductView> listProducts(ProductCriteria criteria) {
        return products.search(criteria);
    }

    public ProductView getProduct(int id) {
        return products.findActiveById(id)
                .orElseThrow(() -> new NotFoundException("El producto no está disponible"));
    }

    public List<Category> listCategories() {
        return CategoryTree.build(taxonomy.findActiveCategories());
    }

    public List<Brand> listBrands() {
        return taxonomy.findActiveBrands();
    }
}
