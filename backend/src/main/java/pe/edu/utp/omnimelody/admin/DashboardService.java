package pe.edu.utp.omnimelody.admin;

import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import pe.edu.utp.omnimelody.admin.AdminOrderService.AdminOrderSummary;
import pe.edu.utp.omnimelody.admin.DashboardRepository.Alert;
import pe.edu.utp.omnimelody.admin.DashboardRepository.Kpis;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** RF-28: panel de control con KPIs, alertas de stock y reporte de ventas por periodo. */
@Service
public class DashboardService {

    private static final int RECENT_ORDERS = 5;

    private final DashboardRepository dashboard;
    private final AdminOrderService orders;
    private final SalesExcelReport excel;
    private final Clock clock;

    public DashboardService(DashboardRepository dashboard, AdminOrderService orders, SalesExcelReport excel, Clock clock) {
        this.dashboard = dashboard;
        this.orders = orders;
        this.excel = excel;
        this.clock = clock;
    }

    public record Dashboard(DateRange rango, Kpis kpis, List<Alert> alertas, List<AdminOrderSummary> recientes) {
    }

    public record Report(String fileName, byte[] content) {
    }

    public Dashboard get(String desde, String hasta) {
        DateRange range = DateRange.parse(desde, hasta, clock);
        List<AdminOrderSummary> recent = orders.list(null, null).stream().limit(RECENT_ORDERS).toList();
        return new Dashboard(range, dashboard.kpis(range), dashboard.pendingAlerts(), recent);
    }

    public void attendAlert(int id) {
        if (!dashboard.attendAlert(id)) {
            throw new NotFoundException("No encontramos esa alerta");
        }
    }

    public Report salesReport(String desde, String hasta) {
        DateRange range = DateRange.parse(desde, hasta, clock);
        byte[] content = excel.build(range, dashboard.sales(range), dashboard.kpis(range));
        return new Report("ventas_" + range.desde() + "_" + range.hasta() + ".xlsx", content);
    }
}
