package pe.edu.utp.omnimelody.payment;

public record PaymentResult(PaymentStatus estado, String idTransaccion, String respuesta) {

    public boolean isDeclined() {
        return estado == PaymentStatus.RECHAZADO;
    }

    public boolean isApproved() {
        return estado == PaymentStatus.APROBADO;
    }

    /** Resultado de la regla de negocio, antes de asignarle un id de transacción. */
    record Decision(PaymentStatus estado, String respuesta) {
    }
}
