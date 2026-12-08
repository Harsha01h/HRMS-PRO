package com.hrmspro.modules.recruitment.service;

import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.shared.exception.ApiException;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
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
public class OfferLetterPdfService {

    private static final float MARGIN = 48f;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2);

    private final RecruitmentProperties properties;

    public OfferLetterPdfService(RecruitmentProperties properties) {
        this.properties = properties;
    }

    public byte[] generateOfferPdf(JobOffer offer) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            String candidateName = offer.getJobApplication().getCandidate().getFirstName()
                + " " + offer.getJobApplication().getCandidate().getLastName();
            String jobTitle = offer.getJobApplication().getJobOpening().getJobTitle();
            String deptName = offer.getDepartment().getDepartmentName();
            String company = properties.getCompanyDisplayName();

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float y = PAGE_HEIGHT - MARGIN;

                cs.setNonStrokingColor(new Color(23, 37, 84));
                cs.addRect(MARGIN, y - 56, CONTENT_WIDTH, 56);
                cs.fill();

                cs.setNonStrokingColor(Color.WHITE);
                drawText(cs, bold, 16, MARGIN + 14, y - 24, company + " - Employment Offer Letter");
                drawText(cs, regular, 10, MARGIN + 14, y - 42,
                    "Offer Ref: " + offer.getOfferNumber() + " (Rev " + offer.getRevisionNumber() + ")  |  Status: " + offer.getStatus().name());

                y -= 78;
                cs.setNonStrokingColor(new Color(15, 23, 42));

                drawText(cs, bold, 11, MARGIN, y, "Candidate: " + candidateName);
                y -= 18;
                drawText(cs, regular, 10, MARGIN, y,
                    "Email: " + safe(offer.getJobApplication().getCandidate().getEmail()));
                y -= 24;

                drawText(cs, regular, 10, MARGIN, y,
                    "We are pleased to extend this formal offer of employment for the position of " + offer.getDesignation() + " (" + jobTitle + ").");
                y -= 26;

                cs.setStrokingColor(new Color(203, 213, 225));
                cs.addRect(MARGIN, y - 116, CONTENT_WIDTH, 116);
                cs.stroke();

                float boxY = y - 18;
                drawRow(cs, bold, regular, boxY, "Department", deptName);
                boxY -= 18;
                drawRow(cs, bold, regular, boxY, "Employment Type", offer.getEmploymentType().name());
                boxY -= 18;
                drawRow(cs, bold, regular, boxY, "Proposed Joining Date", offer.getProposedJoiningDate().format(DateTimeFormatter.ISO_LOCAL_DATE));
                boxY -= 18;
                drawRow(cs, bold, regular, boxY, "Offer Valid Until", offer.getOfferExpiryDate().format(DateTimeFormatter.ISO_LOCAL_DATE));
                boxY -= 18;
                drawRow(cs, bold, regular, boxY, "Annual CTC", fmt(offer.getCurrency(), offer.getOfferedAnnualCtc()));
                boxY -= 18;
                drawRow(cs, bold, regular, boxY, "Monthly Gross Compensation", fmt(offer.getCurrency(), offer.getOfferedMonthlyGross()));

                y -= 138;

                drawText(cs, bold, 10, MARGIN, y, "Configured Terms & Conditions");
                y -= 16;

                String terms = safe(offer.getTerms()).isBlank()
                    ? "Employment is subject to verification of credentials and organizational policies configured at joining."
                    : safe(offer.getTerms());
                for (String line : wrapText(terms, 92)) {
                    if (y < MARGIN + 90) {
                        break;
                    }
                    drawText(cs, regular, 9.5f, MARGIN, y, line);
                    y -= 14;
                }

                y -= 18;
                cs.setNonStrokingColor(new Color(241, 245, 249));
                cs.addRect(MARGIN, y - 48, CONTENT_WIDTH, 48);
                cs.fill();
                cs.setNonStrokingColor(new Color(15, 23, 42));

                String signatory = offer.getApprovedBy() != null
                    ? (offer.getApprovedBy().getFirstName() + " " + offer.getApprovedBy().getLastName()).trim()
                        + " (" + offer.getApprovedBy().getEmail() + ")"
                    : "Pending Authorized Signatory Approval";
                drawText(cs, bold, 9.5f, MARGIN + 10, y - 18, "Authorized Approver: " + signatory);
                drawText(cs, regular, 8.5f, MARGIN + 10, y - 34,
                    "Note: Any acceptance recorded manually in HRMS Pro reflects HR audit confirmation and not an external digital e-signature.");
            }

            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate offer letter PDF.");
        }
    }

    private void drawRow(PDPageContentStream cs, PDType1Font bold, PDType1Font regular, float y, String label, String value)
        throws IOException {
        drawText(cs, bold, 9.5f, MARGIN + 12, y, label + ":");
        drawText(cs, regular, 9.5f, MARGIN + 190, y, value);
    }

    private void drawText(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String text)
        throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(sanitizeAscii(text));
        cs.endText();
    }

    private List<String> wrapText(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\\r?\\n")) {
            String remaining = paragraph.trim();
            while (remaining.length() > maxChars) {
                int split = remaining.lastIndexOf(' ', maxChars);
                if (split <= 0) {
                    split = maxChars;
                }
                lines.add(remaining.substring(0, split));
                remaining = remaining.substring(split).trim();
            }
            if (!remaining.isEmpty()) {
                lines.add(remaining);
            }
        }
        return lines;
    }

    private String fmt(String currency, BigDecimal amount) {
        return safe(currency) + " " + String.format(Locale.ENGLISH, "%,.2f", amount != null ? amount : BigDecimal.ZERO);
    }

    private String safe(String s) {
        return s == null ? "" : s;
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
