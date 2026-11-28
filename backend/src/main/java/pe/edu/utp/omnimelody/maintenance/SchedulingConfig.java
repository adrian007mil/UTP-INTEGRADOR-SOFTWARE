package pe.edu.utp.omnimelody.maintenance;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa el programador. En las pruebas se apaga y las tareas se invocan a mano para que sean deterministas. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "omnimelody.mantenimiento.programado", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
