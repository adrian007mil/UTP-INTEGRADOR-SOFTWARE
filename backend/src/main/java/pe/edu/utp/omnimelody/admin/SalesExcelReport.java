package pe.edu.utp.omnimelody.admin;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import pe.edu.utp.omnimelody.admin.DashboardRepository.Kpis;
import pe.edu.utp.omnimelody.admin.DashboardRepository.SaleRow;

/** RF-28: reporte de ventas descargable en Excel (.xlsx) generado con Apache POI. */
@Component
public class SalesExcelReport {

    private static final String[] HEADERS = {"Fecha", "Pedido", "Cliente", "Comprobante", "Método de pago", "Subtotal", "IGV", "Envío", "Total"};
    private static final int FIRST_AMOUNT_COLUMN = 5;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String MONEY_FORMAT = "\"S/\" #,##0.00";
    // Anchos fijos en caracteres: autoSizeColumn necesita fuentes del sistema que la imagen Alpine no trae.
    private static final int[] COLUMN_WIDTHS = {17, 8, 28, 14, 15, 12, 11, 10, 12};
    private static final int CHAR_WIDTH = 256;
    private static final int SUMMARY_LABEL_WIDTH = 26;
    private static final int SUMMARY_VALUE_WIDTH = 26;

    public byte[] build(DateRange range, List<SaleRow> sales, Kpis kpis) {
        try (XSSFWorkbook book = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle bold = boldStyle(book);
            CellStyle money = book.createCellStyle();
            money.setDataFormat(book.createDataFormat().getFormat(MONEY_FORMAT));
            salesSheet(book.createSheet("Ventas"), sales, bold, money);
            summarySheet(book.createSheet("Resumen"), range, kpis, bold, money);
            book.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el reporte de ventas", e);
        }
    }

    private static void salesSheet(Sheet sheet, List<SaleRow> sales, CellStyle bold, CellStyle money) {
        Row header = sheet.createRow(0);
        for (int i = 0; i < HEADERS.length; i++) {
            text(header, i, HEADERS[i], bold);
        }
        int r = 1;
        for (SaleRow s : sales) {
            Row row = sheet.createRow(r++);
            text(row, 0, DATE.format(s.fecha().atZone(DateRange.LIMA)), null);
            row.createCell(1).setCellValue(s.pedido());
            text(row, 2, s.cliente(), null);
            text(row, 3, s.comprobante(), null);
            text(row, 4, s.metodoPago(), null);
            amount(row, 5, s.subtotal().doubleValue(), money);
            amount(row, 6, s.igv().doubleValue(), money);
            amount(row, 7, s.envio().doubleValue(), money);
            amount(row, 8, s.total().doubleValue(), money);
        }
        Row totals = sheet.createRow(r);
        text(totals, 4, "TOTAL", bold);
        for (int col = FIRST_AMOUNT_COLUMN; col < HEADERS.length; col++) {
            Cell cell = totals.createCell(col);
            String letter = String.valueOf((char) ('A' + col));
            // Fórmula en lugar de un valor fijo: si el administrador corrige una fila en Excel, el total se recalcula.
            cell.setCellFormula(sales.isEmpty() ? "0" : "SUM(" + letter + "2:" + letter + r + ")");
            cell.setCellStyle(money);
        }
        for (int i = 0; i < HEADERS.length; i++) {
            sheet.setColumnWidth(i, COLUMN_WIDTHS[i] * CHAR_WIDTH);
        }
        sheet.createFreezePane(0, 1);
    }

    private static void summarySheet(Sheet sheet, DateRange range, Kpis k, CellStyle bold, CellStyle money) {
        Row period = sheet.createRow(0);
        text(period, 0, "Periodo", bold);
        text(period, 1, range.desde() + " al " + range.hasta(), null);
        amountRow(sheet, 1, "Ventas del periodo", k.ventasPeriodo().doubleValue(), bold, money);
        amountRow(sheet, 2, "Ticket promedio", k.ticketPromedio().doubleValue(), bold, money);
        amountRow(sheet, 3, "Pedidos pagados", k.pedidosPagados(), bold, null);
        amountRow(sheet, 4, "Pedidos pendientes", k.pedidosPendientes(), bold, null);
        amountRow(sheet, 5, "Productos con stock bajo", k.stockBajo(), bold, null);
        sheet.setColumnWidth(0, SUMMARY_LABEL_WIDTH * CHAR_WIDTH);
        sheet.setColumnWidth(1, SUMMARY_VALUE_WIDTH * CHAR_WIDTH);
    }

    private static void amountRow(Sheet sheet, int index, String label, double value, CellStyle bold, CellStyle style) {
        Row row = sheet.createRow(index);
        text(row, 0, label, bold);
        amount(row, 1, value, style);
    }

    private static void text(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        if (style != null) {
            cell.setCellStyle(style);
        }
    }

    private static void amount(Row row, int col, double value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        if (style != null) {
            cell.setCellStyle(style);
        }
    }

    private static CellStyle boldStyle(XSSFWorkbook book) {
        Font font = book.createFont();
        font.setBold(true);
        CellStyle style = book.createCellStyle();
        style.setFont(font);
        return style;
    }
}
