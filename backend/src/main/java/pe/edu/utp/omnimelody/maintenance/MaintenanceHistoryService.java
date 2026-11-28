package pe.edu.utp.omnimelody.maintenance;

import java.util.List;
import org.springframework.stereotype.Service;

/** Consulta de la bitácora de mantenimiento, limitada a las ejecuciones más recientes. */
@Service
public class MaintenanceHistoryService {

    private final MaintenanceLogRepository bitacora;
    private final MaintenanceProperties properties;

    public MaintenanceHistoryService(MaintenanceLogRepository bitacora, MaintenanceProperties properties) {
        this.bitacora = bitacora;
        this.properties = properties;
    }

    public List<MaintenanceRun> recent() {
        return bitacora.recent(properties.historialMaximo());
    }
}
