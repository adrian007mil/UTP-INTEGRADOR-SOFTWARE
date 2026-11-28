package pe.edu.utp.omnimelody.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Montos en soles con dos decimales y redondeo comercial (mitad hacia arriba). */
public final class Money {

    public static final BigDecimal IGV_RATE = new BigDecimal("0.18");
    private static final int SCALE = 2;

    private Money() {
    }

    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(SCALE, RoundingMode.HALF_UP);
    }

    /** Mismo formato que formatMoney() del frontend: S/ 1,234.50. */
    public static String format(BigDecimal amount) {
        return String.format(Locale.US, "S/ %,.2f", round(amount));
    }

    public static BigDecimal zero() {
        return round(BigDecimal.ZERO);
    }
}
