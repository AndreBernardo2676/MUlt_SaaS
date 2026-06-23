package com.churchmanager.service;

import com.churchmanager.dto.financial.FinancialReportDTO;
import com.churchmanager.dto.financial.FinancialSummaryDTO;
import com.churchmanager.dto.financial.FinancialTransactionResponseDTO;
import com.churchmanager.exception.InvalidTransactionException;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Serviço responsável pela geração de relatórios financeiros em formato
 * Excel (Apache POI) e PDF (OpenPDF / com.lowagie).
 */
@Service
@Slf4j
public class FinancialReportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // ==================== EXPORTAÇÃO EXCEL ====================

    public byte[] exportToExcel(FinancialReportDTO report) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // Estilos
            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle currencyStyle = createCurrencyStyle(workbook);
            CellStyle dateStyle = createDateStyle(workbook);
            CellStyle labelStyle = createLabelStyle(workbook);

            // ---------- Aba 1: Resumo ----------
            buildSummarySheet(workbook, report, titleStyle, headerStyle, currencyStyle, labelStyle);

            // ---------- Aba 2: Transações ----------
            buildTransactionsSheet(workbook, report, titleStyle, headerStyle, currencyStyle, dateStyle);

            // ---------- Aba 3: Por Categoria ----------
            buildGroupedSheet(workbook, "Por Categoria", report.getByCategory(),
                    titleStyle, headerStyle, currencyStyle);

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Erro ao gerar relatório Excel", e);
            throw new InvalidTransactionException("Erro ao gerar relatório Excel: " + e.getMessage());
        }
    }

    private void buildSummarySheet(Workbook workbook, FinancialReportDTO report,
                                   CellStyle titleStyle, CellStyle headerStyle,
                                   CellStyle currencyStyle, CellStyle labelStyle) {
        Sheet sheet = workbook.createSheet("Resumo");
        sheet.setColumnWidth(0, 8000);
        sheet.setColumnWidth(1, 5000);

        int row = 0;
        Row titleRow = sheet.createRow(row++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("Relatório Financeiro");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 1));

        String periodo = formatPeriod(report);
        Row periodRow = sheet.createRow(row++);
        periodRow.createCell(0).setCellValue("Período: " + periodo);
        Row genRow = sheet.createRow(row++);
        genRow.createCell(0).setCellValue("Gerado em: " + safe(report.getGeneratedAt()));
        row++;

        FinancialSummaryDTO s = report.getSummary();
        Row hRow = sheet.createRow(row++);
        Cell h1 = hRow.createCell(0); h1.setCellValue("Indicador"); h1.setCellStyle(headerStyle);
        Cell h2 = hRow.createCell(1); h2.setCellValue("Valor"); h2.setCellStyle(headerStyle);

        row = addSummaryRow(sheet, row, "Total de Receitas", s.getTotalIncome(), labelStyle, currencyStyle);
        row = addSummaryRow(sheet, row, "Total de Despesas", s.getTotalExpense(), labelStyle, currencyStyle);
        row = addSummaryRow(sheet, row, "Saldo", s.getBalance(), labelStyle, currencyStyle);

        Row c1 = sheet.createRow(row++);
        Cell c1l = c1.createCell(0); c1l.setCellValue("Qtd. Receitas"); c1l.setCellStyle(labelStyle);
        c1.createCell(1).setCellValue(s.getIncomeCount());
        Row c2 = sheet.createRow(row++);
        Cell c2l = c2.createCell(0); c2l.setCellValue("Qtd. Despesas"); c2l.setCellStyle(labelStyle);
        c2.createCell(1).setCellValue(s.getExpenseCount());
        Row c3 = sheet.createRow(row++);
        Cell c3l = c3.createCell(0); c3l.setCellValue("Total de Transações"); c3l.setCellStyle(labelStyle);
        c3.createCell(1).setCellValue(s.getTotalCount());
    }

    private int addSummaryRow(Sheet sheet, int row, String label, BigDecimal value,
                              CellStyle labelStyle, CellStyle currencyStyle) {
        Row r = sheet.createRow(row);
        Cell l = r.createCell(0);
        l.setCellValue(label);
        l.setCellStyle(labelStyle);
        Cell v = r.createCell(1);
        v.setCellValue(value != null ? value.doubleValue() : 0d);
        v.setCellStyle(currencyStyle);
        return row + 1;
    }

    private void buildTransactionsSheet(Workbook workbook, FinancialReportDTO report,
                                        CellStyle titleStyle, CellStyle headerStyle,
                                        CellStyle currencyStyle, CellStyle dateStyle) {
        Sheet sheet = workbook.createSheet("Transações");
        int row = 0;
        Row titleRow = sheet.createRow(row++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("Transações do Período");
        titleCell.setCellStyle(titleStyle);

        String[] headers = {"Data", "Tipo", "Categoria", "Descrição", "Forma de Pagamento", "Membro", "Valor"};
        Row headerRow = sheet.createRow(row++);
        for (int i = 0; i < headers.length; i++) {
            Cell c = headerRow.createCell(i);
            c.setCellValue(headers[i]);
            c.setCellStyle(headerStyle);
        }

        List<FinancialTransactionResponseDTO> txs = report.getTransactions();
        if (txs != null) {
            for (FinancialTransactionResponseDTO t : txs) {
                Row r = sheet.createRow(row++);
                Cell dateCell = r.createCell(0);
                dateCell.setCellValue(t.getReferenceDate() != null ? t.getReferenceDate().format(DATE_FMT) : "");
                dateCell.setCellStyle(dateStyle);
                r.createCell(1).setCellValue(translateType(t.getType()));
                r.createCell(2).setCellValue(t.getCategory() != null ? t.getCategory().getName() : "");
                r.createCell(3).setCellValue(safe(t.getDescription()));
                r.createCell(4).setCellValue(translatePaymentMethod(t.getPaymentMethod()));
                r.createCell(5).setCellValue(safe(t.getMemberName()));
                Cell amount = r.createCell(6);
                amount.setCellValue(t.getAmount() != null ? t.getAmount().doubleValue() : 0d);
                amount.setCellStyle(currencyStyle);
            }
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void buildGroupedSheet(Workbook workbook, String name,
                                   List<FinancialReportDTO.GroupedAmount> grouped,
                                   CellStyle titleStyle, CellStyle headerStyle, CellStyle currencyStyle) {
        Sheet sheet = workbook.createSheet(name);
        int row = 0;
        Row titleRow = sheet.createRow(row++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue(name);
        titleCell.setCellStyle(titleStyle);

        String[] headers = {"Categoria", "Tipo", "Quantidade", "Valor"};
        Row headerRow = sheet.createRow(row++);
        for (int i = 0; i < headers.length; i++) {
            Cell c = headerRow.createCell(i);
            c.setCellValue(headers[i]);
            c.setCellStyle(headerStyle);
        }

        if (grouped != null) {
            for (FinancialReportDTO.GroupedAmount g : grouped) {
                Row r = sheet.createRow(row++);
                r.createCell(0).setCellValue(safe(g.getLabel()));
                r.createCell(1).setCellValue(translateType(g.getType()));
                r.createCell(2).setCellValue(g.getCount());
                Cell amount = r.createCell(3);
                amount.setCellValue(g.getAmount() != null ? g.getAmount().doubleValue() : 0d);
                amount.setCellStyle(currencyStyle);
            }
        }
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    // ----- Estilos Excel -----

    private CellStyle createTitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        style.setFont(font);
        return style;
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private CellStyle createCurrencyStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        DataFormat format = wb.createDataFormat();
        style.setDataFormat(format.getFormat("\"R$\" #,##0.00"));
        return style;
    }

    private CellStyle createDateStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createLabelStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    // ==================== EXPORTAÇÃO PDF ====================

    public byte[] exportToPdf(FinancialReportDTO report) {
        Document document = new Document(PageSize.A4, 36, 36, 54, 36);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfWriter.getInstance(document, out);
            document.open();

            com.lowagie.text.Font titleFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 18, com.lowagie.text.Font.BOLD, new Color(0, 51, 102));
            com.lowagie.text.Font subtitleFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 10, com.lowagie.text.Font.NORMAL, Color.DARK_GRAY);
            com.lowagie.text.Font sectionFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 13, com.lowagie.text.Font.BOLD, new Color(0, 51, 102));

            Paragraph title = new Paragraph("Relatório Financeiro", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph period = new Paragraph("Período: " + formatPeriod(report), subtitleFont);
            period.setAlignment(Element.ALIGN_CENTER);
            document.add(period);

            Paragraph generated = new Paragraph("Gerado em: " + safe(report.getGeneratedAt()), subtitleFont);
            generated.setAlignment(Element.ALIGN_CENTER);
            generated.setSpacingAfter(20);
            document.add(generated);

            // ----- Resumo -----
            document.add(buildSectionTitle("Resumo", sectionFont));
            document.add(buildSummaryTable(report.getSummary()));

            // ----- Por Categoria -----
            if (report.getByCategory() != null && !report.getByCategory().isEmpty()) {
                Paragraph sp = buildSectionTitle("Por Categoria", sectionFont);
                sp.setSpacingBefore(20);
                document.add(sp);
                document.add(buildGroupedTable(report.getByCategory()));
            }

            // ----- Transações -----
            if (report.getTransactions() != null && !report.getTransactions().isEmpty()) {
                Paragraph sp = buildSectionTitle("Transações", sectionFont);
                sp.setSpacingBefore(20);
                document.add(sp);
                document.add(buildTransactionsTable(report.getTransactions()));
            }

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Erro ao gerar relatório PDF", e);
            throw new InvalidTransactionException("Erro ao gerar relatório PDF: " + e.getMessage());
        }
    }

    private Paragraph buildSectionTitle(String text, com.lowagie.text.Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingAfter(8);
        return p;
    }

    private PdfPTable buildSummaryTable(FinancialSummaryDTO s) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{2.5f, 1.5f});

        addLabelValueRow(table, "Total de Receitas", formatCurrency(s.getTotalIncome()), new Color(0, 128, 0));
        addLabelValueRow(table, "Total de Despesas", formatCurrency(s.getTotalExpense()), new Color(178, 34, 34));
        addLabelValueRow(table, "Saldo", formatCurrency(s.getBalance()),
                s.getBalance() != null && s.getBalance().signum() >= 0 ? new Color(0, 128, 0) : new Color(178, 34, 34));
        addLabelValueRow(table, "Qtd. Receitas", String.valueOf(s.getIncomeCount()), Color.BLACK);
        addLabelValueRow(table, "Qtd. Despesas", String.valueOf(s.getExpenseCount()), Color.BLACK);
        addLabelValueRow(table, "Total de Transações", String.valueOf(s.getTotalCount()), Color.BLACK);
        return table;
    }

    private void addLabelValueRow(PdfPTable table, String label, String value, Color valueColor) {
        com.lowagie.text.Font labelFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 11, com.lowagie.text.Font.BOLD);
        com.lowagie.text.Font valueFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 11, com.lowagie.text.Font.NORMAL, valueColor);

        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setPadding(6);
        labelCell.setBackgroundColor(new Color(240, 240, 240));
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, valueFont));
        valueCell.setPadding(6);
        valueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(valueCell);
    }

    private PdfPTable buildGroupedTable(List<FinancialReportDTO.GroupedAmount> grouped) throws DocumentException {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{3f, 1.5f, 1.2f, 2f});

        addHeaderCell(table, "Categoria");
        addHeaderCell(table, "Tipo");
        addHeaderCell(table, "Qtd.");
        addHeaderCell(table, "Valor");

        com.lowagie.text.Font cellFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 9, com.lowagie.text.Font.NORMAL);
        for (FinancialReportDTO.GroupedAmount g : grouped) {
            table.addCell(buildCell(safe(g.getLabel()), cellFont, Element.ALIGN_LEFT));
            table.addCell(buildCell(translateType(g.getType()), cellFont, Element.ALIGN_CENTER));
            table.addCell(buildCell(String.valueOf(g.getCount()), cellFont, Element.ALIGN_CENTER));
            table.addCell(buildCell(formatCurrency(g.getAmount()), cellFont, Element.ALIGN_RIGHT));
        }
        return table;
    }

    private PdfPTable buildTransactionsTable(List<FinancialTransactionResponseDTO> txs) throws DocumentException {
        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.3f, 1f, 2f, 2.5f, 1.5f});

        addHeaderCell(table, "Data");
        addHeaderCell(table, "Tipo");
        addHeaderCell(table, "Categoria");
        addHeaderCell(table, "Descrição");
        addHeaderCell(table, "Valor");

        com.lowagie.text.Font cellFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 9, com.lowagie.text.Font.NORMAL);
        for (FinancialTransactionResponseDTO t : txs) {
            table.addCell(buildCell(t.getReferenceDate() != null ? t.getReferenceDate().format(DATE_FMT) : "",
                    cellFont, Element.ALIGN_CENTER));
            table.addCell(buildCell(translateType(t.getType()), cellFont, Element.ALIGN_CENTER));
            table.addCell(buildCell(t.getCategory() != null ? t.getCategory().getName() : "",
                    cellFont, Element.ALIGN_LEFT));
            table.addCell(buildCell(safe(t.getDescription()), cellFont, Element.ALIGN_LEFT));
            table.addCell(buildCell(formatCurrency(t.getAmount()), cellFont, Element.ALIGN_RIGHT));
        }
        return table;
    }

    private void addHeaderCell(PdfPTable table, String text) {
        com.lowagie.text.Font headerFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 10, com.lowagie.text.Font.BOLD, Color.WHITE);
        PdfPCell cell = new PdfPCell(new Phrase(text, headerFont));
        cell.setBackgroundColor(new Color(0, 51, 102));
        cell.setPadding(6);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private PdfPCell buildCell(String text, com.lowagie.text.Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }

    // ==================== HELPERS ====================

    private String formatPeriod(FinancialReportDTO report) {
        String start = report.getStartDate() != null ? report.getStartDate().format(DATE_FMT) : "Início";
        String end = report.getEndDate() != null ? report.getEndDate().format(DATE_FMT) : "Hoje";
        return start + " a " + end;
    }

    private String formatCurrency(BigDecimal value) {
        if (value == null) value = BigDecimal.ZERO;
        return String.format("R$ %,.2f", value.doubleValue());
    }

    private String translateType(String type) {
        if (type == null) return "";
        return switch (type.toUpperCase()) {
            case "INCOME" -> "Receita";
            case "EXPENSE" -> "Despesa";
            default -> type;
        };
    }

    private String translatePaymentMethod(String pm) {
        if (pm == null) return "";
        return switch (pm.toUpperCase()) {
            case "CASH" -> "Dinheiro";
            case "DEBIT" -> "Débito";
            case "CREDIT" -> "Crédito";
            case "PIX" -> "PIX";
            case "TRANSFER" -> "Transferência";
            case "CHECK" -> "Cheque";
            default -> pm;
        };
    }

    private String safe(String s) {
        return s != null ? s : "";
    }
}
