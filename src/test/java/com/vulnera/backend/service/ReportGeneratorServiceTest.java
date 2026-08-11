package com.vulnera.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vulnera.backend.dto.ReportDto;
import com.vulnera.backend.entity.Finding;
import com.vulnera.backend.entity.ScanRun;
import com.vulnera.backend.repository.FindingRepository;
import com.vulnera.backend.repository.ScanRunRepository;
import com.vulnera.backend.service.impl.ReportGeneratorServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ReportGeneratorServiceTest {

    @Mock
    private ScanRunRepository scanRunRepository;

    @Mock
    private FindingRepository findingRepository;

    private ReportGeneratorService reportGeneratorService;

    @BeforeEach
    public void setup() {
        reportGeneratorService = new ReportGeneratorServiceImpl(scanRunRepository, findingRepository, new ObjectMapper());
    }

    @Test
    public void compileReportData_Success() {
        UUID scanId = UUID.randomUUID();
        
        ScanRun scan = new ScanRun();
        scan.setId(scanId);
        scan.setCreatedAt(java.time.LocalDateTime.now());
        
        Finding f1 = new Finding();
        f1.setId(UUID.randomUUID());
        f1.setRuleId("OWASP-SQLI-01");
        f1.setSeverity("HIGH");
        f1.setMessage("SQL Injection via Concatenation");
        f1.setFilePath("src/main/java/App.java");
        f1.setStartLine(20);
        
        Finding f2 = new Finding();
        f2.setId(UUID.randomUUID());
        f2.setRuleId("OWASP-PATH-02");
        f2.setSeverity("CRITICAL");
        f2.setMessage("Path Traversal via dynamic file name");
        f2.setFilePath("src/main/java/Downloader.java");
        f2.setStartLine(45);

        List<Finding> findings = Arrays.asList(f1, f2);

        when(scanRunRepository.findById(scanId)).thenReturn(Optional.of(scan));
        when(findingRepository.findByScanRunId(scanId)).thenReturn(findings);

        ReportDto report = reportGeneratorService.compileReportData(scanId);

        assertNotNull(report);
        assertEquals(scanId.toString(), report.getScanId());
        assertEquals(1, report.getCriticalCount());
        assertEquals(1, report.getHighCount());
        
        // High (5) + Critical (10) = 15.0 Risk Score
        assertEquals(15.0, report.getRiskScore());
        
        // Assert mappings
        assertTrue(report.getOwaspCounts().containsKey("A03:2021-Injection"));
        assertTrue(report.getOwaspCounts().containsKey("A01:2021-Broken Access Control"));
        assertTrue(report.getCweCounts().containsKey("CWE-89"));
        assertTrue(report.getCweCounts().containsKey("CWE-22"));
    }

    @Test
    public void generateReports_ReturnsNonEmptyBytes() {
        ReportDto report = new ReportDto();
        report.setScanId(UUID.randomUUID().toString());
        report.setProjectName("Sample Project");
        report.setScanDate("2026-08-11 12:00:00");
        report.setRiskScore(15.0);
        report.setCriticalCount(1);
        report.setHighCount(1);
        report.setMediumCount(0);
        report.setLowCount(0);
        
        Finding f1 = new Finding();
        f1.setRuleId("OWASP-SQLI-01");
        f1.setSeverity("HIGH");
        f1.setMessage("SQL Injection");
        f1.setFilePath("src/App.java");
        f1.setStartLine(10);
        
        report.setFindingsList(Collections.singletonList(f1));
        report.setOwaspCounts(Collections.singletonMap("A03:2021-Injection", 1));
        report.setCweCounts(Collections.singletonMap("CWE-89", 1));
        report.setRecommendations(Collections.singletonList("Use prepared statement parameter bindings."));

        byte[] pdfBytes = reportGeneratorService.generatePdfReport(report);
        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 0);

        byte[] htmlBytes = reportGeneratorService.generateHtmlReport(report);
        assertNotNull(htmlBytes);
        assertTrue(htmlBytes.length > 0);

        byte[] csvBytes = reportGeneratorService.generateCsvReport(report);
        assertNotNull(csvBytes);
        assertTrue(csvBytes.length > 0);

        byte[] jsonBytes = reportGeneratorService.generateJsonReport(report);
        assertNotNull(jsonBytes);
        assertTrue(jsonBytes.length > 0);
    }
}
