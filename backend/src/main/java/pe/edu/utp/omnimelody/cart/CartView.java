package pe.edu.utp.omnimelody.cart;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.util.List;
import pe.edu.utp.omnimelody.catalog.ProductView;
import pe.edu.utp.omnimelody.pricing.PricedLine;

/** Carrito con el mismo formato que getCart() del frontend. */
public record CartView(List<Line> lines, boolean tieneFisicos, int cantidadTotal) {

    public static CartView of(List<Line> lines) {
        return new CartView(List.copyOf(lines), lines.stream().anyMatch(l -> l.producto().isPhysical()),
                lines.stream().mapToInt(Line::cantidad).sum());
    }

    @JsonIgnore
    public List<PricedLine> priced() {
        return lines.stream().map(l -> new PricedLine(l.precioUnitario(), l.cantidad(), l.producto().tipoProducto())).toList();
    }

    public record Line(ProductView producto, int cantidad, BigDecimal precioUnitario, BigDecimal subtotalLinea, String problema) {
    }

    public record Item(int idProducto, int cantidad) {
    }
}
