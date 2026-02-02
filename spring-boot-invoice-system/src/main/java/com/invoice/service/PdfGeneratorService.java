package com.invoice.service;

import com.invoice.entity.Invoice;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * PDF Generator Service
 * Generates PDF invoices using iText library.
 */
@Service
@Slf4j
public class PdfGeneratorService {

    @Value("${file.upload-dir}")
    private String uploadDir;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Generate PDF invoice and return file path
     */
    public String generateInvoicePdf(Invoice invoice) {
        try {
            // Create directory if not exists
            Path dirPath = Paths.get(uploadDir, "generated");
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            // Generate unique filename
            String fileName = "invoice_" + UUID.randomUUID().toString() + ".pdf";
            Path filePath = dirPath.resolve(fileName);

            // Create PDF
            PdfWriter writer = new PdfWriter(filePath.toString());
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);
            document.setMargins(50, 50, 50, 50);

            // Add header
            addHeader(document, invoice);

            // Add customer info
            addCustomerInfo(document, invoice);

            // Add invoice details
            addInvoiceDetails(document, invoice);

            // Add items table (if available)
            addItemsTable(document, invoice);

            // Add totals
            addTotals(document, invoice);

            // Add footer
            addFooter(document);

            document.close();

            log.info("PDF generated successfully: {}", filePath);
            return filePath.toString();

        } catch (IOException e) {
            log.error("Failed to generate PDF", e);
            throw new RuntimeException("Failed to generate PDF: " + e.getMessage());
        }
    }

    /**
     * Add header section
     */
    private void addHeader(Document document, Invoice invoice) {
        // Invoice title
        Paragraph title = new Paragraph("INVOICE")
                .setFontSize(28)
                .setBold()
                .setFontColor(ColorConstants.DARK_GRAY)
                .setTextAlignment(TextAlignment.CENTER);
        document.add(title);

        // Invoice number
        if (invoice.getInvoiceNumber() != null) {
            Paragraph invoiceNum = new Paragraph("Invoice #: " + invoice.getInvoiceNumber())
                    .setFontSize(12)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20);
            document.add(invoiceNum);
        }
    }

    /**
     * Add customer information
     */
    private void addCustomerInfo(Document document, Invoice invoice) {
        document.add(new Paragraph("Bill To:")
                .setBold()
                .setFontSize(12)
                .setMarginTop(20));

        if (invoice.getCustomerName() != null) {
            document.add(new Paragraph(invoice.getCustomerName())
                    .setFontSize(11));
        }

        if (invoice.getCustomerAddress() != null) {
            document.add(new Paragraph(invoice.getCustomerAddress())
                    .setFontSize(10)
                    .setFontColor(ColorConstants.GRAY));
        }
    }

    /**
     * Add invoice details (dates, status, etc.)
     */
    private void addInvoiceDetails(Document document, Invoice invoice) {
        // Create details table
        Table detailsTable = new Table(new float[]{1, 1})
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginTop(20);

        // Invoice date
        if (invoice.getInvoiceDate() != null) {
            detailsTable.addCell(createDetailCell("Invoice Date:"));
            detailsTable.addCell(createDetailCell(invoice.getInvoiceDate().format(DATE_FORMATTER)));
        }

        // Due date
        if (invoice.getDueDate() != null) {
            detailsTable.addCell(createDetailCell("Due Date:"));
            detailsTable.addCell(createDetailCell(invoice.getDueDate().format(DATE_FORMATTER)));
        }

        // Payment status
        detailsTable.addCell(createDetailCell("Status:"));
        detailsTable.addCell(createDetailCell(invoice.getPaymentStatus().toString()));

        // Transaction type
        detailsTable.addCell(createDetailCell("Type:"));
        detailsTable.addCell(createDetailCell(invoice.getTransactionType().toString()));

        document.add(detailsTable);
    }

    /**
     * Add items table
     */
    private void addItemsTable(Document document, Invoice invoice) {
        document.add(new Paragraph("Items:")
                .setBold()
                .setFontSize(12)
                .setMarginTop(30));

        // Create items table
        Table itemsTable = new Table(new float[]{3, 1})
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginTop(10);

        // Header row
        itemsTable.addHeaderCell(createHeaderCell("Description"));
        itemsTable.addHeaderCell(createHeaderCell("Amount"));

        // Invoice name/description as main item
        itemsTable.addCell(createTableCell(invoice.getName()));
        itemsTable.addCell(createTableCell(formatAmount(invoice.getAmount())));

        // Description if available
        if (invoice.getDescription() != null && !invoice.getDescription().isEmpty()) {
            itemsTable.addCell(createTableCell(invoice.getDescription()));
            itemsTable.addCell(createTableCell("-"));
        }

        document.add(itemsTable);
    }

    /**
     * Add totals section
     */
    private void addTotals(Document document, Invoice invoice) {
        Table totalsTable = new Table(new float[]{3, 1})
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginTop(20);

        // Subtotal
        totalsTable.addCell(createTotalLabelCell("Subtotal:"));
        totalsTable.addCell(createTotalValueCell(formatAmount(invoice.getAmount())));

        // Tax
        if (invoice.getTax() != null && invoice.getTax().compareTo(BigDecimal.ZERO) > 0) {
            totalsTable.addCell(createTotalLabelCell("Tax:"));
            totalsTable.addCell(createTotalValueCell("+ " + formatAmount(invoice.getTax())));
        }

        // Discount
        if (invoice.getDiscount() != null && invoice.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
            totalsTable.addCell(createTotalLabelCell("Discount:"));
            totalsTable.addCell(createTotalValueCell("- " + formatAmount(invoice.getDiscount())));
        }

        // Total
        BigDecimal total = invoice.getTotalAmount() != null ? invoice.getTotalAmount() : invoice.getAmount();
        totalsTable.addCell(createTotalLabelCell("Total:").setBold());
        totalsTable.addCell(createTotalValueCell(formatAmount(total)).setBold());

        document.add(totalsTable);
    }

    /**
     * Add footer
     */
    private void addFooter(Document document) {
        document.add(new Paragraph("Thank you for your business!")
                .setFontSize(10)
                .setFontColor(ColorConstants.GRAY)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(50));
    }

    // ========== Helper methods ==========

    private Cell createDetailCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setFontSize(10))
                .setBorder(null)
                .setPadding(5);
    }

    private Cell createHeaderCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setBold().setFontSize(10))
                .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                .setPadding(8);
    }

    private Cell createTableCell(String text) {
        return new Cell()
                .add(new Paragraph(text != null ? text : "").setFontSize(10))
                .setPadding(8);
    }

    private Cell createTotalLabelCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setFontSize(11))
                .setBorder(null)
                .setPadding(5)
                .setTextAlignment(TextAlignment.RIGHT);
    }

    private Cell createTotalValueCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setFontSize(11))
                .setBorder(null)
                .setPadding(5)
                .setTextAlignment(TextAlignment.RIGHT);
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) return "$0.00";
        return String.format("$%.2f", amount);
    }
}
