package pe.edu.utp.omnimelody.shared.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Un reloj inyectable permite probar expiraciones sin esperar el paso real del tiempo. */
@Configuration
public class TimeConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
