package pe.edu.utp.omnimelody.order;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptData;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptType;
import pe.edu.utp.omnimelody.payment.PaymentMethod;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/**
 * Pedido enviado desde el checkout. totalEsperado es el total que el cliente vio en pantalla: si el
 * servidor calcula otro (cambió un precio o el envío), se detiene antes de cobrar.
 */
public record CheckoutRequest(Integer idDireccion, String metodoPago, Map<String, String> detallesPago,
                              ReceiptRequest comprobante, BigDecimal totalEsperado) {

    private static final Pattern RUC = Pattern.compile("^(10|20)\\d{9}$");
    private static final int BUSINESS_NAME_MIN = 3;
    private static final int BUSINESS_NAME_MAX = 150;

    public record ReceiptRequest(String tipo, String ruc, String razonSocial) {
    }

    public PaymentMethod method() {
        try {
            return PaymentMethod.valueOf(metodoPago == null ? "" : metodoPago.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Elige un método de pago", Map.of("metodoPago", "Método no disponible"));
        }
    }

    public ReceiptData receipt() {
        String tipo = comprobante == null || comprobante.tipo() == null ? "" : comprobante.tipo().trim().toUpperCase();
        if (tipo.equals(ReceiptType.BOLETA.name())) {
            return new ReceiptData(ReceiptType.BOLETA, null, null);
        }
        if (!tipo.equals(ReceiptType.FACTURA.name())) {
            throw new ValidationException("Revisa los datos del formulario", Map.of("tipo", "Elige boleta o factura"));
        }
        return invoice(clean(comprobante.ruc()), clean(comprobante.razonSocial()));
    }

    private static ReceiptData invoice(String ruc, String razonSocial) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (!RUC.matcher(ruc).matches()) {
            errors.put("ruc", "El RUC tiene 11 dígitos y empieza con 10 o 20");
        }
        if (razonSocial.length() < BUSINESS_NAME_MIN || razonSocial.length() > BUSINESS_NAME_MAX) {
            errors.put("razonSocial", "La razón social debe tener entre " + BUSINESS_NAME_MIN + " y " + BUSINESS_NAME_MAX + " caracteres");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Revisa los datos de facturación", errors);
        }
        return new ReceiptData(ReceiptType.FACTURA, ruc, razonSocial);
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
