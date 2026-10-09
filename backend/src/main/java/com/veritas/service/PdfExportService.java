package com.veritas.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.veritas.entity.*;
import com.veritas.exception.BadRequestException;
import com.veritas.exception.ResourceNotFoundException;
import com.veritas.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfExportService {

    private final CaseRepository caseRepository;
    private final StatementRepository statementRepository;
    private final ContradictionRepository contradictionRepository;
    private final TimelineEventRepository timelineEventRepository;
    private final ConsistencyResultRepository consistencyResultRepository;
    private final UserRepository userRepository;
    private final ReportRepository reportRepository;
    private final AuditLogService auditLogService;

    public PdfExportService(CaseRepository caseRepository,
                            StatementRepository statementRepository,
                            ContradictionRepository contradictionRepository,
                            TimelineEventRepository timelineEventRepository,
                            ConsistencyResultRepository consistencyResultRepository,
                            UserRepository userRepository,
                            ReportRepository reportRepository,
                            AuditLogService auditLogService) {
        this.caseRepository = caseRepository;
        this.statementRepository = statementRepository;
        this.contradictionRepository = contradictionRepository;
        this.timelineEventRepository = timelineEventRepository;
        this.consistencyResultRepository = consistencyResultRepository;
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
        this.auditLogService = auditLogService;
    }

    public byte[] generateCasePdf(Long caseId) {
        return generateCasePdf(caseId, null, null, null, null);
    }

    public byte[] generateCasePdf(Long caseId, Long userId, String userEmail, String userFullName, HttpServletRequest request) {
        Case c = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found with id: " + caseId));

        List<Statement> statements = statementRepository.findByCaseIdOrderByCreatedAtAsc(caseId);
        List<Contradiction> contradictions = contradictionRepository.findByCaseIdOrderByConfidenceScoreDesc(caseId);
        List<TimelineEvent> timelineEvents = timelineEventRepository.findByCaseIdOrderByNormalizedTimeAscCreatedAtAsc(caseId);
        List<ConsistencyResult> consistencyResults = consistencyResultRepository.findByCaseId(caseId);

        if (statements.isEmpty()) {
            throw new BadRequestException("Could not export PDF report. Please ensure analysis has been run.");
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 40, 40);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            // Fonts setup with Unicode Nirmala fallback for Tamil support
            BaseFont baseFont = null;
            try {
                java.io.File fontFile = new java.io.File("C:\\Windows\\Fonts\\Nirmala.ttf");
                if (fontFile.exists()) {
                    baseFont = BaseFont.createFont("C:\\Windows\\Fonts\\Nirmala.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                }
            } catch (Exception ignored) {
            }

            Font brandFont;
            Font sectionFont;
            Font boldFont;
            Font normalFont;
            Font noteFont;

            if (baseFont != null) {
                brandFont = new Font(baseFont, 16, Font.BOLD, new Color(15, 23, 42));
                sectionFont = new Font(baseFont, 11, Font.BOLD, new Color(15, 23, 42));
                boldFont = new Font(baseFont, 9, Font.BOLD, new Color(30, 41, 59));
                normalFont = new Font(baseFont, 9, Font.NORMAL, new Color(51, 65, 85));
                noteFont = new Font(baseFont, 8, Font.ITALIC, new Color(100, 116, 139));
            } else {
                brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
                sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(15, 23, 42));
                boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(30, 41, 59));
                normalFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(51, 65, 85));
                noteFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, new Color(100, 116, 139));
            }

            // Header Banner
            Paragraph header = new Paragraph("VERITAS | DECISION SUPPORT CASE DOSSIER", brandFont);
            header.setAlignment(Element.ALIGN_LEFT);
            document.add(header);

            Paragraph subHeader = new Paragraph("Evidentiary Analysis, Timeline Reconstruction & Consistency Intelligence", noteFont);
            subHeader.setSpacingAfter(10);
            document.add(subHeader);

            // Responsible-Use Box
            PdfPTable noticeTable = new PdfPTable(1);
            noticeTable.setWidthPercentage(100);
            PdfPCell noticeCell = new PdfPCell(new Phrase("Statements flagged for human review. No conclusion is made about who is truthful. Veritas provides evidentiary decision support.", noteFont));
            noticeCell.setBackgroundColor(new Color(241, 245, 249));
            noticeCell.setBorderColor(new Color(203, 213, 225));
            noticeCell.setPadding(7);
            noticeTable.addCell(noticeCell);
            noticeTable.setSpacingAfter(12);
            document.add(noticeTable);

            // Case Metadata Table
            PdfPTable metaTable = new PdfPTable(4);
            metaTable.setWidthPercentage(100);
            metaTable.setWidths(new float[]{20, 30, 20, 30});

            addMetaCell(metaTable, "Case Number:", boldFont);
            addMetaCell(metaTable, c.getCaseNumber(), normalFont);
            addMetaCell(metaTable, "Incident Date:", boldFont);
            addMetaCell(metaTable, c.getIncidentDate() != null ? c.getIncidentDate().toString() : "Unspecified", normalFont);

            String leadName = "Investigator";
            if (c.getLeadInvestigatorId() != null) {
                leadName = userRepository.findById(c.getLeadInvestigatorId()).map(User::getFullName).orElse("Investigator");
            }

            addMetaCell(metaTable, "Case Title:", boldFont);
            addMetaCell(metaTable, c.getTitle(), normalFont);
            addMetaCell(metaTable, "Lead Investigator:", boldFont);
            addMetaCell(metaTable, toTitleCase(leadName), normalFont);

            metaTable.setSpacingAfter(12);
            document.add(metaTable);

            // Summary Metrics Table
            long contradictionCount = contradictions.stream().filter(k -> k.getClassification() == ContradictionType.CONTRADICTION).count();
            long supportingCount = contradictions.stream().filter(k -> k.getClassification() == ContradictionType.ENTAILMENT).count();

            PdfPTable metricsTable = new PdfPTable(3);
            metricsTable.setWidthPercentage(100);
            metricsTable.setWidths(new float[]{33, 33, 34});

            addMetricBox(metricsTable, "Recorded Testimonies", String.valueOf(statements.size()), new Color(241, 245, 249), new Color(15, 23, 42));
            addMetricBox(metricsTable, "Contradictions Flagged", String.valueOf(contradictionCount), new Color(254, 242, 242), new Color(220, 38, 38));
            addMetricBox(metricsTable, "Supporting Pairs", String.valueOf(supportingCount), new Color(236, 253, 245), new Color(22, 101, 52));
            metricsTable.setSpacingAfter(14);
            document.add(metricsTable);

            // SECTION 1: Recorded Testimonies
            Paragraph sHeading = new Paragraph("1. RECORDED TESTIMONIES", sectionFont);
            sHeading.setSpacingAfter(6);
            document.add(sHeading);

            if (statements.isEmpty()) {
                document.add(new Paragraph("No statements recorded for this case.", normalFont));
            } else {
                PdfPTable stmtTable = new PdfPTable(4);
                stmtTable.setWidthPercentage(100);
                stmtTable.setWidths(new float[]{20, 14, 16, 50});

                addTableHeader(stmtTable, "Speaker Name", boldFont);
                addTableHeader(stmtTable, "Role", boldFont);
                addTableHeader(stmtTable, "Record Time", boldFont);
                addTableHeader(stmtTable, "Testimony Statement", boldFont);

                for (Statement s : statements) {
                    String speakerDisplayName = toTitleCase(s.getSpeakerName());
                    addTableCell(stmtTable, speakerDisplayName, boldFont);
                    addTableCell(stmtTable, s.getRole() != null ? s.getRole().name() : "WITNESS", normalFont);
                    String timeLabel = (s.getStatementDate() != null ? s.getStatementDate().toString() : "") +
                            (s.getStatementTime() != null ? " " + s.getStatementTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "");
                    addTableCell(stmtTable, timeLabel, normalFont);

                    StringBuilder sb = new StringBuilder();
                    if (s.getLanguage() != null && !s.getLanguage().equalsIgnoreCase("en") && s.getTranslatedText() != null && !s.getTranslatedText().isBlank()) {
                        sb.append(s.getOriginalText())
                          .append("\n\n[English Neural Translation]: ")
                          .append(s.getTranslatedText());
                    } else {
                        sb.append(s.getOriginalText());
                    }
                    addTableCell(stmtTable, sb.toString(), normalFont);
                }
                stmtTable.setSpacingAfter(14);
                document.add(stmtTable);
            }

            // SECTION 2: Contradictions & Supporting Findings
            Paragraph cHeading = new Paragraph("2. EVIDENTIARY ANALYSIS: CONTRADICTIONS & SUPPORTING PAIRS", sectionFont);
            cHeading.setSpacingAfter(6);
            document.add(cHeading);

            if (contradictions.isEmpty()) {
                document.add(new Paragraph("No cross-statement contradictions or supporting pairs detected.", normalFont));
            } else {
                for (int i = 0; i < contradictions.size(); i++) {
                    Contradiction item = contradictions.get(i);
                    boolean isContra = item.getClassification() == ContradictionType.CONTRADICTION;

                    PdfPTable itemTable = new PdfPTable(1);
                    itemTable.setWidthPercentage(100);

                    Color bgCol = isContra ? new Color(254, 242, 242) : new Color(236, 253, 245);
                    Color borderCol = isContra ? new Color(252, 165, 165) : new Color(167, 243, 208);

                    String tag = (isContra ? "CONTRADICTION #" : "SUPPORTING PAIR #") + (i + 1) + " (" + Math.round(item.getConfidenceScore() * 100) + "% Confidence)";
                    PdfPCell cell = new PdfPCell();
                    cell.setBackgroundColor(bgCol);
                    cell.setBorderColor(borderCol);
                    cell.setPadding(7);

                    Paragraph pTag = new Paragraph(tag, boldFont);
                    cell.addElement(pTag);

                    Paragraph pExp = new Paragraph("Explanation: " + item.getExplanation(), boldFont);
                    pExp.setSpacingBefore(3);
                    cell.addElement(pExp);

                    Paragraph pClaims = new Paragraph("Claim A: \"" + item.getSourceSentence() + "\"\nClaim B: \"" + item.getTargetSentence() + "\"", normalFont);
                    pClaims.setSpacingBefore(3);
                    cell.addElement(pClaims);

                    itemTable.addCell(cell);
                    itemTable.setSpacingAfter(6);
                    document.add(itemTable);
                }
            }

            // SECTION 3: Reconstructed Chronological Timeline
            Paragraph tHeading = new Paragraph("3. RECONSTRUCTED CHRONOLOGICAL TIMELINE", sectionFont);
            tHeading.setSpacingBefore(8);
            tHeading.setSpacingAfter(6);
            document.add(tHeading);

            if (timelineEvents.isEmpty()) {
                document.add(new Paragraph("No timeline events extracted.", normalFont));
            } else {
                PdfPTable tTable = new PdfPTable(4);
                tTable.setWidthPercentage(100);
                tTable.setWidths(new float[]{18, 20, 20, 42});

                addTableHeader(tTable, "Time", boldFont);
                addTableHeader(tTable, "Speaker Name", boldFont);
                addTableHeader(tTable, "Location", boldFont);
                addTableHeader(tTable, "Event Claim", boldFont);

                for (TimelineEvent te : timelineEvents) {
                    String timeDisplay = te.getEventTime() != null ? te.getEventTime() : "Time Unspecified";
                    if (te.getIsTimeUnclear() != null && te.getIsTimeUnclear()) {
                        timeDisplay += " (Warning: Time Unclear)";
                    }
                    addTableCell(tTable, timeDisplay, normalFont);
                    addTableCell(tTable, toTitleCase(te.getSpeakerName()), boldFont);
                    addTableCell(tTable, te.getLocation(), normalFont);
                    boolean hasConflict = te.getHasConflict() != null && te.getHasConflict();
                    addTableCell(tTable, te.getDescription() + (hasConflict ? " [CONFLICT]" : ""), normalFont);
                }
                tTable.setSpacingAfter(14);
                document.add(tTable);
            }

            // SECTION 4: Longitudinal Witness Consistency Analysis
            Paragraph csHeading = new Paragraph("4. LONGITUDINAL WITNESS CONSISTENCY ANALYSIS", sectionFont);
            csHeading.setSpacingBefore(8);
            csHeading.setSpacingAfter(6);
            document.add(csHeading);

            if (consistencyResults.isEmpty()) {
                document.add(new Paragraph("No multi-statement witnesses recorded for consistency scoring in this case.", normalFont));
            } else {
                for (ConsistencyResult cr : consistencyResults) {
                    PdfPTable csTable = new PdfPTable(1);
                    csTable.setWidthPercentage(100);
                    PdfPCell cell = new PdfPCell();
                    cell.setBackgroundColor(new Color(248, 250, 252));
                    cell.setBorderColor(new Color(203, 213, 225));
                    cell.setPadding(8);

                    double score = cr.getConsistencyScore() != null ? cr.getConsistencyScore() : 100.0;
                    String statusLabel = score >= 85 ? "HIGH CONSISTENCY" : (score >= 60 ? "MODERATE CONSISTENCY" : "LOW CONSISTENCY / MATERIAL REVISIONS");
                    Paragraph pHead = new Paragraph("Witness: " + toTitleCase(cr.getSpeakerName()) + " | Consistency Score: " + Math.round(score) + "% (" + statusLabel + ")", boldFont);
                    cell.addElement(pHead);

                    Paragraph pSum = new Paragraph("Testimonies Evaluated: " + (cr.getStatementCount() != null ? cr.getStatementCount() : 2) + " statements cross-analyzed for narrative continuity.", normalFont);
                    pSum.setSpacingBefore(3);
                    cell.addElement(pSum);

                    List<String> changedDetails = parseJsonList(cr.getChangedDetailsJson());
                    if (!changedDetails.isEmpty()) {
                        Paragraph pCh = new Paragraph("Changed / Shifted Details:", boldFont);
                        pCh.setSpacingBefore(4);
                        cell.addElement(pCh);
                        for (String ch : changedDetails) {
                            cell.addElement(new Paragraph("  • " + ch, normalFont));
                        }
                    }

                    List<String> newFacts = parseJsonList(cr.getNewFactsJson());
                    if (!newFacts.isEmpty()) {
                        Paragraph pNf = new Paragraph("Newly Introduced Facts:", boldFont);
                        pNf.setSpacingBefore(4);
                        cell.addElement(pNf);
                        for (String nf : newFacts) {
                            cell.addElement(new Paragraph("  • " + nf, normalFont));
                        }
                    }

                    List<String> omittedFacts = parseJsonList(cr.getOmittedFactsJson());
                    if (!omittedFacts.isEmpty()) {
                        Paragraph pOf = new Paragraph("Omitted Initial Observations:", boldFont);
                        pOf.setSpacingBefore(4);
                        cell.addElement(pOf);
                        for (String of : omittedFacts) {
                            cell.addElement(new Paragraph("  • " + of, normalFont));
                        }
                    }

                    csTable.addCell(cell);
                    csTable.setSpacingAfter(8);
                    document.add(csTable);
                }
            }

            // SECTION 5: Responsible-Use Disclaimer & Formal Evidentiary Sign-Off
            Paragraph soHeading = new Paragraph("5. RESPONSIBLE-USE NOTE & EVIDENTIARY SIGN-OFF", sectionFont);
            soHeading.setSpacingBefore(10);
            soHeading.setSpacingAfter(6);
            document.add(soHeading);

            PdfPTable discTable = new PdfPTable(1);
            discTable.setWidthPercentage(100);
            PdfPCell discCell = new PdfPCell(new Phrase("DISCLAIMER & RESPONSIBLE USE: This dossier was compiled with Veritas AI decision support. Algorithmic outputs are non-determinative and designed strictly to assist certified human investigators in flagging discrepancies and corroborating facts. Final evidentiary credibility and legal disposition remain the sole responsibility of the investigating officers.", noteFont));
            discCell.setBackgroundColor(new Color(241, 245, 249));
            discCell.setBorderColor(new Color(203, 213, 225));
            discCell.setPadding(6);
            discTable.addCell(discCell);
            discTable.setSpacingAfter(10);
            document.add(discTable);

            PdfPTable signTable = new PdfPTable(2);
            signTable.setWidthPercentage(100);
            signTable.setWidths(new float[]{50, 50});

            PdfPCell leadCell = new PdfPCell();
            leadCell.setBorderColor(new Color(203, 213, 225));
            leadCell.setPadding(8);
            leadCell.addElement(new Paragraph("LEAD INVESTIGATING OFFICER", boldFont));
            leadCell.addElement(new Paragraph("Name: " + toTitleCase(leadName), normalFont));
            leadCell.addElement(new Paragraph("Badge / ID: ______________________", normalFont));
            leadCell.addElement(new Paragraph("Signature: ______________________", normalFont));
            leadCell.addElement(new Paragraph("Date: ___________________________", normalFont));
            signTable.addCell(leadCell);

            PdfPCell supCell = new PdfPCell();
            supCell.setBorderColor(new Color(203, 213, 225));
            supCell.setPadding(8);
            supCell.addElement(new Paragraph("REVIEWING SUPERVISORY OFFICER", boldFont));
            supCell.addElement(new Paragraph("Name: ___________________________", normalFont));
            supCell.addElement(new Paragraph("Rank / Unit: _____________________", normalFont));
            supCell.addElement(new Paragraph("Signature: ______________________", normalFont));
            supCell.addElement(new Paragraph("Date: ___________________________", normalFont));
            signTable.addCell(supCell);

            signTable.setSpacingAfter(10);
            document.add(signTable);

            document.close();
        } catch (DocumentException e) {
            throw new RuntimeException("Failed to generate case PDF dossier", e);
        }

        byte[] pdfBytes = baos.toByteArray();

        // Save generated report metadata
        try {
            String reportTitle = "Investigative Dossier - " + c.getTitle();
            String fileName = "case_" + caseId + "_dossier.pdf";
            Report report = new Report(
                    caseId,
                    reportTitle,
                    fileName,
                    "in-memory-download",
                    (long) pdfBytes.length,
                    userId,
                    userFullName != null ? userFullName : "Investigator"
            );
            reportRepository.save(report);

            if (auditLogService != null && userEmail != null) {
                auditLogService.log(userId, userEmail, "REPORT_DOWNLOADED",
                        "Generated and downloaded PDF dossier for case #" + c.getCaseNumber(), request);
            }
        } catch (Exception e) {
            // Non-critical persistence failure should not block PDF output
        }

        return pdfBytes;
    }

    public static String toTitleCase(String str) {
        if (str == null || str.isBlank()) return "";
        String[] words = str.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0)));
                if (w.length() > 1) {
                    sb.append(w.substring(1).toLowerCase());
                }
                if (i < words.length - 1) sb.append(" ");
            }
        }
        return sb.toString();
    }

    private void addMetaCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(3);
        table.addCell(cell);
    }

    private void addTableHeader(PdfPTable table, String header, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(header, font));
        cell.setBackgroundColor(new Color(241, 245, 249));
        cell.setBorderColor(new Color(226, 232, 240));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setBorderColor(new Color(241, 245, 249));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addMetricBox(PdfPTable table, String title, String val, Color bg, Color textCol) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bg);
        cell.setBorderColor(new Color(226, 232, 240));
        cell.setPadding(8);
        Paragraph p1 = new Paragraph(title, FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(100, 116, 139)));
        Paragraph p2 = new Paragraph(val, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, textCol));
        cell.addElement(p1);
        cell.addElement(p2);
        table.addCell(cell);
    }

    private static final com.fasterxml.jackson.databind.ObjectMapper OBJECT_MAPPER = new com.fasterxml.jackson.databind.ObjectMapper();

    private List<String> parseJsonList(String json) {
        if (json == null || json.isBlank() || json.trim().equals("[]")) {
            return List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
