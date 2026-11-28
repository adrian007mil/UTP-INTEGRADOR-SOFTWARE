package pe.edu.utp.omnimelody.maintenance;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentAdmin;
import pe.edu.utp.omnimelody.auth.UserView;

/** Bitácora de mantenimiento para el administrador: qué corrió, cuándo y con qué resultado. */
@RestController
@RequestMapping("/api/admin/mantenimiento")
public class MaintenanceController {

    private final MaintenanceHistoryService history;

    public MaintenanceController(MaintenanceHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public List<MaintenanceRun> recent(@CurrentAdmin UserView admin) {
        return history.recent();
    }
}
