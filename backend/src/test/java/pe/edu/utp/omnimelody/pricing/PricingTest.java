package pe.edu.utp.omnimelody.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.edu.utp.omnimelody.catalog.ProductType;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

class PricingTest {

    private static PricedLine line(String price, int qty, ProductType type) {
        return new PricedLine(new BigDecimal(price), qty, type);
    }

    @Test
    void elIgvSeExtraeDelPrecioQueYaLoIncluye() {
        OrderTotals totals = OrderTotals.compute(List.of(line("118.00", 1, ProductType.FISICO)), new BigDecimal("15"));

        assertThat(totals.totalProductos()).isEqualByComparingTo("118.00");
        assertThat(totals.subtotal()).isEqualByComparingTo("100.00");
        assertThat(totals.igv()).isEqualByComparingTo("18.00");
        assertThat(totals.costoEnvio()).isEqualByComparingTo("15.00");
        assertThat(totals.total()).isEqualByComparingTo("133.00");
    }

    @Test
    void subtotalMasIgvSiempreSumaElTotalDeProductos() {
        OrderTotals totals = OrderTotals.compute(List.of(line("489.00", 2, ProductType.FISICO), line("29.00", 1, ProductType.DIGITAL)), BigDecimal.ZERO);

        assertThat(totals.totalProductos()).isEqualByComparingTo("1007.00");
        assertThat(totals.subtotal().add(totals.igv())).isEqualByComparingTo(totals.totalProductos());
        assertThat(totals.subtotal()).isEqualByComparingTo("853.39");
    }

    @Test
    void carritoVacioDaCeros() {
        OrderTotals totals = OrderTotals.compute(List.of(), BigDecimal.ZERO);

        assertThat(totals.total()).isEqualByComparingTo("0.00");
    }

    @Test
    void envioGratisSiSoloHayProductosDigitales() {
        assertThat(ShippingPolicy.cost(List.of(line("29", 1, ProductType.DIGITAL)), null)).isEqualByComparingTo("0");
    }

    @Test
    void envioSegunDestino() {
        List<PricedLine> fisico = List.of(line("489", 1, ProductType.FISICO));

        assertThat(ShippingPolicy.cost(fisico, "Lima")).isEqualByComparingTo("15");
        assertThat(ShippingPolicy.cost(fisico, "Callao")).isEqualByComparingTo("15");
        assertThat(ShippingPolicy.cost(fisico, "Cusco")).isEqualByComparingTo("25");
    }

    @Test
    void departamentoInvalidoConProductosFisicosFalla() {
        List<PricedLine> fisico = List.of(line("489", 1, ProductType.FISICO));

        assertThatThrownBy(() -> ShippingPolicy.cost(fisico, "Narnia")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ShippingPolicy.cost(fisico, null)).isInstanceOf(ValidationException.class);
    }
}
