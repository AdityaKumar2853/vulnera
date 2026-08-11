package com.vulnera.backend.controller;

import com.vulnera.backend.dto.AiExplanationResponseDto;
import com.vulnera.backend.dto.ScanRequestDto;
import com.vulnera.backend.dto.ScanRunResponseDto;
import com.vulnera.backend.entity.Finding;
import com.vulnera.backend.entity.Project;
import com.vulnera.backend.repository.FindingRepository;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.AiService;
import com.vulnera.backend.service.ReportGeneratorService;
import com.vulnera.backend.service.ScanService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping
@Tag(name = "Scan Management", description = "Endpoints for launching SAST analysis runs and checking security findings.")
public class ScanController {

    private static final Logger log = LoggerFactory.getLogger(ScanController.class);

    private final ScanService scanService;
    private final FindingRepository findingRepository;
    private final AiService aiService;
    private final ReportGeneratorService reportGeneratorService;

    public ScanController(
            ScanService scanService,
            FindingRepository findingRepository,
            AiService aiService,
            ReportGeneratorService reportGeneratorService) {
        this.scanService = scanService;
        this.findingRepository = findingRepository;
        this.aiService = aiService;
        this.reportGeneratorService = reportGeneratorService;
    }

    @PostMapping("/api/scans")
    @Operation(summary = "Launch a local SAST scan", description = "Parses the target Java project directory, executes AST rules, and stores reports.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Scan completed and findings saved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid directory path or parameter validation failed")
    })
    public ResponseEntity<ScanRunResponseDto> triggerScan(@Valid @RequestBody ScanRequestDto request) {
        log.info("REST request to start scan for path: {}", request.getTargetPath());
        ScanRunResponseDto response = scanService.triggerScan(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/api/projects/{projectId}/scans")
    @Operation(summary = "Launch a SAST scan on a project source", description = "Parses the project source directory on disk, executes AST rules, and links the scan results to the project.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Scan completed and linked to project successfully"),
            @ApiResponse(responseCode = "400", description = "Project source folder not configured or scan failed"),
            @ApiResponse(responseCode = "404", description = "Specified project ID does not exist")
    })
    public ResponseEntity<ScanRunResponseDto> triggerProjectScan(
            @Parameter(description = "UUID of the project to scan", required = true)
            @PathVariable UUID projectId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to start scan for project ID: {} by user: {}", projectId, userPrincipal.getUsername());
        ScanRunResponseDto response = scanService.triggerProjectScan(projectId, userPrincipal);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/api/scans")
    @Operation(summary = "List all past scan runs", description = "Retrieves metadata and execution metrics for all previous scan runs.")
    @ApiResponse(responseCode = "200", description = "Scan runs history list retrieved successfully")
    public ResponseEntity<List<ScanRunResponseDto>> getAllScans() {
        log.debug("REST request to fetch all scans list");
        List<ScanRunResponseDto> response = scanService.getAllScans();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/scans/{id}")
    @Operation(summary = "Get detailed scan findings", description = "Retrieves complete metrics and specific taint code path flows by Scan ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Scan run detail data returned successfully"),
            @ApiResponse(responseCode = "404", description = "Specified scan ID does not exist")
    })
    public ResponseEntity<ScanRunResponseDto> getScanById(
            @Parameter(description = "UUID of the scan run to query", required = true)
            @PathVariable UUID id) {
        log.debug("REST request to fetch scan details for ID: {}", id);
        ScanRunResponseDto response = scanService.getScanById(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/api/scans/{id}")
    @Operation(summary = "Delete scan history record", description = "Removes the execution logs and related vulnerability entries from the database.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Scan run deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Specified scan ID does not exist")
    })
    public ResponseEntity<Void> deleteScan(
            @Parameter(description = "UUID of the scan run to delete", required = true)
            @PathVariable UUID id) {
        log.info("REST request to delete scan run: {}", id);
        scanService.deleteScan(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/scans/findings/{findingId}/ai-explanation")
    @Operation(summary = "Get AI explanation for a finding", description = "Extracts code snippet context, passes it to the AI engine, and returns structured advice.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "AI explanation returned successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid finding scope or read failure"),
            @ApiResponse(responseCode = "404", description = "Finding not found")
    })
    public ResponseEntity<AiExplanationResponseDto> getAiExplanation(
            @Parameter(description = "UUID of the finding", required = true)
            @PathVariable UUID findingId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("REST request to fetch AI explanation for finding: {}", findingId);
        
        Finding finding = findingRepository.findByIdWithScanRunAndProject(findingId)
                .orElseThrow(() -> new com.vulnera.backend.exception.ResourceNotFoundException("Finding not found: " + findingId));
        
        Project project = finding.getScanRun().getProject();
        if (project != null) {
            if (!project.getUser().getUsername().equals(userPrincipal.getUsername())) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied: You do not own this project.");
            }
        }

        String codeSnippet = "";
        try {
            Path targetFile = Paths.get(finding.getFilePath()).normalize();
            if (project != null && project.getSourcePath() != null) {
                Path projectRoot = Paths.get(project.getSourcePath()).normalize();
                if (!targetFile.startsWith(projectRoot)) {
                    throw new com.vulnera.backend.exception.BadRequestException("Access denied: File path is outside project scope.");
                }
            }
            if (Files.exists(targetFile) && Files.isRegularFile(targetFile)) {
                List<String> lines = Files.readAllLines(targetFile);
                int start = Math.max(1, finding.getStartLine()) - 1;
                int end = Math.min(lines.size(), finding.getEndLine());
                if (start <= end && start < lines.size()) {
                    List<String> subList = lines.subList(start, end);
                    codeSnippet = String.join("\n", subList);
                }
            }
        } catch (java.io.IOException e) {
            log.error("Failed to read snippet for finding ID: {}", findingId, e);
        }

        AiExplanationResponseDto response = aiService.getVulnerabilityExplanation(
                finding.getRuleId(),
                codeSnippet,
                finding.getMessage()
        );
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/scans/{id}/report")
    @Operation(summary = "Download vulnerability report", description = "Generates a security audit report in PDF, HTML, CSV, or JSON format.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Report generated and downloaded successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid format parameter"),
            @ApiResponse(responseCode = "404", description = "Specified scan ID does not exist")
    })
    public ResponseEntity<byte[]> downloadReport(
            @Parameter(description = "UUID of the scan run", required = true)
            @PathVariable UUID id,
            @Parameter(description = "Report file format (PDF, HTML, CSV, JSON)", required = true)
            @RequestParam(defaultValue = "PDF") String format) {
        log.info("REST request to generate scan report in format: {} for Scan ID: {}", format, id);
        
        com.vulnera.backend.dto.ReportDto reportData = reportGeneratorService.compileReportData(id);
        
        byte[] content;
        String contentType;
        String extension;
        
        String upperFormat = format.toUpperCase();
        switch (upperFormat) {
            case "PDF":
                content = reportGeneratorService.generatePdfReport(reportData);
                contentType = "application/pdf";
                extension = "pdf";
                break;
            case "HTML":
                content = reportGeneratorService.generateHtmlReport(reportData);
                contentType = "text/html; charset=UTF-8";
                extension = "html";
                break;
            case "CSV":
                content = reportGeneratorService.generateCsvReport(reportData);
                contentType = "text/csv; charset=UTF-8";
                extension = "csv";
                break;
            case "JSON":
                content = reportGeneratorService.generateJsonReport(reportData);
                contentType = "application/json; charset=UTF-8";
                extension = "json";
                break;
            default:
                throw new com.vulnera.backend.exception.BadRequestException("Unsupported report format: " + format + ". Supported values are PDF, HTML, CSV, JSON.");
        }
        
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.parseMediaType(contentType));
        headers.setContentDisposition(org.springframework.http.ContentDisposition.builder("attachment")
                .filename("vulnera-report-" + id + "." + extension)
                .build());
        
        return new ResponseEntity<>(content, headers, HttpStatus.OK);
    }
}
