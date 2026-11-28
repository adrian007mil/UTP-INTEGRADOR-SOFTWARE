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
import pe.edu.utp.omnimelody.admin.AdminCategoryService.CategoryNode;
import pe.edu.utp.omnimelody.admin.AdminCategoryService.CategoryRequest;
import pe.edu.utp.omnimelody.auth.CurrentAdmin;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.catalog.Category;

@RestController
@RequestMapping("/api/admin/categorias")
public class AdminCategoryController {

    private final AdminCategoryService categories;

    public AdminCategoryController(AdminCategoryService categories) {
        this.categories = categories;
    }

    @GetMapping
    public List<CategoryNode> list(@CurrentAdmin UserView admin) {
        return categories.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Category create(@CurrentAdmin UserView admin, @RequestBody CategoryRequest request) {
        return categories.create(request);
    }

    @PutMapping("/{id}")
    public Category update(@CurrentAdmin UserView admin, @PathVariable int id, @RequestBody CategoryRequest request) {
        return categories.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentAdmin UserView admin, @PathVariable int id) {
        categories.delete(id);
    }
}
