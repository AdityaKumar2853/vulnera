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
import com.vulnera.scanner.ScannerEngine;
import com.vulnera.scanner.model.ScannerFinding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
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
    private final ScannerEngine scannerEngine;

    public ScanServiceImpl(
            ScanRunRepository scanRunRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ScannerEngine scannerEngine) {
        this.scanRunRepository = scanRunRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.scannerEngine = scannerEngine;
    }

    @Override
    public ScanRunResponseDto triggerScan(ScanRequestDto request) {
        log.info("Triggering directory scan for target path: {}", request.getTargetPath());

        File targetDir = new File(request.getTargetPath());
        if (!targetDir.exists() || !targetDir.isDirectory()) {
            throw new BadRequestException("Target path is invalid, does not exist or is not a directory: " + request.getTargetPath());
        }

        List<ScannerFinding> scannerFindings = scannerEngine.scanDirectory(targetDir);
        log.info("Scan completed. Found {} vulnerabilities structurally", scannerFindings.size());

        int javaFilesCount = countJavaFiles(targetDir);

        ScanRun scanRun = new ScanRun();
        scanRun.setTargetPath(request.getTargetPath());
        scanRun.setStatus("SUCCESS");
        scanRun.setTotalFilesScanned(javaFilesCount);
        scanRun.setTotalFindings(scannerFindings.size());

        for (ScannerFinding sf : scannerFindings) {
            Finding finding = mapToJpaFinding(sf);
            scanRun.addFinding(finding);
        }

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

        File targetDir = new File(project.getSourcePath());
        if (!targetDir.exists() || !targetDir.isDirectory()) {
            throw new BadRequestException("Project source folder path does not exist on disk: " + project.getSourcePath());
        }

        List<ScannerFinding> scannerFindings = scannerEngine.scanDirectory(targetDir);
        log.info("Scan completed. Found {} vulnerabilities in project codebase", scannerFindings.size());

        int javaFilesCount = countJavaFiles(targetDir);

        ScanRun scanRun = new ScanRun();
        scanRun.setTargetPath(project.getSourcePath());
        scanRun.setStatus("SUCCESS");
        scanRun.setTotalFilesScanned(javaFilesCount);
        scanRun.setTotalFindings(scannerFindings.size());
        scanRun.setProject(project);

        for (ScannerFinding sf : scannerFindings) {
            Finding finding = mapToJpaFinding(sf);
            scanRun.addFinding(finding);
        }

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

    private int countJavaFiles(File dir) {
        int count = 0;
        File[] list = dir.listFiles();
        if (list == null) return 0;
        for (File f : list) {
            if (f.isDirectory()) {
                count += countJavaFiles(f);
            } else if (f.getName().endsWith(".java")) {
                count++;
            }
        }
        return count;
    }

    private Finding mapToJpaFinding(ScannerFinding sf) {
        Finding finding = new Finding();
        finding.setRuleId(sf.ruleId());
        finding.setFilePath(sf.filePath());
        finding.setStartLine(sf.startLine());
        finding.setEndLine(sf.endLine());
        finding.setMessage(sf.message());
        finding.setSeverity(sf.severity());
        finding.setExplanation(sf.explanation());
        return finding;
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
