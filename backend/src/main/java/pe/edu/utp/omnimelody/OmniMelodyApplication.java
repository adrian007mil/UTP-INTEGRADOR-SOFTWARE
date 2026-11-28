package pe.edu.utp.omnimelody;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OmniMelodyApplication {

    public static void main(String[] args) {
        SpringApplication.run(OmniMelodyApplication.class, args);
    }
}
