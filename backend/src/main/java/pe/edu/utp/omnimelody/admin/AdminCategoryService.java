package pe.edu.utp.omnimelody.admin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.catalog.Category;
import pe.edu.utp.omnimelody.shared.TextNormalizer;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** RF-26: categorías y subcategorías (dos niveles) del catálogo físico y digital. */
@Service
public class AdminCategoryService {

    private static final int NAME_MIN = 2;
    private static final int NAME_MAX = 60;
    private static final int DESCRIPTION_MAX = 200;

    private final AdminCategoryRepository categories;

    public AdminCategoryService(AdminCategoryRepository categories) {
        this.categories = categories;
    }

    public record CategoryRequest(String nombre, String descripcion, Integer idCategoriaPadre) {
    }

    private record CategoryData(String nombre, String descripcion) {
    }

    public record CategoryNode(Category categoria, int totalProductos, List<CategoryNode> hijas) {
    }

    public List<CategoryNode> list() {
        List<Category> all = categories.findAll();
        Map<Integer, Integer> counts = categories.productCounts();
        return all.stream().filter(Category::isRoot).map(root -> new CategoryNode(root, counts.getOrDefault(root.id(), 0),
                all.stream().filter(c -> Objects.equals(c.idCategoriaPadre(), root.id()))
                        .map(c -> new CategoryNode(c, counts.getOrDefault(c.id(), 0), List.of())).toList())).toList();
    }

    @Transactional
    public Category create(CategoryRequest request) {
        CategoryData data = validate(request);
        Integer parent = request.idCategoriaPadre();
        if (parent != null && !categories.findById(parent).orElseThrow(() -> new NotFoundException("No existe la categoría principal")).isRoot()) {
            throw new ValidationException("Solo se permiten dos niveles de categorías", Map.of("idCategoriaPadre", "Elige una categoría principal"));
        }
        assertUniqueName(data.nombre(), parent, null);
        return categories.findById(categories.insert(data.nombre(), data.descripcion(), parent)).orElseThrow();
    }

    @Transactional
    public Category update(int id, CategoryRequest request) {
        Category current = categories.findById(id).orElseThrow(() -> new NotFoundException("No encontramos esa categoría"));
        CategoryData data = validate(request);
        assertUniqueName(data.nombre(), current.idCategoriaPadre(), id);
        categories.update(id, data.nombre(), data.descripcion());
        return categories.findById(id).orElseThrow();
    }

    @Transactional
    public void delete(int id) {
        categories.findById(id).orElseThrow(() -> new NotFoundException("No encontramos esa categoría"));
        if (categories.inUse(id)) {
            throw new ConflictException("La categoría tiene productos o subcategorías");
        }
        categories.delete(id);
    }

    private void assertUniqueName(String name, Integer parentId, Integer exceptId) {
        boolean taken = categories.findAll().stream()
                .filter(c -> Objects.equals(c.idCategoriaPadre(), parentId) && !Objects.equals(c.id(), exceptId))
                .anyMatch(c -> TextNormalizer.normalize(c.nombre()).equals(TextNormalizer.normalize(name)));
        if (taken) {
            throw new ConflictException("Ya existe la categoría «" + name + "» en ese nivel");
        }
    }

    private static CategoryData validate(CategoryRequest request) {
        String name = request == null || request.nombre() == null ? "" : request.nombre().trim();
        String description = request == null || request.descripcion() == null ? "" : request.descripcion().trim();
        Map<String, String> errors = new LinkedHashMap<>();
        if (name.length() < NAME_MIN || name.length() > NAME_MAX) {
            errors.put("nombre", "El nombre debe tener entre " + NAME_MIN + " y " + NAME_MAX + " caracteres");
        }
        if (description.length() > DESCRIPTION_MAX) {
            errors.put("descripcion", "La descripción debe tener entre 0 y " + DESCRIPTION_MAX + " caracteres");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Revisa los datos de la categoría", errors);
        }
        return new CategoryData(name, description);
    }
}
