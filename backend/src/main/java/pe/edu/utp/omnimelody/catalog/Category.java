package pe.edu.utp.omnimelody.catalog;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record Category(int id, String nombre, String descripcion, Integer idCategoriaPadre, String estado, List<Category> hijas) {

    public Category withChildren(List<Category> children) {
        return new Category(id, nombre, descripcion, idCategoriaPadre, estado, List.copyOf(children));
    }

    public boolean isRoot() {
        return idCategoriaPadre == null;
    }
}
