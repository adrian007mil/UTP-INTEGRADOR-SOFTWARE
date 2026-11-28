package pe.edu.utp.omnimelody.admin;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.admin.DashboardService.Dashboard;
import pe.edu.utp.omnimelody.admin.DashboardService.Report;
import pe.edu.utp.omnimelody.auth.CurrentAdmin;
import pe.edu.utp.omnimelody.auth.UserView;

@RestController
@RequestMapping("/api/admin")
public class DashboardController {

    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public Dashboard get(@CurrentAdmin UserView admin, @RequestParam(required = false) String desde,
                         @RequestParam(required = false) String hasta) {
        return dashboard.get(desde, hasta);
    }

    @PostMapping("/alertas/{id}/atendida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void attendAlert(@CurrentAdmin UserView admin, @PathVariable int id) {
        dashboard.attendAlert(id);
    }

    @GetMapping("/reportes/ventas")
    public ResponseEntity<byte[]> salesReport(@CurrentAdmin UserView admin, @RequestParam(required = false) String desde,
                                              @RequestParam(required = false) String hasta) {
        Report report = dashboard.salesReport(desde, hasta);
        return ResponseEntity.ok().contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(report.fileName()).build().toString())
                .body(report.content());
    }
}
