package com.vulnera.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vulnera.backend.dto.ReportDto;
import com.vulnera.backend.entity.Finding;
import com.vulnera.backend.entity.ScanRun;
import com.vulnera.backend.repository.FindingRepository;
import com.vulnera.backend.repository.ScanRunRepository;
import com.vulnera.backend.service.ReportGeneratorService;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

@Service
public class ReportGeneratorServiceImpl implements ReportGeneratorService {
    private static final Logger log = LoggerFactory.getLogger(ReportGeneratorServiceImpl.class);

    private final ScanRunRepository scanRunRepository;
    private final FindingRepository findingRepository;
    private final ObjectMapper objectMapper;

    public ReportGeneratorServiceImpl(
            ScanRunRepository scanRunRepository,
            FindingRepository findingRepository,
            ObjectMapper objectMapper) {
        this.scanRunRepository = scanRunRepository;
        this.findingRepository = findingRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public ReportDto compileReportData(UUID scanId) {
        log.info("Compiling report data metrics for Scan ID: {}", scanId);
        
        ScanRun scan = scanRunRepository.findById(scanId)
                .orElseThrow(() -> new com.vulnera.backend.exception.ResourceNotFoundException("Scan run not found: " + scanId));

        List<Finding> findings = findingRepository.findByScanRunId(scanId);

        ReportDto report = new ReportDto();
        report.setScanId(scanId.toString());
        report.setProjectName(scan.getProject() != null ? scan.getProject().getName() : "Standalone Scan Directory");
        
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        report.setScanDate(scan.getCreatedAt() != null ? scan.getCreatedAt().format(formatter) : "N/A");

        int critical = 0;
        int high = 0;
        int medium = 0;
        int low = 0;

        Map<String, Integer> owaspCounts = new LinkedHashMap<>();
        Map<String, Integer> cweCounts = new LinkedHashMap<>();
        List<String> recommendations = new ArrayList<>();

        for (Finding f : findings) {
            String severity = f.getSeverity().toUpperCase();
            if ("CRITICAL".equals(severity)) critical++;
            else if ("HIGH".equals(severity)) high++;
            else if ("MEDIUM".equals(severity)) medium++;
            else low++;

            // Map rule details
            String owasp = getOwaspCategory(f.getRuleId());
            String cwe = getCweCode(f.getRuleId());

            owaspCounts.put(owasp, owaspCounts.getOrDefault(owasp, 0) + 1);
            cweCounts.put(cwe, cweCounts.getOrDefault(cwe, 0) + 1);

            String rec = getRemediationRecommendation(f.getRuleId());
            if (rec != null && !recommendations.contains(rec)) {
                recommendations.add(rec);
            }
        }

        report.setCriticalCount(critical);
        report.setHighCount(high);
        report.setMediumCount(medium);
        report.setLowCount(low);

        double rawScore = (critical * 10) + (high * 5) + (medium * 2) + (low * 0.5);
        double riskScore = Math.min(100.0, rawScore);
        report.setRiskScore(Math.round(riskScore * 10.0) / 10.0);

        report.setOwaspCounts(owaspCounts);
        report.setCweCounts(cweCounts);
        report.setFindingsList(findings);
        
        if (recommendations.isEmpty()) {
            recommendations.add("Keep your dependencies up to date and perform static code scans regularly.");
        }
        report.setRecommendations(recommendations);

        // Comparison with previous scan run
        if (scan.getProject() != null) {
            List<ScanRun> scans = scanRunRepository.findByProjectIdOrderByCreatedAtDesc(scan.getProject().getId());
            int currentIndex = -1;
            for (int i = 0; i < scans.size(); i++) {
                if (scans.get(i).getId().equals(scanId)) {
                    currentIndex = i;
                    break;
                }
            }
            if (currentIndex != -1 && currentIndex + 1 < scans.size()) {
                ScanRun prevScan = scans.get(currentIndex + 1);
                report.setHasPreviousScan(true);
                
                int prevFindingsCount = prevScan.getTotalFindings();
                report.setFindingsCountDiff(findings.size() - prevFindingsCount);

                List<Finding> prevFindings = findingRepository.findByScanRunId(prevScan.getId());
                int prevCrit = 0, prevHi = 0, prevMed = 0, prevLo = 0;
                for (Finding pf : prevFindings) {
                    String sev = pf.getSeverity().toUpperCase();
                    if ("CRITICAL".equals(sev)) prevCrit++;
                    else if ("HIGH".equals(sev)) prevHi++;
                    else if ("MEDIUM".equals(sev)) prevMed++;
                    else prevLo++;
                }
                double prevRawScore = (prevCrit * 10) + (prevHi * 5) + (prevMed * 2) + (prevLo * 0.5);
                double prevRiskScore = Math.min(100.0, prevRawScore);
                report.setRiskScoreDiff(Math.round((riskScore - prevRiskScore) * 10.0) / 10.0);
            }
        }

        return report;
    }

    @Override
    public byte[] generatePdfReport(ReportDto report) {
        log.info("Generating PDF report for Scan ID: {}", report.getScanId());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 54, 36);
        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override
                public void onEndPage(PdfWriter writer, Document document) {
                    PdfContentByte cb = writer.getDirectContent();
                    cb.saveState();
                    cb.beginText();
                    cb.setFontAndSize(FontFactory.getFont(FontFactory.HELVETICA).getBaseFont(), 8);
                    cb.setColorFill(Color.GRAY);
                    
                    cb.showTextAligned(PdfContentByte.ALIGN_LEFT, "Vulnera SAST Report - " + report.getProjectName(), document.left(), document.top() + 10, 0);
                    cb.showTextAligned(PdfContentByte.ALIGN_RIGHT, "Page " + writer.getPageNumber(), document.right(), document.bottom() - 15, 0);
                    cb.endText();
                    cb.restoreState();
                }
            });
            
            document.open();
            
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, Color.DARK_GRAY);
            Paragraph title = new Paragraph("VULNERA SAST SECURITY REPORT", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);
            
            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(20);
            
            metaTable.addCell(createMetaCell("Project Name:", report.getProjectName()));
            metaTable.addCell(createMetaCell("Scan Date:", report.getScanDate()));
            metaTable.addCell(createMetaCell("Scan Run ID:", report.getScanId()));
            metaTable.addCell(createMetaCell("Risk Score:", String.valueOf(report.getRiskScore()) + " / 100"));
            
            document.add(metaTable);
            
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new Color(0, 120, 212));
            Paragraph execTitle = new Paragraph("1. Executive Summary", sectionFont);
            execTitle.setSpacingAfter(10);
            document.add(execTitle);
            
            String summaryText = String.format(
                "A static application security testing (SAST) scan was performed on the %s codebase. " +
                "The analysis identified a total of %d vulnerability findings. " +
                "The calculated risk score of this scan is %.1f out of 100. " +
                "Review the breakdown below for severity counts and OWASP/CWE category allocations.",
                report.getProjectName(), report.getFindingsList().size(), report.getRiskScore()
            );
            Paragraph execPara = new Paragraph(summaryText, FontFactory.getFont(FontFactory.HELVETICA, 10));
            execPara.setSpacingAfter(15);
            document.add(execPara);
            
            if (report.isHasPreviousScan()) {
                Paragraph compTitle = new Paragraph("Security Progress Analysis", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.DARK_GRAY));
                compTitle.setSpacingAfter(5);
                document.add(compTitle);
                
                String diffText = String.format(
                    "Compared to the previous scan:\n" +
                    "• Findings count delta: %s%d findings\n" +
                    "• Risk score delta: %s%.1f pts",
                    report.getFindingsCountDiff() > 0 ? "+" : "", report.getFindingsCountDiff(),
                    report.getRiskScoreDiff() > 0 ? "+" : "", report.getRiskScoreDiff()
                );
                Paragraph compPara = new Paragraph(diffText, FontFactory.getFont(FontFactory.HELVETICA, 10));
                compPara.setSpacingAfter(15);
                document.add(compPara);
            }
            
            Paragraph sevTitle = new Paragraph("2. Severity Distribution", sectionFont);
            sevTitle.setSpacingAfter(10);
            document.add(sevTitle);
            
            PdfPTable distTable = new PdfPTable(4);
            distTable.setWidthPercentage(100);
            distTable.setSpacingAfter(20);
            
            distTable.addCell(createSeverityCell("CRITICAL", report.getCriticalCount(), new Color(220, 38, 38)));
            distTable.addCell(createSeverityCell("HIGH", report.getHighCount(), new Color(244, 63, 94)));
            distTable.addCell(createSeverityCell("MEDIUM", report.getMediumCount(), new Color(245, 158, 11)));
            distTable.addCell(createSeverityCell("LOW", report.getLowCount(), new Color(59, 130, 246)));
            
            document.add(distTable);

            Paragraph mapTitle = new Paragraph("3. OWASP & CWE Classification", sectionFont);
            mapTitle.setSpacingAfter(10);
            document.add(mapTitle);

            PdfPTable mappingTable = new PdfPTable(2);
            mappingTable.setWidthPercentage(100);
            mappingTable.setSpacingAfter(20);

            PdfPCell owaspCell = new PdfPCell();
            owaspCell.setBorder(Rectangle.NO_BORDER);
            Paragraph oHead = new Paragraph("OWASP Top 10 Mapping", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10));
            oHead.setSpacingAfter(8);
            owaspCell.addElement(oHead);
            for (Map.Entry<String, Integer> entry : report.getOwaspCounts().entrySet()) {
                Paragraph p = new Paragraph("• " + entry.getKey() + ": " + entry.getValue(), FontFactory.getFont(FontFactory.HELVETICA, 9));
                owaspCell.addElement(p);
            }
            mappingTable.addCell(owaspCell);

            PdfPCell cweCell = new PdfPCell();
            cweCell.setBorder(Rectangle.NO_BORDER);
            Paragraph cHead = new Paragraph("CWE Mappings List", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10));
            cHead.setSpacingAfter(8);
            cweCell.addElement(cHead);
            for (Map.Entry<String, Integer> entry : report.getCweCounts().entrySet()) {
                Paragraph p = new Paragraph("• " + entry.getKey() + ": " + entry.getValue(), FontFactory.getFont(FontFactory.HELVETICA, 9));
                cweCell.addElement(p);
            }
            mappingTable.addCell(cweCell);

            document.add(mappingTable);
            
            Paragraph recTitle = new Paragraph("4. Security Recommendations", sectionFont);
            recTitle.setSpacingAfter(10);
            document.add(recTitle);
            
            for (String rec : report.getRecommendations()) {
                Paragraph p = new Paragraph("• " + rec, FontFactory.getFont(FontFactory.HELVETICA, 9));
                p.setSpacingAfter(5);
                document.add(p);
            }
            
            document.newPage();
            
            Paragraph detailsTitle = new Paragraph("5. Detailed Findings & Affected Files", sectionFont);
            detailsTitle.setSpacingAfter(15);
            document.add(detailsTitle);
            
            PdfPTable findingsTable = new PdfPTable(new float[]{3f, 4f, 1.5f, 1.5f});
            findingsTable.setWidthPercentage(100);
            findingsTable.setSpacingAfter(20);
            
            findingsTable.addCell(createTableHeader("Rule ID"));
            findingsTable.addCell(createTableHeader("Description"));
            findingsTable.addCell(createTableHeader("Severity"));
            findingsTable.addCell(createTableHeader("File / Line"));
            
            for (Finding f : report.getFindingsList()) {
                String rawPath = f.getFilePath();
                String fileName = rawPath.contains("/") ? rawPath.substring(rawPath.lastIndexOf('/') + 1) : rawPath;
                if (fileName.contains("\\")) {
                    fileName = fileName.substring(fileName.lastIndexOf('\\') + 1);
                }
                findingsTable.addCell(createTableCell(f.getRuleId()));
                findingsTable.addCell(createTableCell(f.getMessage()));
                findingsTable.addCell(createTableCell(f.getSeverity()));
                findingsTable.addCell(createTableCell(fileName + ":" + f.getStartLine()));
            }
            
            document.add(findingsTable);
            
        } catch (Exception e) {
            log.error("Failed to build PDF report", e);
        } finally {
            document.close();
        }
        return out.toByteArray();
    }

    @Override
    public byte[] generateHtmlReport(ReportDto report) {
        log.info("Generating HTML report for Scan ID: {}", report.getScanId());
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("  <meta charset=\"UTF-8\">\n");
        html.append("  <title>Vulnera Security Scan Report - ").append(report.getProjectName()).append("</title>\n");
        html.append("  <style>\n");
        html.append("    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #fafafa; color: #333; margin: 0; padding: 40px; }\n");
        html.append("    .container { max-width: 900px; margin: 0 auto; background: #fff; border: 1px solid #e1e4e6; border-radius: 8px; padding: 40px; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }\n");
        html.append("    h1 { color: #1e1e1e; font-size: 28px; margin-top: 0; text-align: center; border-bottom: 2px solid #0078d4; padding-bottom: 15px; }\n");
        html.append("    .meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 15px; margin: 30px 0; background: #f8f9fa; border: 1px solid #e9ecef; padding: 20px; border-radius: 6px; }\n");
        html.append("    .meta-item { font-size: 14px; }\n");
        html.append("    .meta-label { font-weight: bold; color: #5a5a5a; }\n");
        html.append("    .section-title { font-size: 18px; color: #0078d4; border-bottom: 1px solid #eaeaea; padding-bottom: 8px; margin-top: 40px; margin-bottom: 15px; }\n");
        html.append("    .summary-text { font-size: 14px; line-height: 1.6; color: #4a4a4a; }\n");
        html.append("    .progress-box { background: #f0f8ff; border-left: 4px solid #0078d4; padding: 15px; border-radius: 4px; margin: 20px 0; font-size: 14px; }\n");
        html.append("    .dist-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 15px; margin: 20px 0; }\n");
        html.append("    .dist-card { text-align: center; padding: 15px; border: 1px solid #e9ecef; border-radius: 6px; background: #fff; }\n");
        html.append("    .dist-num { font-size: 24px; font-weight: bold; color: #1e1e1e; margin-top: 5px; }\n");
        html.append("    .critical { border-top: 4px solid #dc2626; color: #dc2626; }\n");
        html.append("    .high { border-top: 4px solid #f43f5e; color: #f43f5e; }\n");
        html.append("    .medium { border-top: 4px solid #f59e0b; color: #f59e0b; }\n");
        html.append("    .low { border-top: 4px solid #3b82f6; color: #3b82f6; }\n");
        html.append("    .list-item { font-size: 14px; margin: 8px 0; color: #4a4a4a; }\n");
        html.append("    table { width: 100%; border-collapse: collapse; margin-top: 20px; font-size: 13px; }\n");
        html.append("    th { background: #0078d4; color: #fff; text-align: left; padding: 10px; font-weight: 600; }\n");
        html.append("    td { padding: 10px; border-bottom: 1px solid #eaeaea; color: #4a4a4a; }\n");
        html.append("    tr:hover { background: #f8f9fa; }\n");
        html.append("  </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");
        html.append("  <div class=\"container\">\n");
        html.append("    <h1>Vulnera Security Scan Report</h1>\n");
        html.append("    <div class=\"meta-grid\">\n");
        html.append("      <div class=\"meta-item\"><span class=\"meta-label\">Project Name:</span> ").append(report.getProjectName()).append("</div>\n");
        html.append("      <div class=\"meta-item\"><span class=\"meta-label\">Scan Date:</span> ").append(report.getScanDate()).append("</div>\n");
        html.append("      <div class=\"meta-item\"><span class=\"meta-label\">Scan Run ID:</span> ").append(report.getScanId()).append("</div>\n");
        html.append("      <div class=\"meta-item\"><span class=\"meta-label\">Risk Score:</span> ").append(report.getRiskScore()).append(" / 100</div>\n");
        html.append("    </div>\n");
        
        html.append("    <div class=\"section-title\">1. Executive Summary</div>\n");
        html.append("    <div class=\"summary-text\">\n");
        html.append("      A static application security testing (SAST) scan was performed on the <strong>").append(report.getProjectName()).append("</strong> codebase. ");
        html.append("The analysis identified a total of <strong>").append(report.getFindingsList().size()).append("</strong> vulnerability findings. ");
        html.append("The calculated risk score of this scan is <strong>").append(report.getRiskScore()).append("</strong> out of 100.\n");
        html.append("    </div>\n");
        
        if (report.isHasPreviousScan()) {
            html.append("    <div class=\"progress-box\">\n");
            html.append("      <strong>Security Progress Summary</strong><br/>\n");
            html.append("      • Total findings delta: ").append(report.getFindingsCountDiff() > 0 ? "+" : "").append(report.getFindingsCountDiff()).append(" findings<br/>\n");
            html.append("      • Risk score delta: ").append(report.getRiskScoreDiff() > 0 ? "+" : "").append(report.getRiskScoreDiff()).append(" pts\n");
            html.append("    </div>\n");
        }
        
        html.append("    <div class=\"section-title\">2. Severity Distribution</div>\n");
        html.append("    <div class=\"dist-grid\">\n");
        html.append("      <div class=\"dist-card critical\">Critical<div class=\"dist-num\">").append(report.getCriticalCount()).append("</div></div>\n");
        html.append("      <div class=\"dist-card high\">High<div class=\"dist-num\">").append(report.getHighCount()).append("</div></div>\n");
        html.append("      <div class=\"dist-card medium\">Medium<div class=\"dist-num\">").append(report.getMediumCount()).append("</div></div>\n");
        html.append("      <div class=\"dist-card low\">Low<div class=\"dist-num\">").append(report.getLowCount()).append("</div></div>\n");
        html.append("    </div>\n");
        
        html.append("    <div class=\"section-title\">3. OWASP & CWE Classification</div>\n");
        html.append("    <div style=\"display: grid; grid-template-columns: 1fr 1fr; gap: 20px;\">\n");
        html.append("      <div>\n");
        html.append("        <strong style=\"font-size: 14px;\">OWASP Mapping</strong><br/>\n");
        for (Map.Entry<String, Integer> entry : report.getOwaspCounts().entrySet()) {
            html.append("        <div class=\"list-item\">• ").append(entry.getKey()).append(": ").append(entry.getValue()).append("</div>\n");
        }
        html.append("      </div>\n");
        html.append("      <div>\n");
        html.append("        <strong style=\"font-size: 14px;\">CWE Mappings</strong><br/>\n");
        for (Map.Entry<String, Integer> entry : report.getCweCounts().entrySet()) {
            html.append("        <div class=\"list-item\">• ").append(entry.getKey()).append(": ").append(entry.getValue()).append("</div>\n");
        }
        html.append("      </div>\n");
        html.append("    </div>\n");
        
        html.append("    <div class=\"section-title\">4. Security Recommendations</div>\n");
        for (String rec : report.getRecommendations()) {
            html.append("    <div class=\"list-item\">• ").append(rec).append("</div>\n");
        }
        
        html.append("    <div class=\"section-title\">5. Detailed Findings & Affected Files</div>\n");
        html.append("    <table>\n");
        html.append("      <thead>\n");
        html.append("        <tr>\n");
        html.append("          <th>Rule ID</th>\n");
        html.append("          <th>Description</th>\n");
        html.append("          <th>Severity</th>\n");
        html.append("          <th>File / Line</th>\n");
        html.append("        </tr>\n");
        html.append("      </thead>\n");
        html.append("      <tbody>\n");
        for (Finding f : report.getFindingsList()) {
            String rawPath = f.getFilePath();
            String fileName = rawPath.contains("/") ? rawPath.substring(rawPath.lastIndexOf('/') + 1) : rawPath;
            if (fileName.contains("\\")) {
                fileName = fileName.substring(fileName.lastIndexOf('\\') + 1);
            }
            html.append("        <tr>\n");
            html.append("          <td style=\"font-family: monospace; font-weight: bold;\">").append(f.getRuleId()).append("</td>\n");
            html.append("          <td>").append(f.getMessage()).append("</td>\n");
            html.append("          <td style=\"font-weight: bold;\">").append(f.getSeverity()).append("</td>\n");
            html.append("          <td style=\"font-family: monospace;\">").append(fileName).append(":").append(f.getStartLine()).append("</td>\n");
            html.append("        </tr>\n");
        }
        html.append("      </tbody>\n");
        html.append("    </table>\n");
        html.append("  </div>\n");
        html.append("</body>\n");
        html.append("</html>\n");
        return html.toString().getBytes();
    }

    @Override
    public byte[] generateCsvReport(ReportDto report) {
        log.info("Generating CSV report for Scan ID: {}", report.getScanId());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(out);
        
        writer.println("Rule ID,Severity,File Path,Start Line,End Line,Message,CWE,OWASP");
        
        for (Finding f : report.getFindingsList()) {
            writer.println(String.format(
                "\"%s\",\"%s\",\"%s\",%d,%d,\"%s\",\"%s\",\"%s\"",
                escapeCsv(f.getRuleId()),
                escapeCsv(f.getSeverity()),
                escapeCsv(f.getFilePath()),
                f.getStartLine(),
                f.getEndLine(),
                escapeCsv(f.getMessage()),
                escapeCsv(getCweCode(f.getRuleId())),
                escapeCsv(getOwaspCategory(f.getRuleId()))
            ));
        }
        writer.flush();
        return out.toByteArray();
    }

    @Override
    public byte[] generateJsonReport(ReportDto report) {
        log.info("Generating JSON report for Scan ID: {}", report.getScanId());
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(report);
        } catch (Exception e) {
            log.error("Failed to serialize JSON report", e);
            return "{}".getBytes();
        }
    }

    private PdfPCell createMetaCell(String label, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setPadding(6);
        Paragraph p = new Paragraph();
        p.add(new Chunk(label + " ", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9)));
        p.add(new Chunk(value, FontFactory.getFont(FontFactory.HELVETICA, 9)));
        cell.addElement(p);
        return cell;
    }
    
    private PdfPCell createSeverityCell(String severity, int count, Color color) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(new Color(248, 250, 252));
        cell.setBorder(Rectangle.BOX);
        cell.setPadding(10);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        
        Paragraph label = new Paragraph(severity, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, color));
        label.setAlignment(Element.ALIGN_CENTER);
        
        Paragraph countPara = new Paragraph(String.valueOf(count), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.DARK_GRAY));
        countPara.setAlignment(Element.ALIGN_CENTER);
        
        cell.addElement(label);
        cell.addElement(countPara);
        return cell;
    }

    private PdfPCell createTableHeader(String text) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(new Color(0, 120, 212));
        cell.setPadding(8);
        Paragraph p = new Paragraph(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE));
        cell.addElement(p);
        return cell;
    }

    private PdfPCell createTableCell(String text) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(6);
        Paragraph p = new Paragraph(text, FontFactory.getFont(FontFactory.HELVETICA, 8));
        cell.addElement(p);
        return cell;
    }

    private String getOwaspCategory(String ruleId) {
        switch (ruleId) {
            case "OWASP-SQLI-01":
            case "OWASP-XMLI-01":
            case "OWASP-COMMAND-01":
                return "A03:2021-Injection";
            case "OWASP-SECRETS-04":
            case "OWASP-CRYPTO-05":
            case "OWASP-RANDOM-06":
                return "A02:2021-Cryptographic Failures";
            case "OWASP-PATH-02":
                return "A01:2021-Broken Access Control";
            case "OWASP-XXE-03":
                return "A05:2021-Security Misconfiguration";
            case "OWASP-DESERIALIZATION-07":
                return "A08:2021-Software and Data Integrity Failures";
            default:
                return "A04:2021-Insecure Design";
        }
    }

    private String getCweCode(String ruleId) {
        switch (ruleId) {
            case "OWASP-SQLI-01": return "CWE-89";
            case "OWASP-COMMAND-01": return "CWE-78";
            case "OWASP-PATH-02": return "CWE-22";
            case "OWASP-SECRETS-04": return "CWE-798";
            case "OWASP-CRYPTO-05": return "CWE-327";
            case "OWASP-RANDOM-06": return "CWE-338";
            case "OWASP-XXE-03": return "CWE-611";
            case "OWASP-XMLI-01": return "CWE-91";
            case "OWASP-DESERIALIZATION-07": return "CWE-502";
            default: return "CWE-Other";
        }
    }

    private String getRemediationRecommendation(String ruleId) {
        switch (ruleId) {
            case "OWASP-SQLI-01":
                return "SQL Injection: Verify that dynamic query values are parameterized using java.sql.PreparedStatement.";
            case "OWASP-COMMAND-01":
                return "Command Injection: Do not invoke shell sub-processes with dynamically constructed user parameters.";
            case "OWASP-PATH-02":
                return "Path Traversal: Assert that all resolved file paths start with the designated base storage folder.";
            case "OWASP-SECRETS-04":
                return "Hardcoded Secrets: Store API keys and database credentials in external settings or vaults.";
            case "OWASP-CRYPTO-05":
                return "Weak Cryptography: Upgrade weak hash functions (e.g. MD5, SHA-1) to secure options (e.g. SHA-256).";
            case "OWASP-RANDOM-06":
                return "Weak Randomness: Use java.security.SecureRandom instead of java.util.Random for secure tokens.";
            case "OWASP-XXE-03":
                return "XXE Injection: Disable external DTD resource loading on XML DocumentBuilder instances.";
            case "OWASP-XMLI-01":
                return "XML Injection: Sanitize dynamic tags inside custom XML generation blocks.";
            case "OWASP-DESERIALIZATION-07":
                return "Unsafe Deserialization: Restrict type white-listing during Java ObjectInputStream deserialization.";
            default:
                return null;
        }
    }

    private String escapeCsv(String str) {
        if (str == null) return "";
        return str.replace("\"", "\"\"");
    }
}
