package pe.edu.utp.omnimelody.notification;

import java.math.BigDecimal;
import org.springframework.web.util.HtmlUtils;
import pe.edu.utp.omnimelody.pricing.Money;

/** Cuerpos HTML de los correos. Todo dato variable se escapa: un nombre con etiquetas no debe inyectar HTML. */
public final class EmailTemplates {

    private static final String LAYOUT = """
            <div style="font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#2b2118">
              <h2 style="color:#b4532a">OmniMelody</h2>%s
              <p style="color:#7a6a5c;font-size:12px">Este correo fue enviado automáticamente; no respondas a este mensaje.</p>
            </div>""";
    private static final String BUTTON = "<p><a href=\"%s\" style=\"background:#b4532a;color:#fff;padding:10px 18px;"
            + "border-radius:6px;text-decoration:none\">%s</a></p>";

    private EmailTemplates() {
    }

    public static String passwordReset(String name, String link, long minutes) {
        return LAYOUT.formatted("<p>Hola " + esc(name) + ":</p>"
                + "<p>Recibimos una solicitud para restablecer tu contraseña. El enlace vence en " + minutes + " minutos.</p>"
                + BUTTON.formatted(esc(link), "Restablecer contraseña")
                + "<p>Si no fuiste tú, ignora este mensaje: tu contraseña no cambiará.</p>");
    }

    public static String orderConfirmation(String name, int orderId, BigDecimal total, String receiptNumber, boolean hasDigital, String link) {
        String downloads = hasDigital ? "<p>Tus partituras y cursos ya están disponibles en <b>Mis descargas</b>.</p>" : "";
        return LAYOUT.formatted("<p>Hola " + esc(name) + ":</p>"
                + "<p>¡Gracias por tu compra! Recibimos tu pago de <b>" + Money.format(total) + "</b> por el pedido N.º " + orderId + ".</p>"
                + "<p>Adjuntamos tu comprobante electrónico <b>" + esc(receiptNumber) + "</b>.</p>" + downloads
                + BUTTON.formatted(esc(link), "Ver mi pedido"));
    }

    private static String esc(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value);
    }
}
