package pe.edu.utp.omnimelody.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * RF-15. Los precios del catálogo ya incluyen IGV, así que la base imponible se extrae del total
 * de productos (total / 1.18) en lugar de sumarle el impuesto encima.
 */
public record OrderTotals(BigDecimal totalProductos, BigDecimal subtotal, BigDecimal igv, BigDecimal costoEnvio, BigDecimal total) {

    private static final BigDecimal IGV_DIVISOR = BigDecimal.ONE.add(Money.IGV_RATE);

    public static OrderTotals compute(List<PricedLine> lines, BigDecimal shipping) {
        BigDecimal products = lines.stream().map(PricedLine::lineTotal).reduce(Money.zero(), BigDecimal::add);
        BigDecimal base = products.divide(IGV_DIVISOR, 2, RoundingMode.HALF_UP);
        BigDecimal envio = Money.round(shipping);
        return new OrderTotals(products, base, products.subtract(base), envio, products.add(envio));
    }
}
