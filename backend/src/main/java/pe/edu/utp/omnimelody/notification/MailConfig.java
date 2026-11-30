package pe.edu.utp.omnimelody.notification;

import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.client.RestClient;

/**
 * Elige la implementación de correo según omnimelody.mail.enabled y omnimelody.mail.transport, y habilita el envío
 * en segundo plano.
 */
@Configuration
@EnableAsync
public class MailConfig {

    // Los mismos plazos que el SMTP: un proveedor lento no debe retener el hilo de envío indefinidamente.
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    @ConditionalOnProperty(prefix = "omnimelody.mail", name = "enabled", havingValue = "true")
    EmailSender realEmailSender(MailProperties properties, ObjectProvider<JavaMailSender> smtp) {
        return switch (properties.transport()) {
            case API -> new BrevoApiEmailSender(RestClient.builder().requestFactory(timeouts()), properties);
            case SMTP -> new SmtpEmailSender(smtp.getObject(), properties);
        };
    }

    @Bean
    @ConditionalOnProperty(prefix = "omnimelody.mail", name = "enabled", havingValue = "false", matchIfMissing = true)
    EmailSender logOnlyEmailSender() {
        return new LogOnlyEmailSender();
    }

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }
}
