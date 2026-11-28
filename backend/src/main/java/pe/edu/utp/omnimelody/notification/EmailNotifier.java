package pe.edu.utp.omnimelody.notification;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import pe.edu.utp.omnimelody.auth.PasswordResetRequestedEvent;
import pe.edu.utp.omnimelody.auth.PasswordResetService;
import pe.edu.utp.omnimelody.auth.UserAccount;
import pe.edu.utp.omnimelody.auth.UserRepository;
import pe.edu.utp.omnimelody.order.OrderPaidEvent;
import pe.edu.utp.omnimelody.order.OrderQueryService;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptDocument;

/**
 * Envía los correos del sistema en segundo plano y solo después de confirmarse la transacción:
 * un SMTP lento o caído nunca bloquea ni revierte una venta. Un fallo queda en el log y en una métrica.
 */
@Component
public class EmailNotifier {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);
    private static final String PDF = "application/pdf";

    private final EmailSender sender;
    private final UserRepository users;
    private final OrderQueryService orders;
    private final ReceiptPdfRenderer pdf;
    private final MailProperties properties;
    private final MeterRegistry metrics;

    public EmailNotifier(EmailSender sender, UserRepository users, OrderQueryService orders, ReceiptPdfRenderer pdf,
                         MailProperties properties, MeterRegistry metrics) {
        this.sender = sender;
        this.users = users;
        this.orders = orders;
        this.pdf = pdf;
        this.properties = properties;
        this.metrics = metrics;
    }

    @Async
    @TransactionalEventListener
    public void onPasswordReset(PasswordResetRequestedEvent event) {
        deliver("recuperacion", event.userId(), () -> {
            UserAccount user = users.findById(event.userId()).orElseThrow();
            String link = properties.baseUrl() + "/#/restablecer/" + event.token();
            return EmailMessage.withoutAttachments(user.email(), "Restablece tu contraseña de OmniMelody",
                    EmailTemplates.passwordReset(user.nombres(), link, PasswordResetService.TOKEN_TTL.toMinutes()));
        });
    }

    @Async
    @TransactionalEventListener
    public void onOrderPaid(OrderPaidEvent event) {
        deliver("confirmacion_compra", event.userId(), () -> {
            ReceiptDocument doc = orders.receiptForSystem(event.receiptId());
            String number = doc.comprobante().serie() + "-" + doc.comprobante().numero();
            boolean hasDigital = doc.detalles().stream().anyMatch(l -> !l.isPhysical());
            String html = EmailTemplates.orderConfirmation(doc.cliente().nombres(), doc.pedido().id(), doc.pedido().total(), number,
                    hasDigital, properties.baseUrl() + "/#/cuenta/pedidos/" + doc.pedido().id());
            return new EmailMessage(doc.cliente().email(), "Confirmación de compra — Pedido N.º " + doc.pedido().id(), html,
                    List.of(new EmailMessage.Attachment(number + ".pdf", PDF, pdf.render(doc))));
        });
    }

    private void deliver(String type, int userId, Supplier<EmailMessage> build) {
        try {
            sender.send(build.get());
            metrics.counter("omnimelody.correos", "tipo", type, "resultado", "enviado").increment();
            log.info("Correo enviado tipo={} idUsuario={}", type, userId);
        } catch (RuntimeException e) {
            metrics.counter("omnimelody.correos", "tipo", type, "resultado", "fallido").increment();
            log.error("No se pudo enviar el correo tipo={} idUsuario={}", type, userId, e);
        }
    }
}
