package uz.educentor.billing.report.service.impl;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import uz.educentor.billing.report.dto.DebtorRow;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * Debtors list as an Excel workbook (Apache POI).
 */
@Component
public class DebtorsExcelWriter {

    private static final String[] HEADERS = {"O'quvchi", "Guruh", "Davr", "Hisob", "To'langan", "Qarz",
            "To'lov muddati", "Kechikish (kun)"};

    public byte[] write(List<DebtorRow> rows) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Qarzdorlar");
            CellStyle header = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            header.setFont(bold);
            DataFormat format = workbook.createDataFormat();
            CellStyle money = workbook.createCellStyle();
            money.setDataFormat(format.getFormat("#,##0.00"));
            CellStyle date = workbook.createCellStyle();
            date.setDataFormat(format.getFormat("dd.mm.yyyy"));

            Row head = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(header);
            }
            int index = 1;
            for (DebtorRow row : rows) {
                Row line = sheet.createRow(index++);
                line.createCell(0).setCellValue(row.fullName() == null ? row.studentId().toString() : row.fullName());
                line.createCell(1).setCellValue(row.groupName() == null ? "" : row.groupName());
                line.createCell(2).setCellValue(row.period());
                moneyCell(line, 3, row.amount(), money);
                moneyCell(line, 4, row.paid(), money);
                moneyCell(line, 5, row.debt(), money);
                Cell due = line.createCell(6);
                due.setCellValue(row.dueDate());
                due.setCellStyle(date);
                line.createCell(7).setCellValue(row.overdueDays());
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** Excel stores numbers as floating point; the conversion happens only here, at the file boundary. */
    private static void moneyCell(Row line, int column, BigDecimal value, CellStyle style) {
        Cell cell = line.createCell(column);
        cell.setCellValue(value.doubleValue());
        cell.setCellStyle(style);
    }
}
