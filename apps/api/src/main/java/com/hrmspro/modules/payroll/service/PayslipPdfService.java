package com.hrmspro.modules.payroll.service;

import com.hrmspro.modules.payroll.dto.PayslipDetailResponse;
import com.hrmspro.shared.exception.ApiException;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PayslipPdfService {

    private static final float MARGIN = 44f;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2);

    public byte[] generatePayslipPdf(PayslipDetailResponse d) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float y = PAGE_HEIGHT - MARGIN;

                // Header banner
                cs.setNonStrokingColor(new Color(23, 37, 84));
                cs.addRect(MARGIN, y - 54, CONTENT_WIDTH, 54);
                cs.fill();

                cs.setNonStrokingColor(Color.WHITE);
                drawText(cs, bold, 16, MARGIN + 14, y - 24, safe(d.companyDisplayName()) + " — Payslip");
                String monthName = Month.of(d.payrollMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
                drawText(cs, regular, 10, MARGIN + 14, y - 42,
                    "Pay Period: " + monthName + " " + d.payrollYear() + " (" + d.periodStart() + " to " + d.periodEnd() + ")");
                drawTextRight(cs, bold, 10, MARGIN + CONTENT_WIDTH - 14, y - 24, d.payslipNumber());
                drawTextRight(cs, regular, 9, MARGIN + CONTENT_WIDTH - 14, y - 42, "Status: " + d.status().name());

                y -= 72;
                cs.setNonStrokingColor(new Color(15, 23, 42));

                // Employee summary block
                cs.setStrokingColor(new Color(203, 213, 225));
                cs.addRect(MARGIN, y - 64, CONTENT_WIDTH, 64);
                cs.stroke();

                drawText(cs, bold, 10, MARGIN + 10, y - 16, "Employee: " + safe(d.employeeName()) + " (" + safe(d.employeeCode()) + ")");
                drawText(cs, regular, 9, MARGIN + 10, y - 32, "Department: " + safe(d.departmentName()) + "   |   Designation: " + safe(d.designation()));
                drawText(cs, regular, 9, MARGIN + 10, y - 48,
                    "Salary Structure: " + safe(d.salaryStructureName()) + "   |   Configured Monthly Gross: " + fmt(d.currencyCode(), d.monthlyGrossConfigured()));

                y -= 82;

                // Attendance & Leave Summary row
                cs.setNonStrokingColor(new Color(241, 245, 249));
                cs.addRect(MARGIN, y - 28, CONTENT_WIDTH, 28);
                cs.fill();
                cs.setNonStrokingColor(new Color(15, 23, 42));
                drawText(cs, regular, 8.5f, MARGIN + 10, y - 18,
                    String.format(Locale.ENGLISH,
                        "Payable: %s / %s days  |  Attended: %s  |  Paid Leave: %s  |  Unpaid Leave: %s  |  Absent: %s  |  LOP: %s",
                        d.payableDays(), d.totalDaysInBasis(), d.attendedDays(), d.paidLeaveDays(),
                        d.unpaidLeaveDays(), d.absentDays(), d.lopDays()));

                y -= 44;

                // Earnings section
                y = drawSectionTable(cs, bold, regular, y, "EARNINGS", d.currencyCode(), d.earnings());
                y -= 14;

                // Deductions section
                y = drawSectionTable(cs, bold, regular, y, "DEDUCTIONS", d.currencyCode(), d.deductions());

                if (d.adjustments() != null && !d.adjustments().isEmpty()) {
                    y -= 14;
                    y = drawSectionHeader(cs, bold, y, "MANUAL ADJUSTMENTS");
                    for (PayslipDetailResponse.AdjustmentLine adj : d.adjustments()) {
                        drawText(cs, regular, 9, MARGIN + 8, y,
                            adj.adjustmentType() + " - " + safe(adj.label()) + " (" + safe(adj.reason()) + ")");
                        drawTextRight(cs, regular, 9, MARGIN + CONTENT_WIDTH - 8, y, fmt(d.currencyCode(), adj.amount()));
                        y -= 15;
                    }
                }

                y -= 12;
                // Totals & Net Pay highlight box
                cs.setNonStrokingColor(new Color(239, 246, 255));
                cs.addRect(MARGIN, y - 54, CONTENT_WIDTH, 54);
                cs.fill();
                cs.setStrokingColor(new Color(59, 130, 246));
                cs.addRect(MARGIN, y - 54, CONTENT_WIDTH, 54);
                cs.stroke();

                cs.setNonStrokingColor(new Color(15, 23, 42));
                drawText(cs, bold, 10, MARGIN + 12, y - 18, "Gross Earnings: " + fmt(d.currencyCode(), d.grossEarnings()));
                drawText(cs, bold, 10, MARGIN + 220, y - 18, "Total Deductions: " + fmt(d.currencyCode(), d.totalDeductions()));
                drawText(cs, bold, 13, MARGIN + 12, y - 40, "NET PAY: " + fmt(d.currencyCode(), d.netPay()));

                y -= 72;

                if (d.employerContributionLines() != null && !d.employerContributionLines().isEmpty()) {
                    drawText(cs, bold, 9, MARGIN, y,
                        "Employer Contributions (not deducted from Net Pay): " + fmt(d.currencyCode(), d.employerContributions()));
                    y -= 14;
                    for (PayslipDetailResponse.Line line : d.employerContributionLines()) {
                        drawText(cs, regular, 8.5f, MARGIN + 10, y,
                            line.componentName() + " (" + line.componentCode() + "): " + fmt(d.currencyCode(), line.calculatedAmount()));
                        y -= 13;
                    }
                    y -= 8;
                }

                // Notes and statutory disclaimer
                cs.setNonStrokingColor(new Color(100, 116, 139));
                if (d.calculationNotes() != null && !d.calculationNotes().isBlank()) {
                    drawText(cs, regular, 7.5f, MARGIN, y, truncate("Notes: " + d.calculationNotes(), 105));
                    y -= 12;
                }
                drawText(cs, regular, 7.5f, MARGIN, Math.max(y, MARGIN + 12),
                    truncate(safe(d.statutoryDisclaimer()), 108));
            }

            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate payslip PDF document.");
        }
    }

    private float drawSectionTable(
        PDPageContentStream cs,
        PDType1Font bold,
        PDType1Font regular,
        float y,
        String title,
        String currency,
        java.util.List<PayslipDetailResponse.Line> lines
    ) throws IOException {
        y = drawSectionHeader(cs, bold, y, title);
        if (lines == null || lines.isEmpty()) {
            drawText(cs, regular, 9, MARGIN + 8, y, "None");
            return y - 15;
        }
        for (PayslipDetailResponse.Line line : lines) {
            String label = line.componentName() + " [" + line.componentCode() + "]" + (line.prorated() ? " (Prorated)" : "");
            drawText(cs, regular, 9, MARGIN + 8, y, label);
            drawTextRight(cs, regular, 9, MARGIN + CONTENT_WIDTH - 8, y, fmt(currency, line.calculatedAmount()));
            y -= 15;
        }
        return y;
    }

    private float drawSectionHeader(PDPageContentStream cs, PDType1Font bold, float y, String title) throws IOException {
        cs.setNonStrokingColor(new Color(226, 232, 240));
        cs.addRect(MARGIN, y - 16, CONTENT_WIDTH, 16);
        cs.fill();
        cs.setNonStrokingColor(new Color(15, 23, 42));
        drawText(cs, bold, 9, MARGIN + 8, y - 12, title);
        return y - 28;
    }

    private void drawText(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(sanitizeAscii(text));
        cs.endText();
    }

    private void drawTextRight(PDPageContentStream cs, PDType1Font font, float size, float rightX, float y, String text) throws IOException {
        String clean = sanitizeAscii(text);
        float textWidth = (font.getStringWidth(clean) / 1000f) * size;
        drawText(cs, font, size, rightX - textWidth, y, clean);
    }

    private String fmt(String currency, BigDecimal amount) {
        BigDecimal v = amount != null ? amount : BigDecimal.ZERO;
        return safe(currency) + " " + String.format(Locale.ENGLISH, "%,.2f", v);
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    private String sanitizeAscii(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (ch == '\u2014' || ch == '\u2013') {
                sb.append('-');
            } else if (ch == '\u20B9') {
                sb.append("INR ");
            } else if (ch >= 32 && ch <= 126) {
                sb.append(ch);
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }
}
