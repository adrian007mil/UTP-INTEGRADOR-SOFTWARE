package pe.edu.utp.omnimelody.payment;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/**
 * Pasarela de pago de prueba (RF-19, limitación documentada): decide con tarjetas y códigos fijos,
 * igual que la del frontend, para que la demo sea repetible. Es lógica pura, sin red ni base de datos.
 */
public class SimulatedPaymentGateway implements PaymentGateway {

    public static final String WALLET_APPROVAL_CODE = "123456";
    private static final Map<String, PaymentResult.Decision> TEST_CARDS = Map.of(
            "4111111111111111", new PaymentResult.Decision(PaymentStatus.APROBADO, "Pago aprobado"),
            "4000000000000002", new PaymentResult.Decision(PaymentStatus.RECHAZADO, "Fondos insuficientes"),
            "4000000000000069", new PaymentResult.Decision(PaymentStatus.RECHAZADO, "Tarjeta vencida"));
    private static final PaymentResult.Decision UNKNOWN_CARD =
            new PaymentResult.Decision(PaymentStatus.RECHAZADO, "Tarjeta no reconocida por la pasarela de prueba");
    private static final Pattern DIGITS = Pattern.compile("^\\d{13,19}$");
    private static final Pattern EXPIRY = Pattern.compile("^(0[1-9]|1[0-2])/(\\d{2})$");
    private static final Pattern CVV = Pattern.compile("^\\d{3}$");
    private static final Pattern CELL = Pattern.compile("^9\\d{8}$");
    private static final Pattern CODE = Pattern.compile("^\\d{6}$");
    private static final int CENTURY = 2000;
    private static final int HOLDER_MIN = 3;
    private static final int HOLDER_MAX = 60;

    private final Clock clock;
    private final Supplier<String> transactionIds;

    public SimulatedPaymentGateway(Clock clock, Supplier<String> transactionIds) {
        this.clock = clock;
        this.transactionIds = transactionIds;
    }

    @Override
    public PaymentResult authorize(PaymentMethod method, Map<String, String> details, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("El monto a cobrar no es válido");
        }
        Map<String, String> data = details == null ? Map.of() : details;
        PaymentResult.Decision decision = switch (method) {
            case TARJETA -> decideCard(data);
            case BILLETERA -> decideWallet(data);
            case TRANSFERENCIA -> new PaymentResult.Decision(PaymentStatus.PENDIENTE, "Pendiente de verificación de la transferencia");
        };
        return new PaymentResult(decision.estado(), transactionIds.get(), decision.respuesta());
    }

    static boolean isLuhnValid(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int value = Character.digit(digits.charAt(digits.length() - 1 - i), 10) * (i % 2 == 1 ? 2 : 1);
            sum += value > 9 ? value - 9 : value;
        }
        return sum % 10 == 0;
    }

    private PaymentResult.Decision decideCard(Map<String, String> data) {
        String number = clean(data.get("numero")).replaceAll("\\s+", "");
        String holder = clean(data.get("titular"));
        Map<String, String> errors = new LinkedHashMap<>();
        if (!DIGITS.matcher(number).matches() || !isLuhnValid(number)) {
            errors.put("numero", "Número de tarjeta inválido");
        }
        if (holder.length() < HOLDER_MIN || holder.length() > HOLDER_MAX) {
            errors.put("titular", "Escribe el nombre como aparece en la tarjeta");
        }
        validateExpiry(clean(data.get("vencimiento")), errors);
        if (!CVV.matcher(clean(data.get("cvv"))).matches()) {
            errors.put("cvv", "El CVV tiene 3 dígitos");
        }
        failIfAny(errors);
        return TEST_CARDS.getOrDefault(number, UNKNOWN_CARD);
    }

    private void validateExpiry(String expiry, Map<String, String> errors) {
        var matcher = EXPIRY.matcher(expiry);
        if (!matcher.matches()) {
            errors.put("vencimiento", "Usa el formato MM/AA");
            return;
        }
        YearMonth expires = YearMonth.of(CENTURY + Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(1)));
        if (expires.isBefore(YearMonth.from(LocalDate.now(clock)))) {
            errors.put("vencimiento", "La tarjeta está vencida");
        }
    }

    private PaymentResult.Decision decideWallet(Map<String, String> data) {
        String provider = clean(data.get("proveedor")).toUpperCase();
        String code = clean(data.get("codigoAprobacion"));
        Map<String, String> errors = new LinkedHashMap<>();
        if (!provider.equals("YAPE") && !provider.equals("PLIN")) {
            errors.put("proveedor", "Elige Yape o Plin");
        }
        if (!CELL.matcher(clean(data.get("celular"))).matches()) {
            errors.put("celular", "El celular debe tener 9 dígitos y empezar con 9");
        }
        if (!CODE.matcher(code).matches()) {
            errors.put("codigoAprobacion", "El código tiene 6 dígitos");
        }
        failIfAny(errors);
        return WALLET_APPROVAL_CODE.equals(code)
                ? new PaymentResult.Decision(PaymentStatus.APROBADO, "Pago aprobado")
                : new PaymentResult.Decision(PaymentStatus.RECHAZADO, "Código de aprobación inválido");
    }

    private static void failIfAny(Map<String, String> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationException("Revisa los datos de pago", errors);
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
