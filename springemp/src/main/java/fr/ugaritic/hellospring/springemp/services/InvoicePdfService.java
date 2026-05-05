package fr.ugaritic.hellospring.springemp.services;

import fr.ugaritic.hellospring.springemp.models.Invoice;
import fr.ugaritic.hellospring.springemp.models.InvoiceRow;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class InvoicePdfService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final PDType1Font FONT = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font FONT_BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDType1Font FONT_MONO = new PDType1Font(Standard14Fonts.FontName.COURIER);

    // Palette (0..1 floats) inspired by the provided mock.
    private static final float[] C_HEADER = rgb(25, 40, 56);          // dark blue/gray
    private static final float[] C_HEADER_ACCENT = rgb(16, 28, 44);   // darker
    private static final float[] C_WHITE = rgb(255, 255, 255);
    private static final float[] C_TEXT = rgb(25, 28, 30);            // near-black
    private static final float[] C_MUTED = rgb(90, 100, 112);
    private static final float[] C_BORDER = rgb(186, 205, 216);       // soft blue-gray
    private static final float[] C_TABLE_HEAD = rgb(236, 246, 252);   // very light blue
    private static final float[] C_TABLE_ALT = rgb(250, 252, 254);    // almost white
    private static final float[] C_TOTAL = rgb(22, 36, 52);           // dark bar

    private final String companyName;
    private final String companyLine1;
    private final String companyLine2;
    private final String clientDetailsTitle;
    private final String clientLabel;
    private final String invoiceTitlePrefix;
    private final String labelStatus;
    private final String labelCreatedAt;
    private final String labelInvoicedAt;
    private final String labelPaidAt;
    private final String colProduct;
    private final String colUnitPrice;
    private final String colQuantity;
    private final String colTotal;
    private final String totalLabel;
    private final String currencySymbol;

    public InvoicePdfService(
            @Value("${invoice.pdf.company.name:COMPANY NAME}") String companyName,
            @Value("${invoice.pdf.company.line1:123 Business Avenue}") String companyLine1,
            @Value("${invoice.pdf.company.line2:Cityville, Country}") String companyLine2,
            @Value("${invoice.pdf.header.clientDetailsTitle:CLIENT DETAILS}") String clientDetailsTitle,
            @Value("${invoice.pdf.header.clientLabel:Client}") String clientLabel,
            @Value("${invoice.pdf.invoiceTitlePrefix:Facture}") String invoiceTitlePrefix,
            @Value("${invoice.pdf.labels.status:Statut}") String labelStatus,
            @Value("${invoice.pdf.labels.createdAt:Date de création}") String labelCreatedAt,
            @Value("${invoice.pdf.labels.invoicedAt:Date d'émission}") String labelInvoicedAt,
            @Value("${invoice.pdf.labels.paidAt:Date de paiement}") String labelPaidAt,
            @Value("${invoice.pdf.table.col.product:PRODUIT}") String colProduct,
            @Value("${invoice.pdf.table.col.unitPrice:PRIX UNITAIRE}") String colUnitPrice,
            @Value("${invoice.pdf.table.col.quantity:QUANTITÉ}") String colQuantity,
            @Value("${invoice.pdf.table.col.total:TOTAL}") String colTotal,
            @Value("${invoice.pdf.total.label:TOTAL TTC}") String totalLabel,
            @Value("${invoice.pdf.currency.symbol:EUR}") String currencySymbol
    ) {
        this.companyName = companyName;
        this.companyLine1 = companyLine1;
        this.companyLine2 = companyLine2;
        this.clientDetailsTitle = clientDetailsTitle;
        this.clientLabel = clientLabel;
        this.invoiceTitlePrefix = invoiceTitlePrefix;
        this.labelStatus = labelStatus;
        this.labelCreatedAt = labelCreatedAt;
        this.labelInvoicedAt = labelInvoicedAt;
        this.labelPaidAt = labelPaidAt;
        this.colProduct = colProduct;
        this.colUnitPrice = colUnitPrice;
        this.colQuantity = colQuantity;
        this.colTotal = colTotal;
        this.totalLabel = totalLabel;
        this.currencySymbol = currencySymbol == null ? "EUR" : currencySymbol;
    }

    public byte[] renderInvoicePdf(Invoice invoice, BigDecimal total) {
        try (PDDocument doc = new PDDocument()) {
            float margin = 48;
            PDRectangle pageSize = PDRectangle.A4;
            float pageW = pageSize.getWidth();
            float pageH = pageSize.getHeight();
            float contentW = pageW - (margin * 2);

            // Columns: Product | Unit price | Qty | Line total
            float[] colW = new float[]{
                    contentW * 0.55f,
                    contentW * 0.17f,
                    contentW * 0.10f,
                    contentW * 0.18f
            };

            PDPage page = new PDPage(pageSize);
            doc.addPage(page);

            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = pageH - margin;

            try {
                y = drawHeaderBand(cs, margin, y, pageW, invoice);
                y -= 18;
                y = drawInvoiceTitleAndMeta(cs, margin, y, invoice);

                y -= 16;
                y = drawTableHeader(cs, margin, y, colW);

                List<InvoiceRow> rows = invoice.getRows() == null ? List.of() : invoice.getRows();
                boolean alt = false;
                for (InvoiceRow r : rows) {
                    if (y < margin + 80) { // new page
                        cs.close();
                        page = new PDPage(pageSize);
                        doc.addPage(page);
                        cs = new PDPageContentStream(doc, page);
                        y = pageH - margin;
                        y = drawHeaderBand(cs, margin, y, pageW, invoice);
                        y -= 18;
                        y = drawTableHeader(cs, margin, y, colW);
                    }
                    y = drawTableRow(cs, margin, y, colW, r, alt);
                    alt = !alt;
                }

                // Close the table with a bottom line for cleanliness
                setStrokeColor(cs, C_BORDER);
                drawHorizontalLine(cs, margin, margin + contentW, y + 4);
                setStrokeColor(cs, C_TEXT);

                y -= 18;
                drawTotalBar(cs, margin, y, contentW, total);
            } finally {
                cs.close();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate PDF", e);
        }
    }

    private static float writeTitle(PDPageContentStream cs, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(FONT_BOLD, 18);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
        return y - 26;
    }

    private float drawHeaderBand(PDPageContentStream cs, float margin, float topY, float pageW, Invoice invoice) throws IOException {
        float bandH = 74;
        float yBottom = topY - bandH;

        // Main band
        setFillColor(cs, C_HEADER);
        cs.addRect(0, yBottom, pageW, bandH);
        cs.fill();

        // Simple accent strip (right side)
        setFillColor(cs, C_HEADER_ACCENT);
        cs.addRect(pageW * 0.60f, yBottom, pageW * 0.40f, bandH);
        cs.fill();

        // Text
        float leftX = margin;
        float rightX = pageW * 0.63f;
        float ty = topY - 22;

        setFillColor(cs, C_WHITE);
        drawText(cs, FONT_BOLD, 14, leftX, ty, safe(companyName));
        drawText(cs, FONT, 9, leftX, ty - 14, safe(companyLine1));
        drawText(cs, FONT, 9, leftX, ty - 26, safe(companyLine2));

        drawText(cs, FONT_BOLD, 10, rightX, ty + 2, safe(clientDetailsTitle));
        drawText(cs, FONT, 9, rightX, ty - 14, safe(clientLabel) + " : " + safeNameFromInvoice(buildClientDisplayName(invoice)));

        setFillColor(cs, C_TEXT);
        return yBottom;
    }

    private float drawInvoiceTitleAndMeta(PDPageContentStream cs, float x, float y, Invoice invoice) throws IOException {
        String status = invoice.getStatus() == null ? "-" : invoice.getStatus().getLabel();
        String created = invoice.getCreatedAt() == null ? "-" : DT.format(invoice.getCreatedAt());
        String invoiced = invoice.getInvoicedAt() == null ? "-" : DT.format(invoice.getInvoicedAt());
        String paid = invoice.getPaidAt() == null ? "-" : DT.format(invoice.getPaidAt());

        setFillColor(cs, C_TEXT);
        drawText(cs, FONT_BOLD, 18, x, y, safe(invoiceTitlePrefix) + " #" + invoice.getId());
        y -= 18;

        setFillColor(cs, C_MUTED);
        y = writeLineSmall(cs, x, y, safe(labelStatus) + " : " + status);
        y = writeLineSmall(cs, x, y, safe(labelCreatedAt) + " : " + created);
        y = writeLineSmall(cs, x, y, safe(labelInvoicedAt) + " : " + invoiced);
        y = writeLineSmall(cs, x, y, safe(labelPaidAt) + " : " + paid);

        setFillColor(cs, C_TEXT);
        return y;
    }

    private float drawTableHeader(PDPageContentStream cs, float x, float y, float[] colW) throws IOException {
        float rowH = 20;
        float top = y;
        float bottom = y - rowH;

        // background (light blue)
        setFillColor(cs, C_TABLE_HEAD);
        cs.addRect(x, bottom, sum(colW), rowH);
        cs.fill();

        // borders
        setStrokeColor(cs, C_BORDER);
        drawHorizontalLine(cs, x, x + sum(colW), top);
        drawHorizontalLine(cs, x, x + sum(colW), bottom);
        drawVerticalLines(cs, x, top, bottom, colW);
        setStrokeColor(cs, C_TEXT);

        // text
        float pad = 8;
        float textY = bottom + 6;
        setFillColor(cs, C_TEXT);
        drawText(cs, FONT_BOLD, 9, x + pad, textY, safe(colProduct));
        drawTextRight(cs, FONT_BOLD, 9, x + colW[0] + colW[1] - pad, textY, safe(colUnitPrice));
        drawTextRight(cs, FONT_BOLD, 9, x + colW[0] + colW[1] + colW[2] - pad, textY, safe(colQuantity));
        drawTextRight(cs, FONT_BOLD, 9, x + sum(colW) - pad, textY, safe(colTotal));

        return bottom - 2;
    }

    private float drawTableRow(PDPageContentStream cs, float x, float y, float[] colW, InvoiceRow r, boolean alt) throws IOException {
        float rowH = 20;
        float top = y;
        float bottom = y - rowH;

        String name = "-";
        BigDecimal unit = null;
        int qty = r.getQuantity() == null ? 0 : r.getQuantity();
        if (r.getProduct() != null) {
            name = safe(r.getProduct().getName());
            unit = r.getProduct().getPrice();
        }
        BigDecimal lineTotal = unit == null ? BigDecimal.ZERO : unit.multiply(BigDecimal.valueOf(qty));

        if (alt) {
            setFillColor(cs, C_TABLE_ALT);
            cs.addRect(x, bottom, sum(colW), rowH);
            cs.fill();
        }

        // borders
        setStrokeColor(cs, C_BORDER);
        drawHorizontalLine(cs, x, x + sum(colW), bottom);
        drawVerticalLines(cs, x, top, bottom, colW);
        setStrokeColor(cs, C_TEXT);

        float pad = 8;
        float textY = bottom + 6;
        setFillColor(cs, C_TEXT);
        drawText(cs, FONT, 10, x + pad, textY, truncate(name, 55));
        drawTextRight(cs, FONT_MONO, 10, x + colW[0] + colW[1] - pad, textY, formatMoney(unit));
        drawTextRight(cs, FONT_MONO, 10, x + colW[0] + colW[1] + colW[2] - pad, textY, String.valueOf(qty));
        drawTextRight(cs, FONT_MONO, 10, x + sum(colW) - pad, textY, formatMoney(lineTotal));

        return bottom - 2;
    }

    private static float writeLine(PDPageContentStream cs, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(FONT, 11);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
        return y - 14;
    }

    private static float writeLineBold(PDPageContentStream cs, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(FONT_BOLD, 12);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
        return y - 16;
    }

    private void drawTotalBar(PDPageContentStream cs, float x, float y, float tableWidth, BigDecimal total) throws IOException {
        float barW = Math.min(320, tableWidth);
        float barH = 28;
        float left = x + tableWidth - barW;
        float bottom = y - barH;

        setFillColor(cs, C_TOTAL);
        cs.addRect(left, bottom, barW, barH);
        cs.fill();

        float pad = 10;
        setFillColor(cs, C_WHITE);
        drawText(cs, FONT_BOLD, 11, left + pad, bottom + 9, safe(totalLabel));
        drawTextRight(cs, FONT_BOLD, 11, left + barW - pad, bottom + 9, formatMoney(total));
        setFillColor(cs, C_TEXT);
    }

    private static void setStrokeColor(PDPageContentStream cs, float[] rgb) throws IOException {
        cs.setStrokingColor(rgb[0], rgb[1], rgb[2]);
    }

    private static void setFillColor(PDPageContentStream cs, float[] rgb) throws IOException {
        cs.setNonStrokingColor(rgb[0], rgb[1], rgb[2]);
    }

    private static void drawHorizontalLine(PDPageContentStream cs, float x1, float x2, float y) throws IOException {
        cs.moveTo(x1, y);
        cs.lineTo(x2, y);
        cs.stroke();
    }

    private static void drawVerticalLines(PDPageContentStream cs, float x, float top, float bottom, float[] colW) throws IOException {
        float cur = x;
        // left border
        cs.moveTo(cur, top);
        cs.lineTo(cur, bottom);
        cs.stroke();

        for (float w : colW) {
            cur += w;
            cs.moveTo(cur, top);
            cs.lineTo(cur, bottom);
            cs.stroke();
        }
    }

    private static void drawText(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(safe(text));
        cs.endText();
    }

    private static void drawTextRight(PDPageContentStream cs, PDType1Font font, float size, float rightX, float y, String text) throws IOException {
        String t = safe(text);
        float w = font.getStringWidth(t) / 1000f * size;
        drawText(cs, font, size, rightX - w, y, t);
    }

    private String formatMoney(BigDecimal v) {
        if (v == null) return "-";
        String sym = currencySymbol == null ? "EUR" : currencySymbol;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + sym;
    }

    private static float sum(float[] a) {
        float s = 0;
        for (float v : a) s += v;
        return s;
    }

    private static float[] rgb(int r, int g, int b) {
        return new float[]{r / 255f, g / 255f, b / 255f};
    }

    private static String safe(String s) {
        if (s == null) return "-";
        // PDFBox Standard 14 fonts don't support many unicode glyphs (€, accents, …).
        // Keep output safe by normalizing to basic ASCII.
        String normalized = s.replace("\n", " ").replace("\r", " ");
        StringBuilder out = new StringBuilder(normalized.length());
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (c >= 0x20 && c <= 0x7E) {
                out.append(c);
            } else {
                out.append(' ');
            }
        }
        String result = out.toString().trim();
        return result.isEmpty() ? "-" : result;
    }

    private static String truncate(String s, int max) {
        if (s == null) return "-";
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 3)) + "...";
    }

    private static float writeLineSmall(PDPageContentStream cs, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(FONT, 10);
        cs.newLineAtOffset(x, y);
        cs.showText(safe(text));
        cs.endText();
        return y - 13;
    }

    // Helpers (keep PDF rendering robust even when data missing)
    private static String safeNameFromInvoice(String s) {
        return s == null || s.isBlank() ? "-" : safe(s);
    }

    private static String buildClientDisplayName(Invoice invoice) {
        if (invoice == null || invoice.getCustomer() == null) return null;
        var c = invoice.getCustomer();
        if (c.getCorporateName() != null && !c.getCorporateName().isBlank()) return c.getCorporateName();
        if (c.getName() != null && !c.getName().isBlank()) return c.getName();
        return c.getUsername();
    }
}

