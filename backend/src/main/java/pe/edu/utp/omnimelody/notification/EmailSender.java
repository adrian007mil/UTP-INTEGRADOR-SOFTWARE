package pe.edu.utp.omnimelody.notification;

/** Puerto de salida del correo: el negocio no sabe si detrás hay SMTP, otro proveedor o solo un log. */
public interface EmailSender {

    void send(EmailMessage message);
}
