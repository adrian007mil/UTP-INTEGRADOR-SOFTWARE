package pe.edu.utp.omnimelody.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProductSearchQueryTest {

    private static ProductCriteria criteria(String texto, Integer categoria, Availability disponibilidad, ProductSort orden) {
        return new ProductCriteria(texto, categoria, null, null, disponibilidad, null, null, null, orden);
    }

    @Test
    void sinCriteriosSoloFiltraProductosActivos() {
        ProductSearchQuery query = ProductSearchQuery.from(ProductCriteria.none());

        assertThat(query.where()).isEqualTo("p.estado = 'A'");
        assertThat(query.params()).isEmpty();
        assertThat(query.orderBy()).isEqualTo("p.id_producto");
    }

    @Test
    void elTextoSeNormalizaSinTildesNiMayusculas() {
        ProductSearchQuery query = ProductSearchQuery.from(criteria("  Guitarra ACÚSTICA ", null, null, null));

        assertThat(query.params()).containsEntry("texto", "%guitarra acustica%");
    }

    @Test
    void losComodinesDeLikeEscritosPorElUsuarioSeBuscanLiterales() {
        ProductSearchQuery query = ProductSearchQuery.from(criteria("50%_off", null, null, null));

        assertThat(query.params()).containsEntry("texto", "%50\\%\\_off%");
    }

    @Test
    void textoEnBlancoNoAgregaCondicion() {
        ProductSearchQuery query = ProductSearchQuery.from(criteria("   ", null, null, null));

        assertThat(query.where()).doesNotContain("LIKE");
    }

    @Test
    void laCategoriaIncluyeSusSubcategorias() {
        ProductSearchQuery query = ProductSearchQuery.from(criteria(null, 1, null, null));

        assertThat(query.where()).contains("c.id_categoria_padre = :idCategoria");
        assertThat(query.params()).containsEntry("idCategoria", 1);
    }

    @Test
    void agotadoSoloAplicaAProductosFisicos() {
        ProductSearchQuery query = ProductSearchQuery.from(criteria(null, null, Availability.AGOTADO, null));

        assertThat(query.where()).contains("p.tipo_producto = 'FISICO' AND i.stock = 0");
    }

    @Test
    void elOrdenSaleDeUnaListaCerrada() {
        ProductSearchQuery query = ProductSearchQuery.from(criteria(null, null, null, ProductSort.PRECIO_DESC));

        assertThat(query.orderBy()).isEqualTo("p.precio DESC, p.id_producto");
    }

    @Test
    void elPrecioMaximoViajaComoParametro() {
        ProductCriteria withPrice = new ProductCriteria(null, null, null, new BigDecimal("300"), null, null, null, null, null);

        ProductSearchQuery query = ProductSearchQuery.from(withPrice);

        assertThat(query.where()).contains("p.precio <= :precioMax");
        assertThat(query.params()).containsEntry("precioMax", new BigDecimal("300"));
    }
}
