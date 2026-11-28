package pe.edu.utp.omnimelody.admin;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.admin.AdminUserController.ActiveRequest;
import pe.edu.utp.omnimelody.auth.CurrentAdmin;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.catalog.ProductView;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

@RestController
@RequestMapping("/api/admin/productos")
public class AdminProductController {

    private final AdminProductService products;

    public AdminProductController(AdminProductService products) {
        this.products = products;
    }

    @GetMapping
    public List<ProductView> list(@CurrentAdmin UserView admin) {
        return products.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView create(@CurrentAdmin UserView admin, @RequestBody ProductDraft.Request request) {
        return products.create(request);
    }

    @PutMapping("/{id}")
    public ProductView update(@CurrentAdmin UserView admin, @PathVariable int id, @RequestBody ProductDraft.Request request) {
        return products.update(id, request);
    }

    @PutMapping("/{id}/estado")
    public ProductView setActive(@CurrentAdmin UserView admin, @PathVariable int id, @RequestBody ActiveRequest request) {
        if (request.activo() == null) {
            throw new ValidationException("Indica si el producto queda activo");
        }
        return products.setActive(id, request.activo());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentAdmin UserView admin, @PathVariable int id) {
        products.delete(id);
    }
}
