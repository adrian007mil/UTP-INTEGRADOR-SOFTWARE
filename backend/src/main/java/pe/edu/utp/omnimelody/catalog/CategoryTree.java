package pe.edu.utp.omnimelody.catalog;

import java.util.List;

/** Arma el árbol de dos niveles (categoría y subcategorías) que muestra el catálogo. Lógica pura. */
public final class CategoryTree {

    private CategoryTree() {
    }

    public static List<Category> build(List<Category> flat) {
        return flat.stream()
                .filter(Category::isRoot)
                .map(root -> root.withChildren(childrenOf(flat, root.id())))
                .toList();
    }

    private static List<Category> childrenOf(List<Category> flat, int parentId) {
        return flat.stream()
                .filter(c -> c.idCategoriaPadre() != null && c.idCategoriaPadre() == parentId)
                .toList();
    }
}
