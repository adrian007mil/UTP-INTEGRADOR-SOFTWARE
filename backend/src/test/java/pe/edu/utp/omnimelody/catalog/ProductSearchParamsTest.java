package pe.edu.utp.omnimelody.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

class ProductSearchParamsTest {

    private static ProductSearchParams params(String idCategoria, String precioMax, String disponibilidad, String orden) {
        return new ProductSearchParams(null, idCategoria, null, precioMax, disponibilidad, null, null, null, orden);
    }

    @Test
    void todosYVacioSignificanSinFiltro() {
        ProductCriteria criteria = params("todos", "", "todos", null).toCriteria();

        assertThat(criteria.idCategoria()).isNull();
        assertThat(criteria.precioMax()).isNull();
        assertThat(criteria.disponibilidad()).isNull();
        assertThat(criteria.orden()).isEqualTo(ProductSort.DESTACADOS);
    }

    @Test
    void convierteLosValoresValidos() {
        ProductCriteria criteria = params("2", "499.90", "en-stock", "precio-asc").toCriteria();

        assertThat(criteria.idCategoria()).isEqualTo(2);
        assertThat(criteria.precioMax()).isEqualByComparingTo(new BigDecimal("499.90"));
        assertThat(criteria.disponibilidad()).isEqualTo(Availability.EN_STOCK);
        assertThat(criteria.orden()).isEqualTo(ProductSort.PRECIO_ASC);
    }

    @Test
    void rechazaCategoriaNoNumericaOCero() {
        assertThatThrownBy(() -> params("abc", null, null, null).toCriteria()).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> params("0", null, null, null).toCriteria()).isInstanceOf(ValidationException.class);
    }

    @Test
    void rechazaPrecioNegativo() {
        assertThatThrownBy(() -> params(null, "-1", null, null).toCriteria())
                .isInstanceOf(ValidationException.class).hasMessageContaining("precio");
    }

    @Test
    void rechazaOrdenYDisponibilidadDesconocidos() {
        assertThatThrownBy(() -> params(null, null, null, "id; DROP TABLE producto").toCriteria()).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> params(null, null, "quizas", null).toCriteria()).isInstanceOf(ValidationException.class);
    }

    @Test
    void rechazaTextoDemasiadoLargo() {
        ProductSearchParams longText = new ProductSearchParams("x".repeat(101), null, null, null, null, null, null, null, null);

        assertThatThrownBy(longText::toCriteria).isInstanceOf(ValidationException.class);
    }
}
