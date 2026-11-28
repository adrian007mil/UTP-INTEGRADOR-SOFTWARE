package pe.edu.utp.omnimelody.notification;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import pe.edu.utp.omnimelody.order.OrderViews.OrderLine;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptDocument;
import pe.edu.utp.omnimelody.order.OrderViews.ReceiptType;
import pe.edu.utp.omnimelody.pricing.Money;

/** RF-20: comprobante electrónico en PDF (boleta o factura) con OpenPDF, para adjuntarlo al correo (RF-21). */
@Component
public class ReceiptPdfRenderer {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Font TITLE = new Font(Font.HELVETICA, 14, Font.BOLD);
    private static final Font BOLD = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final Font NORMAL = new Font(Font.HELVETICA, 10);
    private static final Font NOTE = new Font(Font.HELVETICA, 8, Font.ITALIC);
    private static final float[] COLUMNS = {1f, 5f, 2f, 2f};

    public byte[] render(ReceiptDocument doc) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(pdf, out);
        pdf.open();
        header(pdf, doc);
        pdf.add(lines(doc));
        totals(pdf, doc);
        pdf.add(new Paragraph("Comprobante simulado con fines académicos; no tiene validez tributaria.", NOTE));
        pdf.close();
        return out.toByteArray();
    }

    private static void header(Document pdf, ReceiptDocument doc) {
        String title = doc.comprobante().tipo() == ReceiptType.FACTURA ? "FACTURA ELECTRÓNICA" : "BOLETA DE VENTA ELECTRÓNICA";
        pdf.add(new Paragraph("OmniMelody S.A.C. — RUC 20000000001 (simulado)", BOLD));
        pdf.add(new Paragraph(title + "  " + doc.comprobante().serie() + "-" + doc.comprobante().numero(), TITLE));
        pdf.add(new Paragraph("Fecha de emisión: " + DATE.format(doc.comprobante().fechaEmision().atZone(LIMA)), NORMAL));
        String label = doc.comprobante().tipo() == ReceiptType.FACTURA ? "RUC: " : "DNI: ";
        pdf.add(new Paragraph("Cliente: " + doc.comprobante().razonSocial() + "   " + label + doc.comprobante().documentoCliente(), NORMAL));
        pdf.add(new Paragraph("Pedido N.º " + doc.pedido().id() + " — Pago: " + doc.pedido().metodoPago(), NORMAL));
        pdf.add(new Paragraph(" "));
    }

    private static PdfPTable lines(ReceiptDocument doc) {
        PdfPTable table = new PdfPTable(COLUMNS);
        table.setWidthPercentage(100);
        for (String head : new String[] {"Cant.", "Descripción", "P. unit.", "Importe"}) {
            table.addCell(new Paragraph(head, BOLD));
        }
        for (OrderLine line : doc.detalles()) {
            table.addCell(new Paragraph(String.valueOf(line.cantidad()), NORMAL));
            table.addCell(new Paragraph(line.nombre(), NORMAL));
            table.addCell(new Paragraph(Money.format(line.precioUnitario()), NORMAL));
            table.addCell(new Paragraph(Money.format(line.subtotal()), NORMAL));
        }
        return table;
    }

    private static void totals(Document pdf, ReceiptDocument doc) {
        pdf.add(new Paragraph(" "));
        total(pdf, "Op. gravada", doc.pedido().subtotal(), NORMAL);
        total(pdf, "IGV (18%)", doc.pedido().igv(), NORMAL);
        total(pdf, "Envío", doc.pedido().costoEnvio(), NORMAL);
        total(pdf, "TOTAL", doc.pedido().total(), BOLD);
        pdf.add(new Paragraph(" "));
    }

    private static void total(Document pdf, String label, BigDecimal amount, Font font) {
        Paragraph p = new Paragraph(label + ": " + Money.format(amount), font);
        p.setAlignment(Element.ALIGN_RIGHT);
        pdf.add(p);
    }
}
