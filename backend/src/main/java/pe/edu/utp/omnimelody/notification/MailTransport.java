package pe.edu.utp.omnimelody.notification;

/** Cómo sale el correo: SMTP en local; API HTTPS en hostings que bloquean los puertos SMTP, como Railway. */
public enum MailTransport {
    SMTP,
    API
}
