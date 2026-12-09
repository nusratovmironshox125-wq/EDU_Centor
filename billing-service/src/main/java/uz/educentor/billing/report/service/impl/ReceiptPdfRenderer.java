package uz.educentor.billing.report.service.impl;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;
import uz.educentor.billing.config.BillingProperties;
import uz.educentor.billing.payment.dto.PaymentResponse;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Payment receipt as PDF (OpenPDF).
 */
@Component
public class ReceiptPdfRenderer {

    private static final float TITLE_SIZE = 16f;
    private static final float TEXT_SIZE = 11f;
    private static final float SPACING = 12f;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final BillingProperties properties;

    public ReceiptPdfRenderer(BillingProperties properties) {
        this.properties = properties;
    }

    public byte[] render(PaymentResponse payment) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A5);
        PdfWriter.getInstance(document, out);
        document.open();
        Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, TITLE_SIZE);
        Font text = FontFactory.getFont(FontFactory.HELVETICA, TEXT_SIZE);
        Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, TEXT_SIZE);

        Paragraph heading = new Paragraph("EDU_Centor - To'lov kvitansiyasi", title);
        heading.setAlignment(Element.ALIGN_CENTER);
        heading.setSpacingAfter(SPACING);
        document.add(heading);
        document.add(new Paragraph("Kvitansiya: " + payment.id(), text));
        document.add(new Paragraph("O'quvchi: " + nullSafe(payment.studentName()), text));
        document.add(new Paragraph("Sana: " + DATE_TIME.format(payment.paidAt().atZone(properties.zone())), text));
        document.add(new Paragraph("To'lov turi: " + payment.method(), text));
        Paragraph amount = new Paragraph("Summa: " + money(payment.amount()) + " so'm", bold);
        amount.setSpacingAfter(SPACING);
        document.add(amount);

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.addCell(new PdfPCell(new Phrase("Davr", bold)));
        table.addCell(new PdfPCell(new Phrase("Yopilgan summa", bold)));
        for (PaymentResponse.Allocation allocation : payment.allocations()) {
            table.addCell(new Phrase(allocation.period(), text));
            table.addCell(new Phrase(money(allocation.amount()), text));
        }
        document.add(table);
        if (payment.unallocated().signum() > 0) {
            document.add(new Paragraph("Oldindan to'lov (keyingi oylarga): " + money(payment.unallocated()), text));
        }
        if (payment.note() != null) {
            document.add(new Paragraph("Izoh: " + payment.note(), text));
        }
        document.close();
        return out.toByteArray();
    }

    private static String money(BigDecimal value) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
        return format.format(value).replace(',', ' ');
    }

    private static String nullSafe(String value) {
        return value == null ? "-" : value;
    }
}
