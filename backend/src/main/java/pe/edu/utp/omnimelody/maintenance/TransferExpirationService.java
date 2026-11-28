package pe.edu.utp.omnimelody.maintenance;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.mailbox.MailboxService;
import pe.edu.utp.omnimelody.maintenance.ExpiredTransferRepository.ExpiredTransfer;

/**
 * Cancela los pedidos por transferencia que no se pagaron dentro del plazo y avisa al cliente.
 * No hay stock que devolver: el inventario recién se descuenta al confirmar el pago.
 */
@Service
public class TransferExpirationService {

    private static final Logger log = LoggerFactory.getLogger(TransferExpirationService.class);

    private final ExpiredTransferRepository transfers;
    private final MailboxService mailbox;
    private final MaintenanceProperties properties;
    private final Clock clock;

    public TransferExpirationService(ExpiredTransferRepository transfers, MailboxService mailbox,
                                     MaintenanceProperties properties, Clock clock) {
        this.transfers = transfers;
        this.mailbox = mailbox;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public int cancelExpired() {
        long hours = properties.plazoTransferencia().toHours();
        Instant cutoff = clock.instant().minus(properties.plazoTransferencia());
        List<ExpiredTransfer> expired = transfers.findOlderThan(cutoff);
        int cancelled = 0;
        for (ExpiredTransfer order : expired) {
            if (transfers.cancel(order.idPedido(), "Transferencia no recibida en " + hours + " h")) {
                notifyCustomer(order, hours);
                log.info("Pedido cancelado por falta de pago idPedido={} plazoHoras={}", order.idPedido(), hours);
                cancelled++;
            }
        }
        return cancelled;
    }

    private void notifyCustomer(ExpiredTransfer order, long hours) {
        mailbox.send(order.idUsuario(), "Pedido N.º " + order.idPedido() + " cancelado",
                "No recibimos tu transferencia en las " + hours + " horas siguientes a la compra, así que cancelamos el pedido."
                        + " Si ya pagaste, escríbenos con tu constancia y lo revisamos.", "#/cuenta/pedidos/" + order.idPedido());
    }
}
