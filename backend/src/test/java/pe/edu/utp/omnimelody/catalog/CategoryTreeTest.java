package pe.edu.utp.omnimelody.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CategoryTreeTest {

    private static Category category(int id, Integer parent) {
        return new Category(id, "C" + id, "", parent, "A", null);
    }

    @Test
    void agrupaLasSubcategoriasBajoSuPadre() {
        List<Category> tree = CategoryTree.build(List.of(category(1, null), category(2, 1), category(3, 1), category(4, null)));

        assertThat(tree).extracting(Category::id).containsExactly(1, 4);
        assertThat(tree.get(0).hijas()).extracting(Category::id).containsExactly(2, 3);
        assertThat(tree.get(1).hijas()).isEmpty();
    }

    @Test
    void listaVaciaDevuelveArbolVacio() {
        assertThat(CategoryTree.build(List.of())).isEmpty();
    }
}
