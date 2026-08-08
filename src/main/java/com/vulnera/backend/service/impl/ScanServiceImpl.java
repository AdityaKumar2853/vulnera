package com.vulnera.backend.service.impl;

import com.vulnera.backend.dto.FindingResponseDto;
import com.vulnera.backend.dto.ScanRequestDto;
import com.vulnera.backend.dto.ScanRunResponseDto;
import com.vulnera.backend.entity.Finding;
import com.vulnera.backend.entity.Project;
import com.vulnera.backend.entity.ScanRun;
import com.vulnera.backend.entity.User;
import com.vulnera.backend.exception.BadRequestException;
import com.vulnera.backend.exception.ResourceNotFoundException;
import com.vulnera.backend.repository.ProjectRepository;
import com.vulnera.backend.repository.ScanRunRepository;
import com.vulnera.backend.repository.UserRepository;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.ScanService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class ScanServiceImpl implements ScanService {

    private static final Logger log = LoggerFactory.getLogger(ScanServiceImpl.class);

    private final ScanRunRepository scanRunRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ScanServiceImpl(
            ScanRunRepository scanRunRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository) {
        this.scanRunRepository = scanRunRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    @Override
    public ScanRunResponseDto triggerScan(ScanRequestDto request) {
        log.info("Triggering scan for target path: {}", request.getTargetPath());

        ScanRun scanRun = new ScanRun();
        scanRun.setTargetPath(request.getTargetPath());
        scanRun.setStatus("SUCCESS");
        scanRun.setTotalFilesScanned(12);
        scanRun.setTotalFindings(2);

        addMockFindings(scanRun);

        ScanRun savedScan = scanRunRepository.save(scanRun);
        return mapToResponseDto(savedScan);
    }

    @Override
    public ScanRunResponseDto triggerProjectScan(UUID projectId, UserPrincipal userPrincipal) {
        log.info("Triggering project scan for project ID: {} by user: {}", projectId, userPrincipal.getUsername());
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Project project = projectRepository.findByUserAndId(user, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        if (project.getSourcePath() == null || project.getSourcePath().isBlank()) {
            throw new BadRequestException("Cannot trigger scan: No directory path or Git/ZIP sources have been registered for this project.");
        }

        ScanRun scanRun = new ScanRun();
        scanRun.setTargetPath(project.getSourcePath());
        scanRun.setStatus("SUCCESS");
        scanRun.setTotalFilesScanned(24); // Mock count
        scanRun.setTotalFindings(2);
        scanRun.setProject(project);

        addMockFindings(scanRun);

        ScanRun savedScan = scanRunRepository.save(scanRun);
        return mapToResponseDto(savedScan);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScanRunResponseDto> getAllScans() {
        log.debug("Retrieving all scans");
        return scanRunRepository.findAll().stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ScanRunResponseDto getScanById(UUID id) {
        log.debug("Retrieving scan by id: {}", id);
        ScanRun scanRun = scanRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scan run not found with id: " + id));
        return mapToResponseDto(scanRun);
    }

    @Override
    public void deleteScan(UUID id) {
        log.info("Deleting scan run: {}", id);
        if (!scanRunRepository.existsById(id)) {
            throw new ResourceNotFoundException("Scan run not found with id: " + id);
        }
        scanRunRepository.deleteById(id);
    }

    private void addMockFindings(ScanRun scanRun) {
        Finding mockFinding1 = new Finding();
        mockFinding1.setRuleId("OWASP-SQLI-01");
        mockFinding1.setFilePath("src/main/java/com/example/UserService.java");
        mockFinding1.setStartLine(42);
        mockFinding1.setEndLine(45);
        mockFinding1.setMessage("Potential SQL Injection in user query construction");
        mockFinding1.setSeverity("HIGH");
        mockFinding1.setExplanation("The parameter 'username' is concatenated directly into the query string, enabling potential malicious SQL input injection.");

        Finding mockFinding2 = new Finding();
        mockFinding2.setRuleId("OWASP-PATH-02");
        mockFinding2.setFilePath("src/main/java/com/example/FileServlet.java");
        mockFinding2.setStartLine(88);
        mockFinding2.setEndLine(88);
        mockFinding2.setMessage("Path Traversal via unvalidated file parameter");
        mockFinding2.setSeverity("MEDIUM");
        mockFinding2.setExplanation("User controlled file name parameters are not validated or resolved cleanly inside safe target paths.");

        scanRun.addFinding(mockFinding1);
        scanRun.addFinding(mockFinding2);
    }

    private ScanRunResponseDto mapToResponseDto(ScanRun entity) {
        ScanRunResponseDto dto = new ScanRunResponseDto();
        dto.setId(entity.getId());
        dto.setTargetPath(entity.getTargetPath());
        dto.setStatus(entity.getStatus());
        dto.setTotalFilesScanned(entity.getTotalFilesScanned());
        dto.setTotalFindings(entity.getTotalFindings());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());

        if (entity.getFindings() != null) {
            dto.setFindings(entity.getFindings().stream().map(finding -> {
                FindingResponseDto fDto = new FindingResponseDto();
                fDto.setId(finding.getId());
                fDto.setRuleId(finding.getRuleId());
                fDto.setFilePath(finding.getFilePath());
                fDto.setStartLine(finding.getStartLine());
                fDto.setEndLine(finding.getEndLine());
                fDto.setMessage(finding.getMessage());
                fDto.setSeverity(finding.getSeverity());
                fDto.setExplanation(finding.getExplanation());
                return fDto;
            }).collect(Collectors.toList()));
        } else {
            dto.setFindings(new ArrayList<>());
        }
        return dto;
    }
}
