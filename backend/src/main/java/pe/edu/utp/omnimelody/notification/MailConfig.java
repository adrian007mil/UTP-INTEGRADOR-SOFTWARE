package pe.edu.utp.omnimelody.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableAsync;

/** Elige la implementación de correo según omnimelody.mail.enabled y habilita el envío en segundo plano. */
@Configuration
@EnableAsync
public class MailConfig {

    @Bean
    @ConditionalOnProperty(prefix = "omnimelody.mail", name = "enabled", havingValue = "true")
    EmailSender smtpEmailSender(JavaMailSender mailSender, MailProperties properties) {
        return new SmtpEmailSender(mailSender, properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "omnimelody.mail", name = "enabled", havingValue = "false", matchIfMissing = true)
    EmailSender logOnlyEmailSender() {
        return new LogOnlyEmailSender();
    }
}
