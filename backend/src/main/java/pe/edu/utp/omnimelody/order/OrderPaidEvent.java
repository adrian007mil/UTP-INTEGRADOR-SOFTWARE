package pe.edu.utp.omnimelody.order;

/**
 * Se publica cuando un pedido queda pagado. Lo escuchan tareas que no deben bloquear ni revertir la
 * venta, como el correo de confirmación (RF-21), y solo después de confirmarse la transacción.
 */
public record OrderPaidEvent(int orderId, int userId, int receiptId) {
}
