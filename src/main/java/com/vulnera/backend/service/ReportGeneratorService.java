package com.vulnera.backend.service;

import com.vulnera.backend.dto.ReportDto;
import java.util.UUID;

public interface ReportGeneratorService {
    ReportDto compileReportData(UUID scanId);
    byte[] generatePdfReport(ReportDto report);
    byte[] generateHtmlReport(ReportDto report);
    byte[] generateCsvReport(ReportDto report);
    byte[] generateJsonReport(ReportDto report);
}
