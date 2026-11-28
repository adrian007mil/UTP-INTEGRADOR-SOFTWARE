package pe.edu.utp.omnimelody.pricing;

import java.math.BigDecimal;
import pe.edu.utp.omnimelody.catalog.ProductType;

/** Lo mínimo que el cálculo de totales necesita de una línea del carrito. */
public record PricedLine(BigDecimal precioUnitario, int cantidad, ProductType tipoProducto) {

    public BigDecimal lineTotal() {
        return Money.round(precioUnitario.multiply(BigDecimal.valueOf(cantidad)));
    }

    public boolean isPhysical() {
        return tipoProducto == ProductType.FISICO;
    }
}
